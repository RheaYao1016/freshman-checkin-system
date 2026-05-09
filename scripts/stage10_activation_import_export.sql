-- =========================================================================
-- 阶段十：激活流程演示学生创建脚本
-- 说明：
--   本脚本重置一名专用待激活演示学生（林晓雨），用于从 /activate 激活页面
--   开始完整演示新生激活流程。
--
-- 前提条件：
--   1. init.sql 已执行（依赖 material_type 和 issued_item_type 表数据）
--   2. 若学生 ADM20269999 已存在，先清理旧数据再重建
--   3. 默认主线：`ADM20269999 / 林晓雨 / 123456 -> student_demo`
--
-- 创建内容：
--   1. sys_user（当前 username=admission_no，等待激活时修改）
--   2. student（关联该用户，状态为 ADMITTED）
--   3. student_detail（空，未填报）
--   4. checkin_status（NOT_STARTED）
--   5. student_material（每种材料类型一条，状态 PENDING）
--   6. item_issue_record（每种发放事项一条，状态 PENDING）
-- =========================================================================

SET NAMES utf8mb4;
USE freshman_checkin;

START TRANSACTION;

SET @demo_password_hash = '$2y$10$OtT.xoK0TVvWP6fDeDj/0eyjEK42G/EE3vmkX1qXbtMWOAqXjR4ai';

SET @existing_student_id = (
    SELECT id
    FROM student
    WHERE admission_no = 'ADM20269999'
    LIMIT 1
);

SET @existing_user_id = (
    SELECT user_id
    FROM student
    WHERE id = @existing_student_id
    LIMIT 1
);

DELETE FROM material_review
WHERE student_id = @existing_student_id;

DELETE FROM file_record
WHERE student_id = @existing_student_id;

DELETE FROM item_issue_record
WHERE student_id = @existing_student_id;

DELETE FROM student_material
WHERE student_id = @existing_student_id;

DELETE FROM checkin_status
WHERE student_id = @existing_student_id;

DELETE FROM student_detail
WHERE student_id = @existing_student_id;

DELETE FROM student
WHERE id = @existing_student_id;

DELETE FROM sys_user
WHERE id = @existing_user_id;

DELETE FROM sys_user
WHERE role = 'STUDENT'
  AND username IN ('ADM20269999', 'student_demo');

INSERT INTO sys_user (
    username, password_hash, real_name, role, phone, email, avatar, status,
    last_login_time, remark, create_time, update_time, deleted
) VALUES (
    'ADM20269999', @demo_password_hash, '林晓雨', 'STUDENT', NULL, NULL, NULL, 1,
    NULL, '专用待激活演示学生账号，初始 username 等于录取编号', NOW(), NOW(), 0
);

SET @demo_user_id = LAST_INSERT_ID();

INSERT INTO student (
    user_id, admission_no, student_no, name, gender, id_card, birth_date,
    enrollment_year, college_id, major_id, class_id, dorm_room_id, admission_type,
    student_status, source_batch_id, status, remark, version, create_time, update_time, deleted
) VALUES (
    @demo_user_id, 'ADM20269999', '202611049999', '林晓雨', '女', '110101200611123456', '2006-11-12',
    2026,
    (SELECT id FROM college WHERE college_code = 'CS' AND deleted = 0 LIMIT 1),
    (SELECT id FROM major WHERE major_code = 'CS01' AND deleted = 0 LIMIT 1),
    (SELECT id FROM class_info WHERE class_code = 'CS2601' AND deleted = 0 LIMIT 1),
    3,
    '普通本科', 'ADMITTED', NULL, 1, '专用待激活演示学生：用于从 /activate 开始演示', 0, NOW(), NOW(), 0
);

SET @demo_student_id = LAST_INSERT_ID();

INSERT INTO student_detail (
    student_id, phone, email, nation, political_status, native_place,
    household_address, current_address, family_address, emergency_contact_name,
    emergency_contact_relation, emergency_contact_phone, arrival_time, arrival_station,
    transport_type, need_pickup, health_note, fill_status, submit_time, remark,
    version, create_time, update_time
) VALUES (
    @demo_student_id, NULL, NULL, NULL, NULL, NULL,
    NULL, NULL, NULL, NULL,
    NULL, NULL, NULL, NULL,
    NULL, 0, NULL, 0, NULL, '尚未完成信息填报，适合课堂从激活开始演示',
    0, NOW(), NOW()
);

INSERT INTO checkin_status (
    student_id, info_completed, info_completed_time, material_completed,
    material_completed_time, material_operator_id, payment_submitted, payment_submitted_time,
    payment_proof_file_id, payment_proof_note, paid, paid_time, paid_operator_id,
    registered, registered_time, registered_operator_id, items_issued,
    items_issued_time, items_operator_id, final_checked, final_checked_time,
    final_operator_id, current_step, abnormal_flag, abnormal_reason, remark,
    version, create_time, update_time
) VALUES (
    @demo_student_id, 0, NULL, 0,
    NULL, NULL, 0, NULL, NULL, NULL, 0, NULL, NULL,
    0, NULL, NULL, 0,
    NULL, NULL, 0, NULL,
    NULL, 'NOT_STARTED', 0, NULL, '专用待激活演示学生，尚未开始报到流程',
    0, NOW(), NOW()
);

INSERT INTO student_material (
    student_id, material_type_id, required_flag, submit_mode, material_status,
    submit_time, receive_time, receiver_id, latest_file_id, reviewer_id, review_time,
    review_comment, version, remark, create_time, update_time
)
SELECT
    @demo_student_id,
    mt.id,
    mt.default_required,
    mt.submit_mode,
    'PENDING',
    NULL, NULL, NULL, NULL, NULL, NULL,
    NULL, 0, '专用待激活演示材料，默认未提交', NOW(), NOW()
FROM material_type mt
WHERE mt.deleted = 0
  AND mt.status = 1
ORDER BY mt.sort_order ASC, mt.id ASC;

INSERT INTO item_issue_record (
    student_id, item_type_id, item_identifier, issue_status, issue_time,
    issuer_id, receive_confirm_time, version, remark, create_time, update_time
)
SELECT
    @demo_student_id,
    it.id,
    NULL,
    'PENDING',
    NULL,
    NULL,
    NULL,
    0,
    '专用待激活演示事项，默认未发放',
    NOW(),
    NOW()
FROM issued_item_type it
WHERE it.deleted = 0
  AND it.status = 1
ORDER BY it.sort_order ASC, it.id ASC;

COMMIT;
