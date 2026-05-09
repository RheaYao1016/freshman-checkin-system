-- =========================================================================
-- 阶段十三：学生缴费凭证提交流程升级
-- 说明：
--   为 checkin_status 增加学生侧缴费提交字段，支持“学生先上传凭证，管理员后确认缴费”。
--   脚本可重复执行；对历史已缴费数据自动补齐为“已提交”状态。
-- =========================================================================

USE freshman_checkin;

SET @payment_submitted_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'checkin_status'
      AND COLUMN_NAME = 'payment_submitted'
);
SET @payment_submitted_sql = IF(
    @payment_submitted_exists = 0,
    'ALTER TABLE checkin_status ADD COLUMN payment_submitted TINYINT NOT NULL DEFAULT 0 AFTER material_operator_id',
    'SELECT 1'
);
PREPARE payment_submitted_stmt FROM @payment_submitted_sql;
EXECUTE payment_submitted_stmt;
DEALLOCATE PREPARE payment_submitted_stmt;

SET @payment_submitted_time_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'checkin_status'
      AND COLUMN_NAME = 'payment_submitted_time'
);
SET @payment_submitted_time_sql = IF(
    @payment_submitted_time_exists = 0,
    'ALTER TABLE checkin_status ADD COLUMN payment_submitted_time DATETIME NULL AFTER payment_submitted',
    'SELECT 1'
);
PREPARE payment_submitted_time_stmt FROM @payment_submitted_time_sql;
EXECUTE payment_submitted_time_stmt;
DEALLOCATE PREPARE payment_submitted_time_stmt;

SET @payment_proof_file_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'checkin_status'
      AND COLUMN_NAME = 'payment_proof_file_id'
);
SET @payment_proof_file_sql = IF(
    @payment_proof_file_exists = 0,
    'ALTER TABLE checkin_status ADD COLUMN payment_proof_file_id BIGINT NULL AFTER payment_submitted_time',
    'SELECT 1'
);
PREPARE payment_proof_file_stmt FROM @payment_proof_file_sql;
EXECUTE payment_proof_file_stmt;
DEALLOCATE PREPARE payment_proof_file_stmt;

SET @payment_proof_note_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'checkin_status'
      AND COLUMN_NAME = 'payment_proof_note'
);
SET @payment_proof_note_sql = IF(
    @payment_proof_note_exists = 0,
    'ALTER TABLE checkin_status ADD COLUMN payment_proof_note VARCHAR(255) NULL AFTER payment_proof_file_id',
    'SELECT 1'
);
PREPARE payment_proof_note_stmt FROM @payment_proof_note_sql;
EXECUTE payment_proof_note_stmt;
DEALLOCATE PREPARE payment_proof_note_stmt;

UPDATE checkin_status
SET payment_submitted = CASE WHEN paid = 1 THEN 1 ELSE COALESCE(payment_submitted, 0) END,
    payment_submitted_time = CASE
        WHEN paid = 1 AND payment_submitted_time IS NULL THEN paid_time
        ELSE payment_submitted_time
    END,
    payment_proof_note = CASE
        WHEN paid = 1 AND payment_proof_file_id IS NULL AND (payment_proof_note IS NULL OR payment_proof_note = '')
            THEN '历史缴费数据升级时补齐，未保留凭证附件'
        ELSE payment_proof_note
    END
WHERE paid = 1 OR payment_submitted IS NULL;
