-- =========================================================================
-- 运行库全量收敛到 2026 基线脚本
-- 说明：
--   1. 用于长期复用的演示库，把旧的 2024 / 2401 运行数据一次性迁到 2026 / 2601。
--   2. 仅修复演示运行库数据，不修改任何表结构。
--   3. 可重复执行；优先按业务键（班级编码、专业编码、学生演示账号、材料编码等）更新，
--      避免依赖不稳定的自增 ID 排布。
--   4. 空库首次启动仍应使用 docker/init.sql，本脚本不替代初始化脚本。
-- =========================================================================

SET NAMES utf8mb4;
USE freshman_checkin;

START TRANSACTION;

DROP TEMPORARY TABLE IF EXISTS tmp_target_classes;
CREATE TEMPORARY TABLE tmp_target_classes (
    major_code VARCHAR(50) NOT NULL,
    college_code VARCHAR(50) NOT NULL,
    legacy_code VARCHAR(50) NOT NULL,
    target_code VARCHAR(50) NOT NULL,
    target_name VARCHAR(100) NOT NULL
);

INSERT INTO tmp_target_classes (major_code, college_code, legacy_code, target_code, target_name) VALUES
    ('SE', 'CS', 'SE2401', 'SE2601', '软件工程2601班'),
    ('CS01', 'CS', 'CS2401', 'CS2601', '计算机2601班'),
    ('ACC', 'MGMT', 'ACC2401', 'ACC2601', '会计2601班');

DROP TEMPORARY TABLE IF EXISTS tmp_demo_students;
CREATE TEMPORARY TABLE tmp_demo_students (
    login_username VARCHAR(50) NOT NULL,
    student_name VARCHAR(50) NOT NULL,
    old_admission_no VARCHAR(50) NOT NULL,
    new_admission_no VARCHAR(50) NOT NULL,
    new_student_no VARCHAR(50) NOT NULL,
    college_code VARCHAR(50) NOT NULL,
    major_code VARCHAR(50) NOT NULL,
    target_class_code VARCHAR(50) NOT NULL,
    target_remark VARCHAR(255) NOT NULL,
    gender VARCHAR(10) NOT NULL,
    id_card VARCHAR(30) NOT NULL,
    birth_date DATE NOT NULL,
    dorm_room_id BIGINT NULL,
    user_phone VARCHAR(20) NOT NULL,
    user_email VARCHAR(100) NOT NULL,
    detail_phone VARCHAR(20) NULL,
    detail_email VARCHAR(100) NULL,
    nation VARCHAR(20) NULL,
    political_status VARCHAR(30) NULL,
    native_place VARCHAR(100) NULL,
    household_address VARCHAR(255) NULL,
    current_address VARCHAR(255) NULL,
    family_address VARCHAR(255) NULL,
    emergency_contact_name VARCHAR(50) NULL,
    emergency_contact_relation VARCHAR(20) NULL,
    emergency_contact_phone VARCHAR(20) NULL,
    arrival_time DATETIME NULL,
    arrival_station VARCHAR(100) NULL,
    transport_type VARCHAR(20) NULL,
    need_pickup TINYINT(1) NOT NULL,
    health_note VARCHAR(255) NULL,
    fill_status TINYINT(1) NOT NULL,
    submit_time DATETIME NULL,
    detail_remark VARCHAR(255) NULL
);

