package com.resbox.user.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import com.resbox.common.exception.BusinessException;
import com.resbox.common.service.AuthTokenService;
import com.resbox.common.utils.RedisUtil;
import com.resbox.common.utils.TrieUtil;
import com.resbox.user.entity.User;
import com.resbox.user.entity.Role;
import com.resbox.common.utils.BcryptUtil;
import com.resbox.user.mapper.RoleMapper;
import com.resbox.user.mapper.UserMapper;


import com.resbox.api.dto.ReviewMessageDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import com.resbox.api.result.PageResult;

import com.resbox.api.user.service.UserService;
import com.resbox.api.user.vo.LoginVO;
import com.resbox.api.user.vo.RoleVO;
import com.resbox.api.user.vo.UserVO;


import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import static com.resbox.common.constant.RabbitMQConstant.*;
import static com.resbox.common.constant.RedisConstant.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    private final UserMapper userMapper;
    private final RoleMapper roleMapper;

    private final StringRedisTemplate redisTemplate;
    private final RabbitTemplate rabbitTemplate;


    private final AuthTokenService authTokenService;

    // 用户实体转用户VO
    private UserVO entityToUserVO(User user, String roleName) {
        UserVO userVO = new UserVO();
        userVO.setId(user.getId());
        userVO.setUsername(user.getUsername());
        userVO.setNickname(user.getNickname());
        userVO.setRoleId(user.getRoleId());
        userVO.setRoleName(roleName);
        userVO.setCreateAt(user.getCreateAt());
        userVO.setStatus(user.getStatus());
        return userVO;
    }

    /**
     * 校验密码。历史明文密码（旧版 updatePassword 留下）首次登录时校验通过并原地升级为 bcrypt。
     */
    private boolean verifyPassword(User user, String rawPassword) {
        String stored = user.getPassword();
        if (BcryptUtil.isHashed(stored)) {
            return BcryptUtil.verify(rawPassword, stored);
        }
        if (stored != null && MessageDigest.isEqual(
                stored.getBytes(StandardCharsets.UTF_8),
                rawPassword.getBytes(StandardCharsets.UTF_8))) {
            user.setPassword(BcryptUtil.encrypt(rawPassword));
            userMapper.updateById(user);
            redisTemplate.delete(USER_INFO_KEY + user.getId());
            log.warn("检测到历史明文密码并已升级为 bcrypt，userId:{}", user.getId());
            return true;
        }
        return false;
    }

    // 登录
    @Override
    public LoginVO login(String username, String password) {
        // 1. 简单参数校验（防止空/空白账号密码）
        if (username == null || username.isBlank()) {
            throw new BusinessException("用户名不能为空");
        }
        if (password == null || password.isBlank()) {
            throw new BusinessException("密码不能为空");
        }
        // 2. 判断用户是否存在
        User user = userMapper.selectByUsername(username);
        if (user == null || !verifyPassword(user, password)) {
            throw new BusinessException("账号密码错误");
        }

        // 3. 签发双 token：短 JWT（userId + roleId + 角色版本）+ 长 UUID（Redis）
        long roleVersion = authTokenService.currentRoleVersion(user.getId());
        return authTokenService.issue(user.getId(), user.getRoleId(), roleVersion);
    }

    // 无感刷新：长 token 换新短 token，刷新即轮换长 token
    @Override
    public LoginVO refresh(String refreshToken) {
        // 1. 长 token 必须有效
        String userId = authTokenService.requireUserId(refreshToken);
        // 2. 角色以数据库为准，不再读 user:role
        User user = userMapper.selectById(userId);
        if (user == null) {
            authTokenService.revoke(refreshToken);
            throw new BusinessException("用户不存在，请重新登录");
        }
        long roleVersion = authTokenService.currentRoleVersion(userId);
        // 3. 旧长 token 作废，发新长 token + 新短 token
        return authTokenService.rotate(refreshToken, userId, user.getRoleId(), roleVersion);
    }

    // 注册
    @Override
    public void register(String username, String password) {
        // 1. 简单参数校验（防止空/空白账号密码）
        if (username == null || username.isBlank()) {
            throw new BusinessException("用户名不能为空");
        }
        if (password == null || password.isBlank()) {
            throw new BusinessException("密码不能为空");
        }

        // 2. 判断用户名是否已存在
        User existUser = userMapper.selectByUsername(username);
        if (existUser != null) {
            throw new BusinessException("账号已存在");
        }

        // 3. 组装用户对象
        User user = new User();
        user.setUsername(username);
        user.setPassword(BcryptUtil.encrypt(password));
        user.setNickname(username);

        // 4. 插入数据库
        userMapper.insert(user);
    }

    // 更新昵称
    @Override
    public void updateNickname(String userId, String nickname) {
        // 1. 简单参数校验（防止空/空白账号密码）
        if (nickname == null || nickname.isBlank()) {
            throw new BusinessException("昵称不能为空");
        }
        // 2. 判断用户是否存在
        User user = userMapper.selectById(userId);
        if(user == null) {
            throw new BusinessException("用户不存在");
        }

        // 3. 判断昵称是否相同
        if(nickname.equals(user.getNickname())) {
            throw new BusinessException("昵称未修改");
        }

        // 4. AC自动机审核昵称
        if(TrieUtil.containsBanWord(nickname)){
            log.info("AC自动机命中: {}", nickname);
            throw new BusinessException("昵称包含违规内容");
        }

        // 5. 更新昵称
        user.setNickname(nickname);
        userMapper.updateById(user);

        // 6. 删除缓存
        redisTemplate.delete(USER_INFO_KEY + userId);

        // 7. 发送MQ消息，进行AI审核
        ReviewMessageDTO reviewMessageDTO = new ReviewMessageDTO();
        reviewMessageDTO.setId(UUID.randomUUID().toString());
        reviewMessageDTO.setTargetId(userId);
        reviewMessageDTO.setContent(nickname);
        reviewMessageDTO.setType(1);

        rabbitTemplate.convertAndSend(DIRECT_EXCHANGE, REVIEW_ROUTING_KEY, reviewMessageDTO,new CorrelationData(UUID.randomUUID().toString()));
    }

    // 更新密码
    @Override
    public void updatePassword(String userId, String oldPassword, String newPassword) {
        // 1. 参数校验
        if (oldPassword == null || oldPassword.isBlank()) {
            throw new BusinessException("密码不能为空");
        }
        if (newPassword == null || newPassword.isBlank()) {
            throw new BusinessException("新密码不能为空");
        }
        User user = userMapper.selectById(userId);
        if(user == null) {
            throw new BusinessException("用户不存在");
        }

        // 2. 校验旧密码（bcrypt；历史明文会在校验成功时自动升级）
        if(!verifyPassword(user, oldPassword)){
            throw new BusinessException("密码错误");
        }
        if(oldPassword.equals(newPassword)){
            throw new BusinessException("新密码与原密码相同");
        }

        // 3. 加密后更新密码
        user.setPassword(BcryptUtil.encrypt(newPassword));
        userMapper.updateById(user);
        redisTemplate.delete(USER_INFO_KEY + userId);
    }

    // 登出
    @Override
    public void logout(String refreshToken) {
        // 只吊销长 token；短 JWT 无状态，等它自然过期
        authTokenService.revoke(refreshToken);
    }

    // 管理员登录
    @Override
    public LoginVO loginAdmin(String username, String password) {
        User user = userMapper.selectByUsername(username);
        if (user == null || !verifyPassword(user, password)) {
            throw new BusinessException("账号密码错误");
        }
        if (!"1".equals(user.getRoleId())) {
            throw new BusinessException("无权限");
        }
        log.info("管理员{}登录", username);

        long roleVersion = authTokenService.currentRoleVersion(user.getId());
        return authTokenService.issue(user.getId(), user.getRoleId(), roleVersion);
    }

    // 获取用户信息
    @Override
    public UserVO getUserInfo(String userId) {
        // 缓存 UserVO 而不是 User，避免密码哈希进入 Redis
        UserVO userVO = RedisUtil.getCacheString(USER_INFO_KEY, userId, UserVO.class, id -> {
            User user = userMapper.selectById(id);
            return user == null ? null : entityToUserVO(user, roleMapper.getRoleNameById(user.getRoleId()));
        });
        if (userVO == null) {
            throw new BusinessException("用户不存在");
        }
        return userVO;
    }

    // 获取用户列表
    @Override
    public PageResult<UserVO> getUserList(int pageNum, int pageSize) {
        // 1. 分页查询用户列表
        Page<User> page = new Page<>(pageNum, pageSize);
        IPage<User> userIPage = userMapper.selectPage(page, null);

        // 2. 转换用户列表（一次查全部角色，避免逐条查 role 表）
        Map<String, String> roleNames = roleMapper.selectList(null).stream()
                .collect(Collectors.toMap(Role::getId, Role::getRoleName, (a, b) -> a));
        List<UserVO> list = userIPage.getRecords().stream()
                .map(user -> entityToUserVO(user, roleNames.get(user.getRoleId())))
                .toList();
        return new PageResult<>(list, userIPage.getTotal(), userIPage.getCurrent(), userIPage.getSize(), userIPage.getPages());
    }

    // 禁用用户
    @Override
    public void banUser(String userId) {
        // 1. 修改用户状态
        userMapper.changeStatus(userId);
        // 2. 删除缓存
        redisTemplate.delete(USER_INFO_KEY + userId);
    }

    // 重置昵称
    @Override
    public void resetNickname(String userId) {
        // 1. 修改用户昵称
        userMapper.resetNickname(userId);
        // 2. 删除缓存
        redisTemplate.delete(USER_INFO_KEY + userId);
    }

    // 获取角色列表
    @Override
    public List<RoleVO> getRoleList() {
        return roleMapper.selectList(null).stream().map(e -> {
            RoleVO roleVO = new RoleVO();
            roleVO.setId(e.getId());
            roleVO.setRoleName(e.getRoleName());
            return roleVO;
        }).toList();
    }

    // 更新用户角色
    @Override
    public void updateRole(String userId, String roleId) {
        // 1. 修改用户角色
        userMapper.updateRole(userId, roleId);
        // 2. 角色版本 +1：已签发短 token 立即失效，前端 40101 后刷新拿新角色
        authTokenService.bumpRoleVersion(userId);
        // 3. 删除用户信息缓存（UserVO 里带 roleId/roleName）
        redisTemplate.delete(USER_INFO_KEY + userId);
    }


}
