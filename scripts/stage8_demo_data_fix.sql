-- 阶段八运行库演示数据修复脚本
-- 说明：
-- 1. 仅修复运行中的演示数据，不修改任何表结构。
-- 2. 若数据库重新由 init.sql 初始化，且未再次写入脏数据，则无需重复修复。

UPDATE sys_user
SET real_name = '张晨',
    email = 'student001@freshman.edu.cn',
    remark = '阶段八演示学生账号'
WHERE id = 3;

UPDATE student
SET name = '张晨',
    student_no = '202611040001',
    remark = '阶段八演示学生：最终报到完成'
WHERE id = 1
  AND admission_no = 'ADM20260001';

UPDATE student_detail
SET current_address = '江苏省南京市鼓楼区中山北路 1 号',
    family_address = '江苏省南京市鼓楼区中央路 88 号',
    emergency_contact_name = '张建国',
    health_note = '身体健康，无特殊病史',
    remark = '阶段八演示数据已修复'
WHERE student_id = 1;

UPDATE dorm_building
SET building_name = CASE id
    WHEN 1 THEN '东区一号宿舍'
    WHEN 2 THEN '西区第一组团'
    ELSE building_name
END
WHERE id IN (1, 2);

UPDATE file_record
SET original_name = CASE id
        WHEN 1 THEN '录取通知书-张晨.png'
        WHEN 2 THEN '近期免冠证件照-张晨.png'
        ELSE original_name
    END,
    stored_name = CASE id
        WHEN 1 THEN 'demo_admission_notice_zhangchen.png'
        WHEN 2 THEN 'demo_id_photo_zhangchen.png'
        ELSE stored_name
    END,
    file_path = CASE id
        WHEN 1 THEN 'materials/1/demo_admission_notice_zhangchen.png'
        WHEN 2 THEN 'materials/1/demo_id_photo_zhangchen.png'
        ELSE file_path
    END,
    mime_type = CASE id
        WHEN 1 THEN 'image/png'
        WHEN 2 THEN 'image/png'
        ELSE mime_type
    END,
    file_size = CASE id
        WHEN 1 THEN 2259491
        WHEN 2 THEN 1563862
        ELSE file_size
    END,
    remark = CASE id
        WHEN 1 THEN '阶段八演示录取通知书图片'
        WHEN 2 THEN '阶段八演示证件照'
        ELSE remark
    END,
    update_time = NOW()
WHERE id IN (1, 2);

UPDATE student_material
SET latest_file_id = CASE id
        WHEN 1 THEN 1
        WHEN 6 THEN 2
        ELSE latest_file_id
    END,
    review_comment = CASE id
        WHEN 1 THEN '录取通知书核验通过'
        WHEN 6 THEN '证件照审核通过'
        ELSE review_comment
    END,
    update_time = NOW()
WHERE id IN (1, 6);