INSERT INTO tmp_demo_students (
    login_username, student_name, old_admission_no, new_admission_no, new_student_no,
    college_code, major_code, target_class_code, target_remark,
    gender, id_card, birth_date, dorm_room_id, user_phone, user_email,
    detail_phone, detail_email, nation, political_status, native_place,
    household_address, current_address, family_address,
    emergency_contact_name, emergency_contact_relation, emergency_contact_phone,
    arrival_time, arrival_station, transport_type, need_pickup, health_note,
    fill_status, submit_time, detail_remark
) VALUES
    ('student001', '张晨', 'ADM20240001', 'ADM20260001', '202611040001', 'CS', 'SE', 'SE2601', '学生A：最终报到完成',
     '男', '110101200601010011', '2006-01-01', 1, '13800000003', 'student001@freshman.edu.cn',
     '13800010001', 'zhangchen@student.edu.cn', '汉族', '共青团员', '江苏南京',
     '江苏省南京市鼓楼区1号', '江苏省南京市鼓楼区1号', '江苏省南京市鼓楼区1号',
     '张父', '父亲', '13910000001', '2026-05-02 09:30:00', '南京南站', '高铁', 0, '健康',
     1, '2026-04-28 10:00:00', '信息已完成'),
    ('student002', '李明', 'ADM20240002', 'ADM20260002', '202611040002', 'CS', 'CS01', 'CS2601', '学生B：已缴费已注册，宿舍钥匙未发放',
     '男', '110101200602020022', '2006-02-02', 2, '13800000004', 'student002@freshman.edu.cn',
     '13800010002', 'liming@student.edu.cn', '汉族', '共青团员', '山东青岛',
     '山东省青岛市市南区2号', '山东省青岛市市南区2号', '山东省青岛市市南区2号',
     '李母', '母亲', '13910000002', '2026-05-02 13:30:00', '青岛站', '火车', 0, '健康',
     1, '2026-04-28 11:00:00', '信息已完成'),
    ('student003', '赵雪', 'ADM20240003', 'ADM20260003', '202612010001', 'MGMT', 'ACC', 'ACC2601', '学生C：已填报信息，部分材料已上传',
     '女', '110101200603030033', '2006-03-03', 3, '13800000005', 'student003@freshman.edu.cn',
     '13800010003', 'zhaoxue@student.edu.cn', '汉族', '群众', '浙江杭州',
     '浙江省杭州市西湖区3号', '浙江省杭州市西湖区3号', '浙江省杭州市西湖区3号',
     '赵父', '父亲', '13910000003', '2026-05-03 09:00:00', '杭州东站', '高铁', 1, '需要接站',
     1, '2026-04-29 09:00:00', '信息已完成'),
    ('student004', '陈宇', 'ADM20240004', 'ADM20260004', '202611040003', 'CS', 'SE', 'SE2601', '学生D：党组织关系证明驳回',
     '男', '110101200604040044', '2006-04-04', 1, '13800000006', 'student004@freshman.edu.cn',
     '13800010004', 'chenyu@student.edu.cn', '汉族', '中共预备党员', '河南郑州',
     '河南省郑州市金水区4号', '河南省郑州市金水区4号', '河南省郑州市金水区4号',
     '陈母', '母亲', '13910000004', '2026-05-03 11:00:00', '郑州东站', '高铁', 0, '健康',
     1, '2026-04-29 11:00:00', '信息已完成'),
    ('student005', '周婷', 'ADM20240005', 'ADM20260005', '202612010002', 'MGMT', 'ACC', 'ACC2601', '学生E：完全未报到',
     '女', '110101200605050055', '2006-05-05', 4, '13800000007', 'student005@freshman.edu.cn',
     NULL, NULL, NULL, NULL, NULL,
     NULL, NULL, NULL,
     NULL, NULL, NULL, NULL, NULL, NULL, 0, NULL,
     0, NULL, '尚未填报'),
    ('student006', '林悦', '', 'ADM20260006', '202611040004', 'CS', 'CS01', 'CS2601', '学生F：材料与缴费已完成，待注册',
     '女', '110101200606060066', '2006-06-06', 3, '13800000008', 'student006@freshman.edu.cn',
     '13800010006', 'linyue@student.edu.cn', '汉族', '共青团员', '浙江宁波',
     '浙江省宁波市海曙区6号', '浙江省宁波市海曙区6号', '浙江省宁波市海曙区6号',
     '林母', '母亲', '13910000006', '2026-05-03 13:00:00', '宁波站', '高铁', 0, '健康',
     1, '2026-04-29 14:00:00', '待注册演示账号'),
    ('student007', '吴彬', '', 'ADM20260007', '202611040005', 'CS', 'SE', 'SE2601', '学生G：已注册，待发放多项物品',
     '男', '110101200607070077', '2006-07-07', 2, '13800000009', 'student007@freshman.edu.cn',
     '13800010007', 'wubin@student.edu.cn', '汉族', '群众', '安徽合肥',
     '安徽省合肥市蜀山区7号', '安徽省合肥市蜀山区7号', '安徽省合肥市蜀山区7号',
     '吴父', '父亲', '13910000007', '2026-05-04 09:20:00', '合肥南站', '高铁', 0, '健康',
     1, '2026-04-30 09:00:00', '待发放多项物品'),
    ('student008', '顾然', '', 'ADM20260008', '202612010003', 'MGMT', 'ACC', 'ACC2601', '学生H：材料已完成，待缴费',
     '男', '110101200608080088', '2006-08-08', 1, '13800000010', 'student008@freshman.edu.cn',
     '13800010008', 'guran@student.edu.cn', '汉族', '共青团员', '江西南昌',
     '江西省南昌市东湖区8号', '江西省南昌市东湖区8号', '江西省南昌市东湖区8号',
     '顾母', '母亲', '13910000008', '2026-05-04 10:00:00', '南昌西站', '高铁', 0, '健康',
     1, '2026-04-30 10:00:00', '待缴费演示账号'),
    ('student009', '许安然', '', 'ADM20260009', '202611040006', 'CS', 'CS01', 'CS2601', '学生I：信息已填，待材料审核',
     '女', '110101200609090099', '2006-09-09', 3, '13800000011', 'student009@freshman.edu.cn',
     '13800010009', 'xuanran@student.edu.cn', '汉族', '群众', '湖南长沙',
     '湖南省长沙市岳麓区9号', '湖南省长沙市岳麓区9号', '湖南省长沙市岳麓区9号',
     '许父', '父亲', '13910000009', '2026-05-04 10:30:00', '长沙南站', '高铁', 1, '需要接站',
     1, '2026-04-30 10:30:00', '待材料审核'),
    ('student010', '程远航', '', 'ADM20260010', '202611040007', 'CS', 'SE', 'SE2601', '学生J：事项已发放，待最终报到',
     '男', '110101200610101010', '2006-10-10', 1, '13800000012', 'student010@freshman.edu.cn',
     '13800010010', 'chengyuanhang@student.edu.cn', '汉族', '共青团员', '湖北武汉',
     '湖北省武汉市洪山区10号', '湖北省武汉市洪山区10号', '湖北省武汉市洪山区10号',
     '程母', '母亲', '13910000010', '2026-05-04 11:00:00', '武汉站', '高铁', 0, '健康',
     1, '2026-04-30 11:00:00', '待最终报到演示账号'),
    ('student011', '沈嘉木', '', 'ADM20260011', '202612010004', 'MGMT', 'ACC', 'ACC2601', '学生K：材料异常待处理',
     '男', '110101200611111111', '2006-11-11', 2, '13800000013', 'student011@freshman.edu.cn',
     '13800010011', 'shenjiamu@student.edu.cn', '汉族', '群众', '福建厦门',
     '福建省厦门市思明区11号', '福建省厦门市思明区11号', '福建省厦门市思明区11号',
     '沈父', '父亲', '13910000011', '2026-05-04 11:20:00', '厦门北站', '高铁', 0, '脚踝扭伤，需人工跟进',
     1, '2026-04-30 11:20:00', '异常待处理'),
    ('student012', '唐思涵', '', 'ADM20260012', '202611040008', 'CS', 'CS01', 'CS2601', '学生L：已注册，待发放多项物品',
     '女', '110101200612121212', '2006-12-12', 4, '13800000014', 'student012@freshman.edu.cn',
     '13800010012', 'tangsihan@student.edu.cn', '汉族', '共青团员', '江苏苏州',
     '江苏省苏州市姑苏区12号', '江苏省苏州市姑苏区12号', '江苏省苏州市姑苏区12号',
     '唐母', '母亲', '13910000012', '2026-05-04 13:20:00', '苏州站', '高铁', 0, '健康',
     1, '2026-04-30 13:20:00', '待发放多项物品'),
    ('student013', '赵新宇', '', 'ADM20260013', '202611040009', 'CS', 'SE', 'SE2601', '学生M：已缴费，待注册',
     '男', '110101200601131313', '2006-01-13', 2, '13800000015', 'student013@freshman.edu.cn',
     '13800010013', 'zhaoxinyu@student.edu.cn', '汉族', '共青团员', '河北石家庄',
     '河北省石家庄市长安区13号', '河北省石家庄市长安区13号', '河北省石家庄市长安区13号',
     '赵母', '母亲', '13910000013', '2026-05-04 14:00:00', '石家庄站', '高铁', 0, '健康',
     1, '2026-04-30 14:00:00', '待注册演示账号'),
    ('student014', '周书禾', '', 'ADM20260014', '202612010005', 'MGMT', 'ACC', 'ACC2601', '学生N：材料已完成，待缴费',
     '女', '110101200602141414', '2006-02-14', 4, '13800000016', 'student014@freshman.edu.cn',
     '13800010014', 'zhoushuhe@student.edu.cn', '汉族', '群众', '广东广州',
     '广东省广州市天河区14号', '广东省广州市天河区14号', '广东省广州市天河区14号',
     '周父', '父亲', '13910000014', '2026-05-04 14:20:00', '广州南站', '高铁', 0, '健康',
     1, '2026-04-30 14:20:00', '待缴费演示账号'),
    ('student015', '苏晴', '', 'ADM20260015', '202612010006', 'MGMT', 'ACC', 'ACC2601', '学生O：信息已填，待材料审核',
     '女', '110101200603151515', '2006-03-15', 3, '13800000017', 'student015@freshman.edu.cn',
     '13800010015', 'suqing@student.edu.cn', '汉族', '共青团员', '四川成都',
     '四川省成都市武侯区15号', '四川省成都市武侯区15号', '四川省成都市武侯区15号',
     '苏母', '母亲', '13910000015', '2026-05-04 15:00:00', '成都东站', '高铁', 1, '需要接站',
     1, '2026-04-30 15:00:00', '待材料审核');

