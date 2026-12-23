-- CodeVault 生产建表脚本 手工执行一次 不做自动迁移
CREATE DATABASE IF NOT EXISTS `codevault` DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

USE `codevault`;

-- 用户表 登录注册鉴权用 密码存 BCrypt 哈希
CREATE TABLE IF NOT EXISTS `cv_user` (
    `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `email`      VARCHAR(254) CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL COMMENT '已验证的登录邮箱',
    `password`   VARCHAR(100)    NOT NULL COMMENT 'BCrypt 哈希',
    `deleted`    TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '0 正常 1 逻辑删除',
    `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_email` (`email`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '用户表';

-- 片段主表 一条记录就是一段可复用的代码
CREATE TABLE IF NOT EXISTS `cv_snippet` (
    `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `user_id`        BIGINT UNSIGNED DEFAULT NULL COMMENT '所属用户',
    `title`          VARCHAR(120)    NOT NULL COMMENT '片段标题',
    `lang`           VARCHAR(20)     NOT NULL COMMENT '语言 java python vue',
    `category`       VARCHAR(50)     NOT NULL COMMENT '分类 如 集合 字符串 组合式',
    `description`    VARCHAR(500)    DEFAULT NULL COMMENT '一句话说明用途',
    `content`        MEDIUMTEXT      NOT NULL COMMENT '完整代码 逐行原文',
    `line_count`     INT             NOT NULL DEFAULT 0 COMMENT '代码行数',
    `tags`           VARCHAR(255)    DEFAULT NULL COMMENT '逗号分隔标签',
    `source`         VARCHAR(100)    DEFAULT NULL COMMENT '来源仓库名',
    `source_url`     VARCHAR(500)    DEFAULT NULL COMMENT '来源地址',
    `fingerprint`    CHAR(32)        NOT NULL COMMENT 'lang 加 title 加 content 的 md5 用于幂等导入',
    `favorite`       TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '0 未收藏 1 已收藏',
    `mastery`        TINYINT         NOT NULL DEFAULT 0 COMMENT '掌握度 0 陌生 5 熟练',
    `review_count`   INT             NOT NULL DEFAULT 0 COMMENT '复习次数',
    `view_count`     INT             NOT NULL DEFAULT 0 COMMENT '查看次数',
    `last_review_at` DATETIME        DEFAULT NULL COMMENT '上次复习时间',
    `next_review_at` DATETIME        DEFAULT NULL COMMENT '下次复习时间',
    `deleted`        TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '0 未删除 1 已删除',
    `created_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_cv_snippet_fingerprint` (`fingerprint`),
    KEY `idx_cv_snippet_lang_category` (`lang`, `category`),
    KEY `idx_cv_snippet_next_review` (`next_review_at`),
    KEY `idx_cv_snippet_mastery` (`mastery`),
    KEY `idx_cv_snippet_favorite` (`favorite`),
    KEY `idx_user_id` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '代码片段表';

-- 行级注解表 只存有笔记的行 稀疏存储
CREATE TABLE IF NOT EXISTS `cv_line_note` (
    `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `snippet_id` BIGINT UNSIGNED NOT NULL COMMENT '所属片段',
    `line_no`    INT             NOT NULL COMMENT '行号 从 1 开始',
    `note`       VARCHAR(500)    NOT NULL COMMENT '这一行到底在干什么',
    `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_cv_line_snippet_line` (`snippet_id`, `line_no`),
    CONSTRAINT `fk_cv_line_snippet` FOREIGN KEY (`snippet_id`) REFERENCES `cv_snippet` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '片段行级注解表';

-- 复习日志 驱动学习曲线与间隔调度
CREATE TABLE IF NOT EXISTS `cv_review_log` (
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `user_id`       BIGINT UNSIGNED DEFAULT NULL COMMENT '所属用户',
    `snippet_id`    BIGINT UNSIGNED NOT NULL COMMENT '复习的片段',
    `result`        VARCHAR(10)     NOT NULL COMMENT 'again 忘了 good 想起 easy 太简单',
    `interval_days` INT             NOT NULL DEFAULT 1 COMMENT '本次排定的间隔天数',
    `cost_seconds`  INT             NOT NULL DEFAULT 0 COMMENT '本次复习耗时秒',
    `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_cv_review_snippet` (`snippet_id`),
    KEY `idx_cv_review_created` (`created_at`),
    KEY `idx_user_id` (`user_id`),
    CONSTRAINT `fk_cv_review_snippet` FOREIGN KEY (`snippet_id`) REFERENCES `cv_snippet` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '复习日志表';
