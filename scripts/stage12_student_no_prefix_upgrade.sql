-- =========================================================================
-- 阶段十二：学院学号前缀升级脚本
-- 说明：
--   为 college 表添加 student_no_prefix 字段，并为现有学院设置学号前缀。
--   学号前缀用于自动生成学生学号（如 1104 表示计算机学院）。
--
-- 前提条件：
--   1. init.sql 已执行（college 表存在且有数据）
--   2. 本脚本可安全重复执行（检查字段和索引是否存在）
--
-- 升级内容：
--   1. 添加 college.student_no_prefix 列
--   2. 为现有学院设置前缀值
--   3. 将该列改为 NOT NULL
--   4. 添加唯一索引 uk_college_student_no_prefix
-- =========================================================================

USE freshman_checkin;

SET @column_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'college'
      AND COLUMN_NAME = 'student_no_prefix'
);
SET @add_column_sql = IF(
    @column_exists = 0,
    'ALTER TABLE college ADD COLUMN student_no_prefix VARCHAR(4) NULL AFTER college_name',
    'SELECT 1'
);
PREPARE add_column_stmt FROM @add_column_sql;
EXECUTE add_column_stmt;
DEALLOCATE PREPARE add_column_stmt;

UPDATE college
SET student_no_prefix = CASE college_code
    WHEN 'CS' THEN '1104'
    WHEN 'MGMT' THEN '1201'
    WHEN 'SOFL' THEN '1301'
    ELSE student_no_prefix
END
WHERE student_no_prefix IS NULL OR student_no_prefix = '';

ALTER TABLE college
    MODIFY COLUMN student_no_prefix VARCHAR(4) NOT NULL;

SET @index_exists = (
    SELECT COUNT(*)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'college'
      AND INDEX_NAME = 'uk_college_student_no_prefix'
);
SET @add_index_sql = IF(
    @index_exists = 0,
    'ALTER TABLE college ADD UNIQUE KEY uk_college_student_no_prefix (student_no_prefix)',
    'SELECT 1'
);
PREPARE add_index_stmt FROM @add_index_sql;
EXECUTE add_index_stmt;
DEALLOCATE PREPARE add_index_stmt;