INSERT INTO class_info (
    class_code, class_name, college_id, major_id, enrollment_year, status, remark, create_time, update_time, deleted
)
SELECT
    tc.target_code,
    tc.target_name,
    c.id,
    m.id,
    2026,
    1,
    '运行库已收敛到2026基线',
    NOW(),
    NOW(),
    0
FROM tmp_target_classes tc
JOIN college c ON c.college_code = tc.college_code AND c.deleted = 0
JOIN major m ON m.major_code = tc.major_code AND m.deleted = 0
WHERE NOT EXISTS (
    SELECT 1
    FROM class_info ci
    WHERE ci.class_code = tc.target_code
      AND ci.deleted = 0
);

DROP TEMPORARY TABLE IF EXISTS tmp_class_merge;
CREATE TEMPORARY TABLE tmp_class_merge AS
SELECT
    old_ci.id AS old_class_id,
    new_ci.id AS target_class_id,
    tc.legacy_code,
    tc.target_code
FROM tmp_target_classes tc
JOIN class_info old_ci
    ON old_ci.class_code = tc.legacy_code
   AND old_ci.deleted = 0
JOIN class_info new_ci
    ON new_ci.class_code = tc.target_code
   AND new_ci.deleted = 0
WHERE old_ci.id <> new_ci.id;

UPDATE class_counselor old_cc
JOIN tmp_class_merge m ON old_cc.class_id = m.old_class_id
JOIN class_counselor target_cc
    ON target_cc.class_id = m.target_class_id
   AND target_cc.counselor_id = old_cc.counselor_id
   AND target_cc.deleted = 0
SET old_cc.deleted = 1,
    old_cc.status = 0,
    old_cc.remark = '旧2024班级辅导员关联已并入2026基线',
    old_cc.update_time = NOW()
WHERE old_cc.deleted = 0;

UPDATE class_counselor cc
JOIN tmp_class_merge m ON cc.class_id = m.old_class_id
SET cc.class_id = m.target_class_id,
    cc.update_time = NOW()
WHERE cc.deleted = 0;

UPDATE student s
JOIN tmp_class_merge m ON s.class_id = m.old_class_id
SET s.class_id = m.target_class_id,
    s.update_time = NOW()
WHERE s.deleted = 0;

UPDATE class_info legacy_ci
JOIN tmp_class_merge m ON legacy_ci.id = m.old_class_id
SET legacy_ci.deleted = 1,
    legacy_ci.status = 0,
    legacy_ci.class_code = CONCAT('LEGACY_', legacy_ci.id),
    legacy_ci.class_name = CONCAT(LEFT(legacy_ci.class_name, 88), '(旧库已迁移)'),
    legacy_ci.remark = '旧2024班级已并入2026基线',
    legacy_ci.update_time = NOW();

UPDATE class_info ci
JOIN tmp_target_classes tc ON ci.class_code = tc.target_code
JOIN college c ON c.college_code = tc.college_code AND c.deleted = 0
JOIN major m ON m.major_code = tc.major_code AND m.deleted = 0
SET ci.class_name = tc.target_name,
    ci.college_id = c.id,
    ci.major_id = m.id,
    ci.enrollment_year = 2026,
    ci.status = 1,
    ci.remark = '2026级基线班级',
    ci.update_time = NOW()
WHERE ci.deleted = 0;

UPDATE counselor c
JOIN sys_user u ON u.id = c.user_id
SET c.counselor_no = 'T2026001',
    c.remark = '2026级默认辅导员',
    c.update_time = NOW()
WHERE c.deleted = 0
  AND (u.username = 'teacher001' OR c.counselor_no IN ('T2024001', 'T2025001', 'T2026001'));

UPDATE class_counselor cc
JOIN counselor c ON c.id = cc.counselor_id AND c.deleted = 0
JOIN class_info ci ON ci.id = cc.class_id AND ci.deleted = 0
SET cc.start_date = CASE
        WHEN cc.start_date IS NULL OR YEAR(cc.start_date) < 2026 THEN '2026-04-01'
        ELSE cc.start_date
    END,
    cc.end_date = CASE
        WHEN cc.end_date IS NOT NULL AND YEAR(cc.end_date) < 2026
            THEN TIMESTAMPADD(YEAR, 2026 - YEAR(cc.end_date), cc.end_date)
        ELSE cc.end_date
    END,
    cc.status = 1,
    cc.remark = CASE
        WHEN ci.class_code = 'SE2601' THEN '软件工程主辅导员'
        WHEN ci.class_code = 'CS2601' THEN '计算机主辅导员'
        WHEN ci.class_code = 'ACC2601' THEN '会计主辅导员'
        ELSE cc.remark
    END,
    cc.update_time = NOW()
WHERE cc.deleted = 0
  AND c.counselor_no = 'T2026001';

UPDATE student s
JOIN sys_user u ON u.id = s.user_id
JOIN tmp_demo_students ds
    ON u.username IN (ds.login_username, ds.old_admission_no, ds.new_admission_no)
    OR s.admission_no IN (ds.old_admission_no, ds.new_admission_no)
    OR s.name = ds.student_name
JOIN college c ON c.college_code = ds.college_code AND c.deleted = 0
JOIN major m ON m.major_code = ds.major_code AND m.deleted = 0
JOIN class_info ci ON ci.class_code = ds.target_class_code AND ci.deleted = 0
SET s.admission_no = ds.new_admission_no,
    s.student_no = ds.new_student_no,
    s.name = ds.student_name,
    s.enrollment_year = 2026,
    s.college_id = c.id,
    s.major_id = m.id,
    s.class_id = ci.id,
    s.remark = ds.target_remark,
    s.update_time = NOW()
WHERE s.deleted = 0;

INSERT INTO sys_user (
    username, password_hash, real_name, role, phone, email, avatar, status,
    last_login_time, remark, create_time, update_time, deleted
)
SELECT
    ds.login_username,
    '$2y$10$OtT.xoK0TVvWP6fDeDj/0eyjEK42G/EE3vmkX1qXbtMWOAqXjR4ai',
    ds.student_name,
    'STUDENT',
    ds.user_phone,
    ds.user_email,
    NULL,
    1,
    NULL,
    ds.target_remark,
    NOW(),
    NOW(),
    0
FROM tmp_demo_students ds
WHERE NOT EXISTS (
    SELECT 1 FROM sys_user u WHERE u.username = ds.login_username AND u.deleted = 0
);

UPDATE sys_user u
JOIN student s ON s.user_id = u.id AND s.deleted = 0
JOIN tmp_demo_students ds ON s.admission_no = ds.new_admission_no
SET u.username = CASE
        WHEN u.username IN (ds.old_admission_no, ds.new_admission_no) THEN ds.new_admission_no
        ELSE u.username
    END,
    u.real_name = ds.student_name,
    u.remark = CASE
        WHEN u.remark IS NULL THEN NULL
        ELSE REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(u.remark,
            'ADM20240001', 'ADM20260001'),
            'ADM20240002', 'ADM20260002'),
            'ADM20240003', 'ADM20260003'),
            'ADM20240004', 'ADM20260004'),
            'ADM20240005', 'ADM20260005'),
            '2024', '2026')
    END,
    u.update_time = NOW()
