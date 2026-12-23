-- 仅升级旧版空用户表，已有账号需先完成邮箱归属核实
USE codevault;

-- 防止在已升级或已有用户的环境把历史用户名直接当作邮箱
SET @can_migrate = EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'cv_user' AND column_name = 'username'
) AND NOT EXISTS (SELECT 1 FROM cv_user);

-- 保持原有主键、外键及唯一性约束
SET @migration = IF(@can_migrate,
    'ALTER TABLE cv_user CHANGE COLUMN username email VARCHAR(254) CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL COMMENT ''已验证的登录邮箱'', RENAME INDEX uk_username TO uk_email',
    'SELECT ''Skipped: already migrated or existing users require verified email addresses'' AS result');
PREPARE migrate_email FROM @migration;
EXECUTE migrate_email;
DEALLOCATE PREPARE migrate_email;
