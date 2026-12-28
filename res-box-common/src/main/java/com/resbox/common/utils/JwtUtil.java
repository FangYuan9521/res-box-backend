package com.resbox.common.utils;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 极简 HS256 JWT 实现（不引第三方库，避免和 Spring Boot 4 / Jackson 3 的依赖冲突）。
 * 只用于签发/校验短 token；长期 token 仍然是 Redis 里的 UUID。
 */
@Slf4j
@Component
public class JwtUtil {

    public enum Status {VALID, EXPIRED, INVALID}

    /** JWT 里携带的最小信息：用户 id + 角色 id + 角色版本 */
    public record Claims(String userId, String roleId, long version, long expiresAt) {
    }

    public record ParseResult(Status status, Claims claims) {
        public static ParseResult invalid() {
            return new ParseResult(Status.INVALID, null);
        }
    }

    private static final String HEADER_B64 = base64Url("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));

    private final ObjectMapper objectMapper;
    private final byte[] secret;
    private final long accessExpSeconds;

    public JwtUtil(ObjectMapper objectMapper,
                   @Value("${auth.jwt.secret:}") String secret,
                   @Value("${auth.jwt.access-exp-seconds:1800}") long accessExpSeconds) {
        if (secret == null || secret.length() < 32) {
            throw new IllegalStateException("auth.jwt.secret 未配置或长度不足 32 字符");
        }
        if (accessExpSeconds <= 0) {
            throw new IllegalStateException("auth.jwt.access-exp-seconds 必须大于 0");
        }
        this.objectMapper = objectMapper;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.accessExpSeconds = accessExpSeconds;
    }

    public long getAccessExpSeconds() {
        return accessExpSeconds;
    }

    /** 签发短 token：sub=userId，roleId=角色，ver=角色版本，30 分钟过期 */
    public String createAccessToken(String userId, String roleId, long version) {
        long now = System.currentTimeMillis() / 1000;
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sub", userId);
        payload.put("roleId", roleId == null ? "2" : roleId);
        payload.put("ver", version);
        payload.put("typ", "access");
        payload.put("iat", now);
        payload.put("exp", now + accessExpSeconds);

        String payloadJson;
        try {
            payloadJson = objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            throw new IllegalStateException("JWT payload 序列化失败", e);
        }
        String payloadB64 = base64Url(payloadJson.getBytes(StandardCharsets.UTF_8));
        String signingInput = HEADER_B64 + "." + payloadB64;
        return signingInput + "." + base64Url(sign(signingInput));
    }

    /**
     * 校验短 token。签名不对/格式错 → INVALID；签名对但过期 → EXPIRED（前端据此触发无感刷新）。
     */
    public ParseResult parse(String token) {
        if (token == null || token.isBlank() || token.length() > 4096) {
            return ParseResult.invalid();
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return ParseResult.invalid();
        }
        String signingInput = parts[0] + "." + parts[1];
        byte[] expected = base64Url(sign(signingInput)).getBytes(StandardCharsets.UTF_8);
        byte[] actual = parts[2].getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expected, actual)) {
            return ParseResult.invalid();
        }

        try {
            String payloadJson = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
            @SuppressWarnings("unchecked")
            Map<String, Object> payload = objectMapper.readValue(payloadJson, Map.class);

            Object expObj = payload.get("exp");
            if (!(expObj instanceof Number exp)) {
                return ParseResult.invalid();
            }
            long expiresAt = exp.longValue();
            if (expiresAt <= System.currentTimeMillis() / 1000) {
                return new ParseResult(Status.EXPIRED, null);
            }
            String userId = payload.get("sub") == null ? null : String.valueOf(payload.get("sub"));
            String roleId = payload.get("roleId") == null ? null : String.valueOf(payload.get("roleId"));
            Object verObj = payload.get("ver");
            long version = verObj instanceof Number number ? number.longValue() : 0L;
            if (userId == null || userId.isBlank()) {
                return ParseResult.invalid();
            }
            return new ParseResult(Status.VALID, new Claims(userId, roleId, version, expiresAt));
        } catch (Exception e) {
            log.debug("JWT 解析失败: {}", e.getMessage());
            return ParseResult.invalid();
        }
    }

    private byte[] sign(String signingInput) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("JWT 签名失败", e);
        }
    }

    private static String base64Url(byte[] data) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(data);
    }
}