WHERE u.deleted = 0;

UPDATE sys_user u
JOIN tmp_demo_students ds ON u.username = ds.login_username
SET u.real_name = ds.student_name,
    u.phone = ds.user_phone,
    u.email = ds.user_email,
    u.role = 'STUDENT',
    u.status = 1,
    u.remark = ds.target_remark,
    u.update_time = NOW()
WHERE u.deleted = 0;

INSERT INTO student (
    user_id, admission_no, student_no, name, gender, id_card, birth_date,
    enrollment_year, college_id, major_id, class_id, dorm_room_id, admission_type,
    student_status, source_batch_id, status, remark, version, create_time, update_time, deleted
)
SELECT
    u.id,
    ds.new_admission_no,
    ds.new_student_no,
    ds.student_name,
    ds.gender,
    ds.id_card,
    ds.birth_date,
    2026,
    c.id,
    m.id,
    ci.id,
    ds.dorm_room_id,
    '普通本科',
    CASE
        WHEN ds.new_admission_no = 'ADM20260001' THEN 'CHECKED_IN'
        ELSE 'ADMITTED'
    END,
    ib.id,
    1,
    ds.target_remark,
    CASE
        WHEN ds.new_admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260004') THEN 1
        ELSE 0
    END,
    NOW(),
    NOW(),
    0
FROM tmp_demo_students ds
JOIN sys_user u ON u.username = ds.login_username AND u.deleted = 0
JOIN college c ON c.college_code = ds.college_code AND c.deleted = 0
JOIN major m ON m.major_code = ds.major_code AND m.deleted = 0
JOIN class_info ci ON ci.class_code = ds.target_class_code AND ci.deleted = 0
LEFT JOIN import_batch ib ON ib.batch_no = 'IMP20260428001'
WHERE NOT EXISTS (
    SELECT 1
    FROM student s
    WHERE s.deleted = 0
      AND (s.user_id = u.id OR s.admission_no = ds.new_admission_no OR s.student_no = ds.new_student_no)
);

UPDATE student s
JOIN tmp_demo_students ds ON s.admission_no = ds.new_admission_no AND s.deleted = 0
SET s.gender = ds.gender,
    s.id_card = ds.id_card,
    s.birth_date = ds.birth_date,
    s.dorm_room_id = ds.dorm_room_id,
    s.admission_type = '普通本科',
    s.student_status = CASE
        WHEN ds.new_admission_no = 'ADM20260001' THEN 'CHECKED_IN'
        ELSE 'ADMITTED'
    END,
    s.source_batch_id = COALESCE(s.source_batch_id, (SELECT ib.id FROM import_batch ib WHERE ib.batch_no = 'IMP20260428001' LIMIT 1)),
    s.status = 1,
    s.remark = ds.target_remark,
    s.version = CASE
        WHEN ds.new_admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260004') THEN 1
        ELSE 0
    END,
    s.update_time = NOW();

INSERT INTO student_detail (
    student_id, phone, email, nation, political_status, native_place,
    household_address, current_address, family_address, emergency_contact_name,
    emergency_contact_relation, emergency_contact_phone, arrival_time, arrival_station,
    transport_type, need_pickup, health_note, fill_status, submit_time, remark,
    version, create_time, update_time
)
SELECT
    s.id,
    ds.detail_phone,
    ds.detail_email,
    ds.nation,
    ds.political_status,
    ds.native_place,
    ds.household_address,
    ds.current_address,
    ds.family_address,
    ds.emergency_contact_name,
    ds.emergency_contact_relation,
    ds.emergency_contact_phone,
    ds.arrival_time,
    ds.arrival_station,
    ds.transport_type,
    ds.need_pickup,
    ds.health_note,
    ds.fill_status,
    ds.submit_time,
    ds.detail_remark,
    CASE
        WHEN ds.new_admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260003', 'ADM20260004') THEN 1
        ELSE 0
    END,
    NOW(),
    NOW()
FROM tmp_demo_students ds
JOIN student s ON s.admission_no = ds.new_admission_no AND s.deleted = 0
WHERE NOT EXISTS (
    SELECT 1 FROM student_detail sd WHERE sd.student_id = s.id
);

UPDATE student_detail sd
JOIN student s ON s.id = sd.student_id AND s.deleted = 0
JOIN tmp_demo_students ds ON s.admission_no = ds.new_admission_no
SET sd.phone = ds.detail_phone,
    sd.email = ds.detail_email,
    sd.nation = ds.nation,
    sd.political_status = ds.political_status,
    sd.native_place = ds.native_place,
    sd.household_address = ds.household_address,
    sd.current_address = ds.current_address,
    sd.family_address = ds.family_address,
    sd.emergency_contact_name = ds.emergency_contact_name,
    sd.emergency_contact_relation = ds.emergency_contact_relation,
    sd.emergency_contact_phone = ds.emergency_contact_phone,
    sd.arrival_time = ds.arrival_time,
    sd.arrival_station = ds.arrival_station,
    sd.transport_type = ds.transport_type,
    sd.need_pickup = ds.need_pickup,
    sd.health_note = ds.health_note,
    sd.fill_status = ds.fill_status,
    sd.submit_time = ds.submit_time,
    sd.remark = ds.detail_remark,
    sd.version = CASE
        WHEN ds.new_admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260003', 'ADM20260004') THEN 1
        ELSE 0
    END,
    sd.update_time = NOW();

UPDATE student_detail sd
JOIN student s ON s.id = sd.student_id AND s.deleted = 0
JOIN tmp_demo_students ds ON s.admission_no = ds.new_admission_no
SET sd.arrival_time = CASE
        WHEN sd.arrival_time IS NOT NULL AND YEAR(sd.arrival_time) < 2026
            THEN TIMESTAMPADD(YEAR, 2026 - YEAR(sd.arrival_time), sd.arrival_time)
        ELSE sd.arrival_time
    END,
    sd.submit_time = CASE
        WHEN sd.submit_time IS NOT NULL AND YEAR(sd.submit_time) < 2026
            THEN TIMESTAMPADD(YEAR, 2026 - YEAR(sd.submit_time), sd.submit_time)
        ELSE sd.submit_time
    END,
    sd.remark = CASE
        WHEN sd.remark IS NULL THEN NULL
        ELSE REPLACE(REPLACE(sd.remark, '2024', '2026'), '2401', '2601')
    END,
    sd.update_time = NOW();

