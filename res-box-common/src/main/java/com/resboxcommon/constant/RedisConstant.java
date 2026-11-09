package com.resboxcommon.constant;

public class RedisConstant {
    public static final String USER_ID_KEY = "user:id:";
    public static final String USER_ROLE_KEY = "user:role:";
    public static final Long TOKEN_EXP = 24*60*60L;

    public static final String USER_INFO_KEY = "cache:user:";
    public static final String RESOURCE_INFO_KEY = "cache:resource:";
    public static final Long CACHE_DATA_TTL_SECONDS = 4*60*60L;
    public static final Long CACHE_NULL_TTL_SECONDS = 60L;
    public static final String CACHE_NULL_PLACEHOLDER = "__null__";

    public static final String TODAY_IPS_KEY = "ips";
    public static final String TODAY_VISIT_KEY = "visits";

    public static final String IP_WINDOW_KEY = "limit:ip:";
    public static final String IP_BAN_KEY = "ban:ip:";
    public static final String IP_VIOLATE_KEY = "violate:ip:";

    public static final String USER_WINDOW_KEY = "limit:user:";
    public static final String USER_BAN_KEY = "ban:user:";
    public static final String USER_VIOLATE_KEY = "violate:user:";

    public static final String AI_WINDOW_KEY = "limit:ai";

    public static final String MQ_MESSAGE_ID_KEY = "mq:message:id:";
    public static final Long MQ_MESSAGE_ID_TTL_SECONDS = 60L;

    public static final String VIEW_KEY = "view:";
    public static final Long VIEW_TTL_SECONDS = 30*60L;

}
