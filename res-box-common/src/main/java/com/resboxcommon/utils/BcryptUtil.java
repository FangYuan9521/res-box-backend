package com.resboxcommon.utils;

import org.mindrot.jbcrypt.BCrypt;

public class BcryptUtil {
    public static String encrypt(String rawPwd){
        return BCrypt.hashpw(rawPwd, BCrypt.gensalt(10));
    }
    //校验
    public static boolean verify(String rawPwd,String hashPwd){
        return BCrypt.checkpw(rawPwd,hashPwd);
    }
}