UPDATE import_batch ib
JOIN (
    SELECT DISTINCT s.source_batch_id AS batch_id
    FROM student s
    JOIN tmp_demo_students ds ON s.admission_no = ds.new_admission_no
    WHERE s.source_batch_id IS NOT NULL
) demo_batch ON demo_batch.batch_id = ib.id
SET ib.batch_no = 'IMP20260428001',
    ib.file_name = 'freshman_students_2026_demo.csv',
    ib.import_time = CASE
        WHEN ib.import_time IS NOT NULL AND YEAR(ib.import_time) < 2026
            THEN TIMESTAMPADD(YEAR, 2026 - YEAR(ib.import_time), ib.import_time)
        ELSE ib.import_time
    END,
    ib.result_file_path = '/upload/import/result/IMP20260428001.csv',
    ib.remark = '2026级课堂演示导入批次',
    ib.update_time = NOW()
WHERE ib.status IS NOT NULL;

UPDATE operation_log ol
SET ol.operation_desc = CASE
        WHEN ol.operation_desc IS NULL THEN NULL
        ELSE REPLACE(REPLACE(ol.operation_desc, '2024级', '2026级'), '2401', '2601')
    END,
    ol.operation_time = CASE
        WHEN ol.operation_time IS NOT NULL AND YEAR(ol.operation_time) < 2026
            THEN TIMESTAMPADD(YEAR, 2026 - YEAR(ol.operation_time), ol.operation_time)
        ELSE ol.operation_time
    END,
    ol.create_time = CASE
        WHEN ol.create_time IS NOT NULL AND YEAR(ol.create_time) < 2026
            THEN TIMESTAMPADD(YEAR, 2026 - YEAR(ol.create_time), ol.create_time)
        ELSE ol.create_time
    END
WHERE ol.target_type IN ('import_batch', 'student_material')
   OR ol.module IN ('IMPORT', 'MATERIAL_REVIEW');

UPDATE file_record fr
JOIN student s ON s.id = fr.student_id AND s.deleted = 0
JOIN tmp_demo_students ds ON s.admission_no = ds.new_admission_no
SET fr.original_name = CASE
        WHEN fr.original_name IS NULL THEN NULL
        ELSE REPLACE(REPLACE(fr.original_name, '2024', '2026'), '2401', '2601')
    END,
    fr.stored_name = CASE
        WHEN fr.stored_name IS NULL THEN NULL
        ELSE REPLACE(REPLACE(fr.stored_name, '2024', '2026'), '2401', '2601')
    END,
    fr.file_path = CASE
        WHEN fr.file_path IS NULL THEN NULL
        ELSE REPLACE(REPLACE(fr.file_path, '2024', '2026'), '2401', '2601')
    END,
    fr.upload_time = CASE
        WHEN fr.upload_time IS NOT NULL AND YEAR(fr.upload_time) < 2026
            THEN TIMESTAMPADD(YEAR, 2026 - YEAR(fr.upload_time), fr.upload_time)
        ELSE fr.upload_time
    END,
    fr.remark = CASE
        WHEN fr.remark IS NULL THEN NULL
        ELSE REPLACE(REPLACE(fr.remark, '2024', '2026'), '2401', '2601')
    END,
    fr.update_time = NOW();

UPDATE dorm_building
SET building_name = CASE id
        WHEN 1 THEN '东区一号宿舍'
        WHEN 2 THEN '西区第一组团'
        ELSE building_name
    END,
    campus = CASE id
        WHEN 1 THEN '东区'
        WHEN 2 THEN '西区'
        ELSE campus
    END,
    update_time = NOW()
WHERE id IN (1, 2);

UPDATE student_material sm
JOIN student s ON s.id = sm.student_id AND s.deleted = 0
JOIN tmp_demo_students ds ON s.admission_no = ds.new_admission_no
SET sm.submit_time = CASE
        WHEN sm.submit_time IS NOT NULL AND YEAR(sm.submit_time) < 2026
            THEN TIMESTAMPADD(YEAR, 2026 - YEAR(sm.submit_time), sm.submit_time)
        ELSE sm.submit_time
    END,
    sm.receive_time = CASE
        WHEN sm.receive_time IS NOT NULL AND YEAR(sm.receive_time) < 2026
            THEN TIMESTAMPADD(YEAR, 2026 - YEAR(sm.receive_time), sm.receive_time)
        ELSE sm.receive_time
    END,
    sm.review_time = CASE
        WHEN sm.review_time IS NOT NULL AND YEAR(sm.review_time) < 2026
            THEN TIMESTAMPADD(YEAR, 2026 - YEAR(sm.review_time), sm.review_time)
        ELSE sm.review_time
    END,
    sm.review_comment = CASE
        WHEN sm.review_comment IS NULL THEN NULL
        ELSE REPLACE(REPLACE(sm.review_comment, '2024', '2026'), '2401', '2601')
    END,
    sm.remark = CASE
        WHEN sm.remark IS NULL THEN NULL
        ELSE REPLACE(REPLACE(sm.remark, '2024', '2026'), '2401', '2601')
    END,
    sm.update_time = NOW();

UPDATE material_review mr
JOIN student_material sm ON sm.id = mr.student_material_id
JOIN student s ON s.id = sm.student_id AND s.deleted = 0
JOIN tmp_demo_students ds ON s.admission_no = ds.new_admission_no
SET mr.review_comment = CASE
        WHEN mr.review_comment IS NULL THEN NULL
        ELSE REPLACE(REPLACE(mr.review_comment, '2024', '2026'), '2401', '2601')
    END,
    mr.review_time = CASE
        WHEN mr.review_time IS NOT NULL AND YEAR(mr.review_time) < 2026
            THEN TIMESTAMPADD(YEAR, 2026 - YEAR(mr.review_time), mr.review_time)
        ELSE mr.review_time
    END,
    mr.update_time = NOW();

UPDATE checkin_status cs
JOIN student s ON s.id = cs.student_id AND s.deleted = 0
JOIN tmp_demo_students ds ON s.admission_no = ds.new_admission_no
SET cs.info_completed_time = CASE
        WHEN cs.info_completed_time IS NOT NULL AND YEAR(cs.info_completed_time) < 2026
            THEN TIMESTAMPADD(YEAR, 2026 - YEAR(cs.info_completed_time), cs.info_completed_time)
        ELSE cs.info_completed_time
    END,
    cs.material_completed_time = CASE
        WHEN cs.material_completed_time IS NOT NULL AND YEAR(cs.material_completed_time) < 2026
            THEN TIMESTAMPADD(YEAR, 2026 - YEAR(cs.material_completed_time), cs.material_completed_time)
        ELSE cs.material_completed_time
    END,
    cs.paid_time = CASE
        WHEN cs.paid_time IS NOT NULL AND YEAR(cs.paid_time) < 2026
            THEN TIMESTAMPADD(YEAR, 2026 - YEAR(cs.paid_time), cs.paid_time)
        ELSE cs.paid_time
    END,
    cs.registered_time = CASE
        WHEN cs.registered_time IS NOT NULL AND YEAR(cs.registered_time) < 2026
            THEN TIMESTAMPADD(YEAR, 2026 - YEAR(cs.registered_time), cs.registered_time)
        ELSE cs.registered_time
    END,
    cs.items_issued_time = CASE
        WHEN cs.items_issued_time IS NOT NULL AND YEAR(cs.items_issued_time) < 2026
            THEN TIMESTAMPADD(YEAR, 2026 - YEAR(cs.items_issued_time), cs.items_issued_time)
        ELSE cs.items_issued_time
    END,
    cs.final_checked_time = CASE
        WHEN cs.final_checked_time IS NOT NULL AND YEAR(cs.final_checked_time) < 2026
            THEN TIMESTAMPADD(YEAR, 2026 - YEAR(cs.final_checked_time), cs.final_checked_time)
        ELSE cs.final_checked_time
    END,
    cs.abnormal_reason = CASE
        WHEN cs.abnormal_reason IS NULL THEN NULL
        ELSE REPLACE(REPLACE(cs.abnormal_reason, '2024', '2026'), '2401', '2601')
    END,
    cs.remark = CASE
        WHEN cs.remark IS NULL THEN NULL
        ELSE REPLACE(REPLACE(cs.remark, '2024', '2026'), '2401', '2601')
    END,
    cs.update_time = NOW();

