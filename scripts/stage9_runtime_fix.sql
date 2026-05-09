-- 阶段九运行态修复脚本
-- 说明：
-- 1. 仅修复运行库演示数据，不修改任何表结构。
-- 2. 重点处理剩余中文脏数据、近期时间校准、材料文件元数据一致性。

UPDATE sys_user
SET real_name = '张晨',
    email = 'student001@freshman.edu.cn',
    update_time = NOW()
WHERE id = 3;

UPDATE student
SET name = '张晨',
    student_no = '202611040001',
    remark = '阶段九演示学生：最终报到完成'
WHERE id = 1
  AND admission_no = 'ADM20260001';

UPDATE student_detail
SET current_address = '江苏省南京市鼓楼区中山北路 1 号',
    family_address = '江苏省南京市鼓楼区中央路 88 号',
    emergency_contact_name = '张建国',
    arrival_station = '南京南站',
    transport_type = '高铁',
    health_note = '身体健康，无特殊病史',
    remark = '阶段九演示数据已修复',
    submit_time = '2026-04-28 09:20:00',
    arrival_time = '2026-05-02 09:30:00',
    update_time = NOW()
WHERE student_id = 1;

UPDATE dorm_building
SET building_name = CASE id
    WHEN 1 THEN '东区一号宿舍'
    WHEN 2 THEN '西区第一组团'
    ELSE building_name
END,
    update_time = NOW()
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
    upload_time = CASE id
        WHEN 1 THEN '2026-05-02 09:25:00'
        WHEN 2 THEN '2026-05-02 09:26:00'
        ELSE upload_time
    END,
    remark = CASE id
        WHEN 1 THEN '阶段九演示录取通知书图片'
        WHEN 2 THEN '阶段九演示证件照图片'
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
    submit_time = CASE id
        WHEN 1 THEN '2026-04-28 09:25:00'
        WHEN 6 THEN '2026-04-28 09:26:00'
        WHEN 15 THEN '2026-04-29 10:05:00'
        WHEN 16 THEN '2026-04-29 10:10:00'
        WHEN 25 THEN '2026-04-30 08:55:00'
        ELSE submit_time
    END,
    review_time = CASE id
        WHEN 1 THEN '2026-05-02 09:40:00'
        WHEN 6 THEN '2026-05-02 09:44:00'
        WHEN 25 THEN '2026-05-02 11:23:00'
        ELSE review_time
    END,
    review_comment = CASE id
        WHEN 1 THEN '录取通知书核验通过'
        WHEN 6 THEN '证件照审核通过'
        WHEN 25 THEN '党组织关系证明信息不完整，已驳回'
        ELSE review_comment
    END,
    update_time = NOW()
WHERE id IN (1, 6, 15, 16, 25);

UPDATE material_review
SET review_time = CASE id
        WHEN 1 THEN '2026-05-02 09:40:00'
        WHEN 2 THEN '2026-05-02 09:44:00'
        WHEN 3 THEN '2026-05-02 11:23:00'
        WHEN 4 THEN '2026-05-02 11:20:00'
        ELSE review_time
    END,
    update_time = NOW()
WHERE id IN (1, 2, 3, 4);

UPDATE item_issue_record
SET issue_time = CASE id
        WHEN 1 THEN '2026-05-02 10:30:00'
        WHEN 2 THEN '2026-05-02 10:31:00'
        WHEN 3 THEN '2026-05-02 10:32:00'
        WHEN 4 THEN '2026-05-02 10:33:00'
        WHEN 5 THEN '2026-05-02 10:34:00'
        WHEN 6 THEN '2026-05-02 10:50:00'
        WHEN 7 THEN '2026-05-02 10:51:00'
        WHEN 9 THEN '2026-05-02 10:52:00'
        WHEN 10 THEN '2026-05-02 10:53:00'
        ELSE issue_time
    END,
    receive_confirm_time = CASE id
        WHEN 1 THEN '2026-05-02 10:30:00'
        WHEN 2 THEN '2026-05-02 10:31:00'
        WHEN 3 THEN '2026-05-02 10:32:00'
        WHEN 4 THEN '2026-05-02 10:33:00'
        WHEN 5 THEN '2026-05-02 10:34:00'
        WHEN 6 THEN '2026-05-02 10:50:00'
        WHEN 7 THEN '2026-05-02 10:51:00'
        WHEN 9 THEN '2026-05-02 10:52:00'
        WHEN 10 THEN '2026-05-02 10:53:00'
        ELSE receive_confirm_time
    END,
    update_time = NOW()
WHERE id IN (1, 2, 3, 4, 5, 6, 7, 9, 10);

UPDATE checkin_status
SET info_completed_time = CASE id
        WHEN 1 THEN '2026-04-28 09:20:00'
        WHEN 2 THEN '2026-04-28 10:10:00'
        WHEN 3 THEN '2026-04-29 09:00:00'
        WHEN 4 THEN '2026-04-30 08:40:00'
        ELSE info_completed_time
    END,
    material_completed_time = CASE id
        WHEN 1 THEN '2026-05-02 09:45:00'
        WHEN 2 THEN '2026-05-02 10:26:00'
        ELSE material_completed_time
    END,
    paid_time = CASE id
        WHEN 1 THEN '2026-05-02 10:00:00'
        WHEN 2 THEN '2026-05-02 10:35:00'
        ELSE paid_time
    END,
    registered_time = CASE id
        WHEN 1 THEN '2026-05-02 10:05:00'
        WHEN 2 THEN '2026-05-02 10:40:00'
        ELSE registered_time
    END,
    items_issued_time = CASE id
        WHEN 1 THEN '2026-05-02 10:34:00'
        ELSE items_issued_time
    END,
    final_checked_time = CASE id
        WHEN 1 THEN '2026-05-02 10:40:00'
        ELSE final_checked_time
    END,
    update_time = NOW()
WHERE id IN (1, 2, 3, 4);

UPDATE import_batch
SET batch_no = 'IMP20260428001',
    file_name = 'freshman_students_2026_demo.csv',
    import_time = '2026-04-28 08:40:00',
    result_file_path = '/upload/import/result/IMP20260428001.csv',
    remark = '2026级课堂演示导入批次',
    update_time = NOW()
WHERE id = 1;

UPDATE operation_log
SET operation_time = CASE id
        WHEN 1 THEN '2026-04-28 08:45:00'
        WHEN 2 THEN '2026-05-02 11:23:00'
        ELSE operation_time
    END,
    create_time = CASE id
        WHEN 1 THEN '2026-04-28 08:45:00'
        WHEN 2 THEN '2026-05-02 11:23:00'
        ELSE create_time
    END
WHERE id IN (1, 2);
