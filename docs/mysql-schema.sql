-- ============================================================================
-- ResBox 后端 MySQL 建库建表脚本
-- ----------------------------------------------------------------------------
-- 数据库 ：res_box（五服务共库，按表归属读写，不跨服务直连对方表）
-- 适配版本：MySQL 8.0（resource.title 的 FULLTEXT 索引依赖内置 ngram 解析器）
-- 字符集 ：utf8mb4 / utf8mb4_unicode_ci
-- 表数量 ：15 张，按归属服务分组
-- ----------------------------------------------------------------------------
-- 说明：
--   1. 本文件仅包含建库与建表结构，不包含任何业务数据。
--   2. 已统一表的排序规则为 utf8mb4_unicode_ci（与 deploy/init/mysql/01-init.sql 一致）。
--   3. resource.title 的 ngram 全文索引是关键词搜索的前置条件（关键词长度 >1 时走
--      MATCH ... AGAINST），建表语句中已包含。
--   4. 脚本可重复执行（CREATE ... IF NOT EXISTS），不会删除或覆盖已有表。
-- ============================================================================

CREATE DATABASE IF NOT EXISTS `res_box`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE `res_box`;

-- ============================================================================
-- 用户服务（res-box-user）
-- ============================================================================

-- 用户信息表
CREATE TABLE IF NOT EXISTS `user` (
  `id`        varchar(32)  NOT NULL COMMENT '雪花ID字符串',
  `username`  varchar(50)  NOT NULL COMMENT '账号',
  `password`  varchar(100) NOT NULL COMMENT '加密密码',
  `nickname`  varchar(50)  NOT NULL COMMENT '昵称',
  `role_id`   varchar(32)  NOT NULL DEFAULT '2' COMMENT '角色id',
  `create_at` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `status`    tinyint      NOT NULL DEFAULT '1' COMMENT '状态：0禁用，1正常',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户信息表';

-- 用户角色表
CREATE TABLE IF NOT EXISTS `role` (
  `id`        varchar(32) NOT NULL COMMENT '雪花ID字符串',
  `role_name` varchar(50) NOT NULL COMMENT '角色名称',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户角色表';

-- ============================================================================
-- 资源服务（res-box-resource）
-- ============================================================================

-- 资源分类表
CREATE TABLE IF NOT EXISTS `category` (
  `id`            varchar(32)  NOT NULL COMMENT '雪花ID字符串',
  `category_name` varchar(100) NOT NULL COMMENT '分类名称',
  `create_at`     timestamp    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `status`        tinyint      NOT NULL DEFAULT '1' COMMENT '状态：0禁用，1正常',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='资源分类表';

-- 资源表
CREATE TABLE IF NOT EXISTS `resource` (
  `id`          varchar(32)  NOT NULL COMMENT '雪花ID字符串',
  `title`       varchar(255) NOT NULL COMMENT '资源标题',
  `category_id` varchar(32)  NOT NULL COMMENT '分类id',
  `create_at`   datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_at`   datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `status`      tinyint      NOT NULL DEFAULT '1' COMMENT '状态：0禁用，1正常',
  `star`        int          DEFAULT '0' COMMENT '收藏数',
  `page_view`   int          DEFAULT '0',
  `avatar`      varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  FULLTEXT KEY `ft_title` (`title`) WITH PARSER ngram
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='资源表';

-- 资源信息表（资源正文内容块）
CREATE TABLE IF NOT EXISTS `resource_info` (
  `id`      varchar(32) NOT NULL COMMENT '雪花ID字符串',
  `res_id`  varchar(32) NOT NULL COMMENT '资源主表id',
  `content` longtext    COMMENT '内容',
  `type`    tinyint     DEFAULT NULL COMMENT '内容类型(0:文字 1:图片 2:链接)',
  `level`   int         DEFAULT NULL COMMENT '层级',
  PRIMARY KEY (`id`),
  KEY `idx_res_id` (`res_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='资源信息表';

-- ============================================================================
-- 互动服务（res-box-interaction）
-- ============================================================================

-- 历史足迹表
CREATE TABLE IF NOT EXISTS `history` (
  `id`        varchar(32) NOT NULL COMMENT '雪花ID字符串',
  `user_id`   varchar(32) NOT NULL COMMENT '用户id',
  `res_id`    varchar(32) NOT NULL COMMENT '资源id',
  `create_at` timestamp   NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '浏览时间',
  `update_at` timestamp   NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `history_un` (`res_id`,`user_id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='历史足迹表';

-- 收藏表
CREATE TABLE IF NOT EXISTS `collect` (
  `id`        varchar(32) NOT NULL COMMENT '雪花ID字符串',
  `user_id`   varchar(32) NOT NULL COMMENT '用户id',
  `res_id`    varchar(32) NOT NULL COMMENT '资源id',
  `create_at` timestamp   NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  `status`    tinyint     DEFAULT '1' COMMENT '0:取消收藏 1:收藏',
  `update_at` timestamp   NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_res` (`user_id`,`res_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='收藏表';

-- 评论表
CREATE TABLE IF NOT EXISTS `comment` (
  `id`         varchar(32)   NOT NULL COMMENT '雪花ID字符串',
  `user_id`    varchar(32)   NOT NULL COMMENT '用户id',
  `res_id`     varchar(32)   NOT NULL COMMENT '资源id',
  `parent_id`  varchar(32)   DEFAULT NULL COMMENT '父评论id，楼中楼回复用',
  `content`    varchar(1000) NOT NULL COMMENT '评论内容',
  `create_at`  timestamp     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `status`     tinyint       NOT NULL DEFAULT '1' COMMENT '状态 0删除，1正常',
  `is_top`     tinyint       NOT NULL DEFAULT '0' COMMENT '0未置顶 1置顶（仅主评论）',
  `like_count` int           NOT NULL DEFAULT '0' COMMENT '点赞数',
  PRIMARY KEY (`id`),
  KEY `idx_res_id` (`res_id`),
  KEY `idx_parent_id` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='评论表';

-- 评论点赞表
CREATE TABLE IF NOT EXISTS `comment_like` (
  `id`         varchar(32) NOT NULL COMMENT '主键ID',
  `user_id`    varchar(32) NOT NULL COMMENT '用户id',
  `comment_id` varchar(32) NOT NULL COMMENT '评论id',
  `create_at`  timestamp   NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_comment` (`user_id`,`comment_id`),
  KEY `idx_comment_id` (`comment_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='评论点赞';

-- 投诉表
CREATE TABLE IF NOT EXISTS `complaint` (
  `id`        varchar(32) NOT NULL COMMENT '雪花ID字符串',
  `user_id`   varchar(32) NOT NULL COMMENT '投诉人用户id',
  `target_id` varchar(32) NOT NULL COMMENT '目标id(用户/资源)',
  `type`      tinyint     NOT NULL COMMENT '1:用户 2:资源 3:评论',
  `create_at` datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `status`    tinyint     NOT NULL DEFAULT '0' COMMENT '状态 0待处理，1已处理，2驳回',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='投诉表';

-- 消息表
CREATE TABLE IF NOT EXISTS `message` (
  `id`        varchar(32) NOT NULL COMMENT '雪花ID字符串',
  `user_id`   varchar(32) NOT NULL COMMENT '接收用户id',
  `content`   text        NOT NULL COMMENT '消息内容',
  `is_read`   tinyint     NOT NULL DEFAULT '0' COMMENT '0未读，1已读',
  `create_at` datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='消息表';

-- ============================================================================
-- 审核服务（res-box-audit）
-- ============================================================================

-- ai审核表
CREATE TABLE IF NOT EXISTS `ai_review` (
  `id`        varchar(32) NOT NULL COMMENT '雪花ID字符串',
  `target_id` varchar(32) NOT NULL COMMENT '被审核目标id',
  `type`      tinyint     NOT NULL COMMENT '目标类型：1用户，2资源，3评论',
  `ai_res`    tinyint     NOT NULL COMMENT 'AI审核结果',
  `content`   text        COMMENT '内容',
  `create_at` timestamp   NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '审核时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ai审核表';

-- 违禁词库表
CREATE TABLE IF NOT EXISTS `ban_word` (
  `id`   bigint       NOT NULL AUTO_INCREMENT,
  `word` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_word` (`word`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 已过审内容表（内容 MD5）
CREATE TABLE IF NOT EXISTS `safe_word` (
  `id`       varchar(32)  NOT NULL,
  `word_md5` varchar(255) NOT NULL,
  `status`   tinyint      NOT NULL DEFAULT '1' COMMENT '0：禁用，1：启用',
  PRIMARY KEY (`id`),
  UNIQUE KEY `safe_word_un` (`word_md5`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 告警表（只由 audit 写入：本地告警 + MQ 汇聚）
CREATE TABLE IF NOT EXISTS `alarm` (
  `id`        varchar(32)    NOT NULL,
  `content`   varchar(1024)  NOT NULL,
  `create_at` timestamp      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_at` timestamp      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `status`    tinyint        NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;