-- 阶段十真实演示材料图片绑定脚本
-- 说明：
-- 1. 仅修复运行库中的演示材料文件绑定，不修改任何表结构。
-- 2. 原始范例文件来自 /home/lee/yry/shujuku/yaoqiu/agent/示例/ ，项目内仅复制一份到 upload/materials/1/。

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
    review_status = CASE id
        WHEN 1 THEN 'APPROVED'
        WHEN 2 THEN 'APPROVED'
        ELSE review_status
    END,
    remark = CASE id
        WHEN 1 THEN '阶段十真实演示录取通知书图片'
        WHEN 2 THEN '阶段十真实演示证件照图片'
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
    material_status = CASE id
        WHEN 1 THEN 'APPROVED'
        WHEN 6 THEN 'APPROVED'
        ELSE material_status
    END,
    submit_time = CASE id
        WHEN 1 THEN '2026-05-02 09:25:00'
        WHEN 6 THEN '2026-05-02 09:26:00'
        ELSE submit_time
    END,
    review_time = CASE id
        WHEN 1 THEN '2026-05-02 09:40:00'
        WHEN 6 THEN '2026-05-02 09:44:00'
        ELSE review_time
    END,
    review_comment = CASE id
        WHEN 1 THEN '录取通知书材料已确认'
        WHEN 6 THEN '证件照材料已确认'
        ELSE review_comment
    END,
    update_time = NOW()
WHERE id IN (1, 6);

UPDATE material_review
SET file_id = CASE id
        WHEN 1 THEN 1
        WHEN 2 THEN 2
        ELSE file_id
    END,
    review_comment = CASE id
        WHEN 1 THEN '录取通知书材料已确认'
        WHEN 2 THEN '证件照材料已确认'
        ELSE review_comment
    END,
    review_time = CASE id
        WHEN 1 THEN '2026-05-02 09:40:00'
        WHEN 2 THEN '2026-05-02 09:44:00'
        ELSE review_time
    END,
    update_time = NOW()
WHERE id IN (1, 2);