UPDATE item_issue_record iir
JOIN student s ON s.id = iir.student_id AND s.deleted = 0
JOIN tmp_demo_students ds ON s.admission_no = ds.new_admission_no
SET iir.item_identifier = CASE
        WHEN iir.item_identifier IS NULL THEN NULL
        ELSE REPLACE(REPLACE(iir.item_identifier, '2024', '2026'), '2401', '2601')
    END,
    iir.issue_time = CASE
        WHEN iir.issue_time IS NOT NULL AND YEAR(iir.issue_time) < 2026
            THEN TIMESTAMPADD(YEAR, 2026 - YEAR(iir.issue_time), iir.issue_time)
        ELSE iir.issue_time
    END,
    iir.receive_confirm_time = CASE
        WHEN iir.receive_confirm_time IS NOT NULL AND YEAR(iir.receive_confirm_time) < 2026
            THEN TIMESTAMPADD(YEAR, 2026 - YEAR(iir.receive_confirm_time), iir.receive_confirm_time)
        ELSE iir.receive_confirm_time
    END,
    iir.remark = CASE
        WHEN iir.remark IS NULL THEN NULL
        ELSE REPLACE(REPLACE(iir.remark, '2024', '2026'), '2401', '2601')
    END,
    iir.update_time = NOW();

INSERT INTO student_material (
    student_id, material_type_id, required_flag, submit_mode, material_status,
    submit_time, receive_time, receiver_id, latest_file_id, reviewer_id, review_time,
    review_comment, version, remark, create_time, update_time
)
SELECT
    s.id,
    mt.id,
    mt.default_required,
    mt.submit_mode,
    CASE
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260003', 'ADM20260006', 'ADM20260007', 'ADM20260008', 'ADM20260009', 'ADM20260010', 'ADM20260012', 'ADM20260013', 'ADM20260014', 'ADM20260015') THEN 'APPROVED'
        WHEN s.admission_no = 'ADM20260004' AND mt.material_code = 'PARTY_RELATION_PROOF' THEN 'REJECTED'
        WHEN s.admission_no = 'ADM20260004' AND mt.material_code = 'OTHER' THEN 'PENDING'
        WHEN s.admission_no = 'ADM20260004' THEN 'APPROVED'
        WHEN s.admission_no = 'ADM20260011' AND mt.material_code = 'OTHER' THEN 'REJECTED'
        WHEN s.admission_no = 'ADM20260011' THEN 'APPROVED'
        WHEN s.admission_no = 'ADM20260003' AND mt.material_code IN ('ADMISSION_NOTICE', 'ID_CARD') THEN 'SUBMITTED'
        WHEN s.admission_no = 'ADM20260009' AND mt.material_code IN ('ADMISSION_NOTICE', 'ID_PHOTO') THEN 'SUBMITTED'
        WHEN s.admission_no = 'ADM20260015' AND mt.material_code IN ('ID_CARD', 'ADMISSION_NOTICE') THEN 'SUBMITTED'
        ELSE 'PENDING'
    END,
    CASE
        WHEN s.admission_no = 'ADM20260001' THEN '2026-04-28 10:10:00'
        WHEN s.admission_no = 'ADM20260002' THEN '2026-05-02 10:10:00'
        WHEN s.admission_no = 'ADM20260003' AND mt.material_code IN ('ADMISSION_NOTICE', 'ID_CARD') THEN '2026-04-29 09:30:00'
        WHEN s.admission_no = 'ADM20260004' AND mt.material_code = 'PARTY_RELATION_PROOF' THEN '2026-04-29 11:30:00'
        WHEN s.admission_no = 'ADM20260009' AND mt.material_code IN ('ADMISSION_NOTICE', 'ID_PHOTO') THEN '2026-04-30 10:35:00'
        WHEN s.admission_no = 'ADM20260015' AND mt.material_code IN ('ID_CARD', 'ADMISSION_NOTICE') THEN '2026-04-30 15:05:00'
        ELSE NULL
    END,
    CASE
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260003', 'ADM20260004', 'ADM20260006', 'ADM20260007', 'ADM20260008', 'ADM20260009', 'ADM20260010', 'ADM20260011', 'ADM20260012', 'ADM20260013', 'ADM20260014', 'ADM20260015')
             AND mt.material_code <> 'ID_PHOTO' THEN '2026-05-02 09:35:00'
        ELSE NULL
    END,
    CASE
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260003', 'ADM20260004', 'ADM20260006', 'ADM20260007', 'ADM20260008', 'ADM20260009', 'ADM20260010', 'ADM20260011', 'ADM20260012', 'ADM20260013', 'ADM20260014', 'ADM20260015')
             AND mt.material_code <> 'ID_PHOTO' THEN 1
        ELSE NULL
    END,
    NULL,
    CASE
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260004', 'ADM20260006', 'ADM20260007', 'ADM20260008', 'ADM20260010', 'ADM20260011', 'ADM20260012', 'ADM20260013', 'ADM20260014') THEN 1
        ELSE NULL
    END,
    CASE
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260004', 'ADM20260006', 'ADM20260007', 'ADM20260008', 'ADM20260010', 'ADM20260011', 'ADM20260012', 'ADM20260013', 'ADM20260014') THEN '2026-05-02 10:20:00'
        ELSE NULL
    END,
    CASE
        WHEN s.admission_no = 'ADM20260004' AND mt.material_code = 'PARTY_RELATION_PROOF' THEN '党组织关系证明信息不完整，已驳回'
        WHEN s.admission_no = 'ADM20260011' AND mt.material_code = 'OTHER' THEN '补充证明材料缺少签字，已驳回'
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260003', 'ADM20260006', 'ADM20260007', 'ADM20260008', 'ADM20260009', 'ADM20260010', 'ADM20260012', 'ADM20260013', 'ADM20260014', 'ADM20260015') THEN CONCAT(mt.material_name, '核验通过')
        ELSE NULL
    END,
    CASE
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260003', 'ADM20260004', 'ADM20260006', 'ADM20260007', 'ADM20260008', 'ADM20260009', 'ADM20260010', 'ADM20260011', 'ADM20260012', 'ADM20260013', 'ADM20260014', 'ADM20260015') THEN 1
        ELSE 0
    END,
    CASE
        WHEN s.admission_no = 'ADM20260005' THEN '未开始报到'
        WHEN s.admission_no = 'ADM20260003' AND mt.material_code = 'STUDENT_ARCHIVE' THEN '学生档案未提交'
        WHEN s.admission_no = 'ADM20260009' AND mt.material_code = 'ID_PHOTO' THEN '证件照待审核'
        ELSE NULL
    END,
    NOW(),
    NOW()
