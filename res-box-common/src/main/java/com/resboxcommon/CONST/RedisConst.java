package com.resboxcommon.CONST;

public class RedisConst {
    public static final String TOKEN_KEY = "login:token:";
    public static final Long TOKEN_EXP = 24*60*60L;
    public static final String TOKEN_USERID_KEY = "login:userId:";
    public static final String TOKEN_ROLE_KEY = "login:userId:role";

    public static final String TODAY_IPS_KEY = "ips";
    public static final String TODAY_VISIT_KEY = "visits";
}
