-- =========================================================================
-- 阶段十一：学生联系人信息修复脚本
-- 说明：
--   修复演示数据中学生A（张晨/student001）的紧急联系人关系字段，
--   将 student_detail.emergency_contact_relation 设置为"父亲"。
--
-- 前提条件：
--   1. init.sql 已执行
--   2. 学生 A（ADM20260001 / student001）存在
-- =========================================================================

SET NAMES utf8mb4;
USE freshman_checkin;

UPDATE student_detail sd
JOIN student s ON s.id = sd.student_id
JOIN sys_user u ON u.id = s.user_id
SET sd.emergency_contact_relation = '父亲'
WHERE s.admission_no = 'ADM20260001'
   OR u.username = 'student001';