FROM student s
JOIN tmp_demo_students ds ON ds.new_admission_no = s.admission_no
JOIN material_type mt ON mt.deleted = 0
WHERE NOT EXISTS (
    SELECT 1
    FROM student_material sm
    WHERE sm.student_id = s.id
      AND sm.material_type_id = mt.id
);

INSERT INTO item_issue_record (
    student_id, item_type_id, item_identifier, issue_status, issue_time,
    issuer_id, receive_confirm_time, version, remark, create_time, update_time
)
SELECT
    s.id,
    it.id,
    CASE
        WHEN it.item_code = 'STUDENT_NO' AND s.admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260010') THEN s.student_no
        WHEN it.item_code = 'CAMPUS_CARD' AND s.admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260010') THEN CONCAT('CARD-', s.student_no)
        WHEN it.item_code = 'DORM_KEY' AND s.admission_no = 'ADM20260001' THEN 'KEY-DQ1X-E1201-0001'
        WHEN it.item_code = 'DORM_KEY' AND s.admission_no = 'ADM20260010' THEN 'KEY-DQ1X-E1201-0010'
        ELSE NULL
    END,
    CASE
        WHEN s.admission_no = 'ADM20260001' THEN 'ISSUED'
        WHEN s.admission_no = 'ADM20260002' AND it.item_code <> 'DORM_KEY' THEN 'ISSUED'
        WHEN s.admission_no = 'ADM20260010' THEN 'ISSUED'
        ELSE 'PENDING'
    END,
    CASE
        WHEN s.admission_no = 'ADM20260001' THEN '2026-05-02 10:30:00'
        WHEN s.admission_no = 'ADM20260002' AND it.item_code <> 'DORM_KEY' THEN '2026-05-02 10:50:00'
        WHEN s.admission_no = 'ADM20260010' THEN '2026-05-03 16:00:00'
        ELSE NULL
    END,
    CASE
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260010') THEN 1
        ELSE NULL
    END,
    CASE
        WHEN s.admission_no = 'ADM20260001' THEN '2026-05-02 10:35:00'
        WHEN s.admission_no = 'ADM20260002' AND it.item_code <> 'DORM_KEY' THEN '2026-05-02 10:55:00'
        WHEN s.admission_no = 'ADM20260010' THEN '2026-05-03 16:05:00'
        ELSE NULL
    END,
    CASE
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260010') AND (s.admission_no <> 'ADM20260002' OR it.item_code <> 'DORM_KEY') THEN 1
        ELSE 0
    END,
    CASE
        WHEN s.admission_no = 'ADM20260002' AND it.item_code = 'DORM_KEY' THEN '宿舍钥匙待发放'
        WHEN s.admission_no IN ('ADM20260007', 'ADM20260012') THEN '已注册，待发放多项物品'
        WHEN s.admission_no IN ('ADM20260004', 'ADM20260011') THEN '异常学生暂缓发放'
        WHEN s.admission_no = 'ADM20260005' THEN '未开始报到'
        ELSE CONCAT(it.item_name, '待发放')
    END,
    NOW(),
    NOW()
FROM student s
JOIN tmp_demo_students ds ON ds.new_admission_no = s.admission_no
JOIN issued_item_type it ON it.deleted = 0
WHERE NOT EXISTS (
    SELECT 1
    FROM item_issue_record iir
    WHERE iir.student_id = s.id
      AND iir.item_type_id = it.id
);

INSERT INTO checkin_status (
    student_id, info_completed, info_completed_time, material_completed,
    material_completed_time, material_operator_id, payment_submitted, payment_submitted_time,
    payment_proof_file_id, payment_proof_note, paid, paid_time, paid_operator_id,
    registered, registered_time, registered_operator_id, items_issued,
    items_issued_time, items_operator_id, final_checked, final_checked_time,
    final_operator_id, current_step, abnormal_flag, abnormal_reason, remark,
    version, create_time, update_time
)
SELECT
    s.id,
    CASE WHEN s.admission_no = 'ADM20260005' THEN 0 ELSE 1 END,
    CASE
        WHEN s.admission_no = 'ADM20260005' THEN NULL
        ELSE sd.submit_time
    END,
    CASE
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260003', 'ADM20260006', 'ADM20260007', 'ADM20260008', 'ADM20260009', 'ADM20260010', 'ADM20260011', 'ADM20260012', 'ADM20260013', 'ADM20260014', 'ADM20260015') THEN 1
        ELSE 0
    END,
    CASE
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260003', 'ADM20260006', 'ADM20260007', 'ADM20260008', 'ADM20260009', 'ADM20260010', 'ADM20260011', 'ADM20260012', 'ADM20260013', 'ADM20260014', 'ADM20260015') THEN '2026-05-02 10:26:00'
        ELSE NULL
    END,
    CASE
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260006', 'ADM20260007', 'ADM20260008', 'ADM20260010', 'ADM20260011', 'ADM20260012', 'ADM20260013', 'ADM20260014') THEN 1
        ELSE NULL
    END,
    CASE
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260006', 'ADM20260007', 'ADM20260010', 'ADM20260012', 'ADM20260013') THEN 1
        ELSE 0
    END,
    CASE
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260006', 'ADM20260007', 'ADM20260010', 'ADM20260012', 'ADM20260013') THEN '2026-05-02 10:34:00'
        ELSE NULL
    END,
    NULL,
    CASE
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260006', 'ADM20260007', 'ADM20260010', 'ADM20260012', 'ADM20260013') THEN '历史演示数据未保留缴费凭证附件'
        ELSE NULL
    END,
    CASE
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260006', 'ADM20260007', 'ADM20260010', 'ADM20260012', 'ADM20260013') THEN 1
        ELSE 0
    END,
    CASE
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260006', 'ADM20260007', 'ADM20260010', 'ADM20260012', 'ADM20260013') THEN '2026-05-02 10:35:00'
        ELSE NULL
    END,
    CASE
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260006', 'ADM20260007', 'ADM20260010', 'ADM20260012', 'ADM20260013') THEN 1
        ELSE NULL
    END,
    CASE
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260007', 'ADM20260010', 'ADM20260012') THEN 1
        ELSE 0
    END,
    CASE
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260007', 'ADM20260010', 'ADM20260012') THEN '2026-05-02 10:40:00'
        ELSE NULL
    END,
    CASE
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260007', 'ADM20260010', 'ADM20260012') THEN 1
        ELSE NULL
    END,
    CASE
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260010') THEN 1
        ELSE 0
    END,
    CASE
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260010') THEN '2026-05-03 16:05:00'
        ELSE NULL
    END,
    CASE
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260010') THEN 1
        ELSE NULL
    END,
    CASE
        WHEN s.admission_no = 'ADM20260001' THEN 1
        ELSE 0
    END,
    CASE
        WHEN s.admission_no = 'ADM20260001' THEN '2026-05-02 10:40:00'
        ELSE NULL
    END,
    CASE
        WHEN s.admission_no = 'ADM20260001' THEN 1
        ELSE NULL
    END,
    CASE
        WHEN s.admission_no = 'ADM20260001' THEN 'FINISHED'
        WHEN s.admission_no IN ('ADM20260004', 'ADM20260011') THEN 'ABNORMAL'
        WHEN s.admission_no = 'ADM20260010' THEN 'ITEMS_ISSUED'
        WHEN s.admission_no IN ('ADM20260002', 'ADM20260007', 'ADM20260012') THEN 'REGISTERED'
        WHEN s.admission_no IN ('ADM20260006', 'ADM20260013') THEN 'PAID'
        WHEN s.admission_no IN ('ADM20260003', 'ADM20260008', 'ADM20260009', 'ADM20260014', 'ADM20260015') THEN 'MATERIAL_COMPLETED'
        ELSE 'NOT_STARTED'
    END,
    CASE WHEN s.admission_no IN ('ADM20260004', 'ADM20260011') THEN 1 ELSE 0 END,
    CASE
        WHEN s.admission_no = 'ADM20260004' THEN '党组织关系证明驳回'
        WHEN s.admission_no = 'ADM20260011' THEN '补充证明材料驳回'
        ELSE NULL
    END,
    s.remark,
    CASE
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260004') THEN 1
        ELSE 0
    END,
    NOW(),
    NOW()
