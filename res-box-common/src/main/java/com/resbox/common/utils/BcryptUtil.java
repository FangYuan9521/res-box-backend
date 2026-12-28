package com.resbox.common.utils;

import org.mindrot.jbcrypt.BCrypt;

public class BcryptUtil {
    public static String encrypt(String rawPwd){
        return BCrypt.hashpw(rawPwd, BCrypt.gensalt(10));
    }

    /** 判断库里存的是否 bcrypt 密文（旧版 updatePassword 曾写明文） */
    public static boolean isHashed(String storedPwd) {
        return storedPwd != null
                && (storedPwd.startsWith("$2a$") || storedPwd.startsWith("$2b$") || storedPwd.startsWith("$2y$"));
    }

    //校验：非 bcrypt 记录返回 false，由调用方决定是否走旧明文迁移
    public static boolean verify(String rawPwd,String hashPwd){
        if (!isHashed(hashPwd)) {
            return false;
        }
        try {
            return BCrypt.checkpw(rawPwd,hashPwd);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