FROM student s
JOIN tmp_demo_students ds ON ds.new_admission_no = s.admission_no
LEFT JOIN student_detail sd ON sd.student_id = s.id
WHERE NOT EXISTS (
    SELECT 1 FROM checkin_status cs WHERE cs.student_id = s.id
);

SET @activation_student_id = (
    SELECT id
    FROM student
    WHERE admission_no = 'ADM20269999'
      AND deleted = 0
    LIMIT 1
);

SET @activation_user_id = (
    SELECT user_id
    FROM student
    WHERE id = @activation_student_id
    LIMIT 1
);

DELETE FROM material_review
WHERE student_id = @activation_student_id;

DELETE FROM file_record
WHERE student_id = @activation_student_id;

DELETE FROM item_issue_record
WHERE student_id = @activation_student_id;

DELETE FROM student_material
WHERE student_id = @activation_student_id;

DELETE FROM checkin_status
WHERE student_id = @activation_student_id;

DELETE FROM student_detail
WHERE student_id = @activation_student_id;

DELETE FROM student
WHERE id = @activation_student_id;

DELETE FROM sys_user
WHERE id = @activation_user_id;

DELETE FROM sys_user
WHERE role = 'STUDENT'
  AND username IN ('ADM20269999', 'student_demo');

INSERT INTO sys_user (
    username, password_hash, real_name, role, phone, email, avatar, status,
    last_login_time, remark, create_time, update_time, deleted
) VALUES (
    'ADM20269999', '$2y$10$OtT.xoK0TVvWP6fDeDj/0eyjEK42G/EE3vmkX1qXbtMWOAqXjR4ai', '林晓雨', 'STUDENT', NULL, NULL, NULL, 1,
    NULL, '2026基线专用待激活演示学生账号，初始 username 等于录取编号', NOW(), NOW(), 0
);

SET @activation_demo_user_id = LAST_INSERT_ID();

INSERT INTO student (
    user_id, admission_no, student_no, name, gender, id_card, birth_date,
    enrollment_year, college_id, major_id, class_id, dorm_room_id, admission_type,
    student_status, source_batch_id, status, remark, version, create_time, update_time, deleted
) VALUES (
    @activation_demo_user_id, 'ADM20269999', '202611049999', '林晓雨', '女', '110101200611123456', '2006-11-12',
    2026,
    (SELECT id FROM college WHERE college_code = 'CS' AND deleted = 0 LIMIT 1),
    (SELECT id FROM major WHERE major_code = 'CS01' AND deleted = 0 LIMIT 1),
    (SELECT id FROM class_info WHERE class_code = 'CS2601' AND deleted = 0 LIMIT 1),
    3,
    '普通本科', 'ADMITTED', NULL, 1, '2026基线专用待激活演示学生：用于从 /activate 开始演示', 0, NOW(), NOW(), 0
);

SET @activation_demo_student_id = LAST_INSERT_ID();

INSERT INTO student_detail (
    student_id, phone, email, nation, political_status, native_place,
    household_address, current_address, family_address, emergency_contact_name,
    emergency_contact_relation, emergency_contact_phone, arrival_time, arrival_station,
    transport_type, need_pickup, health_note, fill_status, submit_time, remark,
    version, create_time, update_time
) VALUES (
    @activation_demo_student_id, NULL, NULL, NULL, NULL, NULL,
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
    @activation_demo_student_id, 0, NULL, 0,
    NULL, NULL, 0, NULL, NULL, NULL, 0, NULL, NULL,
    0, NULL, NULL, 0,
    NULL, NULL, 0, NULL,
    NULL, 'NOT_STARTED', 0, NULL, '2026基线专用待激活演示学生，尚未开始报到流程',
    0, NOW(), NOW()
);

INSERT INTO student_material (
    student_id, material_type_id, required_flag, submit_mode, material_status,
    submit_time, receive_time, receiver_id, latest_file_id, reviewer_id, review_time,
    review_comment, version, remark, create_time, update_time
)
SELECT
    @activation_demo_student_id,
    mt.id,
    mt.default_required,
    mt.submit_mode,
    'PENDING',
    NULL, NULL, NULL, NULL, NULL, NULL,
    NULL, 0, '2026基线待激活演示材料，默认未提交', NOW(), NOW()
FROM material_type mt
WHERE mt.deleted = 0
  AND mt.status = 1
ORDER BY mt.sort_order ASC, mt.id ASC;

INSERT INTO item_issue_record (
    student_id, item_type_id, item_identifier, issue_status, issue_time,
    issuer_id, receive_confirm_time, version, remark, create_time, update_time
)
SELECT
    @activation_demo_student_id,
    it.id,
    NULL,
    'PENDING',
    NULL,
    NULL,
    NULL,
    0,
    '2026基线待激活演示事项，默认未发放',
    NOW(),
    NOW()
FROM issued_item_type it
WHERE it.deleted = 0
  AND it.status = 1
ORDER BY it.sort_order ASC, it.id ASC;

COMMIT;
