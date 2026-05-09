-- =========================================================================
-- 新生报到管理系统 - 数据库初始化脚本
-- 说明：
--   本脚本用于初始化 freshman_checkin 数据库，包含：
--   1. 建库（utf8mb4 字符集）
--   2. 删表（按依赖关系逆序，避免外键/约束冲突）
--   3. 建表（20 张表，按依赖关系顺序创建）
--   4. 插入演示数据（覆盖各业务场景：正常报到、部分完成、异常、未开始）
--   5. 并发控制示例（乐观锁条件更新）
--
-- 使用方法：
--   mysql -u root -p < docker/init.sql
--   或在 docker-compose 启动时自动执行。
--
-- 表依赖关系：
--   基础数据：sys_user < college < major < class_info < counselor <
--             class_counselor < dorm_building < dorm_room
--   核心实体和流程：import_batch < import_error_record < student <
--                  student_detail < material_type < student_material <
--                  file_record < material_review < issued_item_type <
--                  item_issue_record < checkin_status < operation_log
-- =========================================================================


CREATE DATABASE IF NOT EXISTS freshman_checkin
DEFAULT CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;

USE freshman_checkin;

SET NAMES utf8mb4;

-- ==================================================================
-- 阶段一：删表（按依赖关系逆序）
-- 先删子表（有外键依赖的），再删父表
-- ==================================================================


DROP TABLE IF EXISTS operation_log;
DROP TABLE IF EXISTS checkin_status;
DROP TABLE IF EXISTS item_issue_record;
DROP TABLE IF EXISTS issued_item_type;
DROP TABLE IF EXISTS material_review;
DROP TABLE IF EXISTS file_record;
DROP TABLE IF EXISTS student_material;
DROP TABLE IF EXISTS material_type;
DROP TABLE IF EXISTS student_detail;
DROP TABLE IF EXISTS student;
DROP TABLE IF EXISTS import_error_record;
DROP TABLE IF EXISTS import_batch;
DROP TABLE IF EXISTS dorm_room;
DROP TABLE IF EXISTS dorm_building;
DROP TABLE IF EXISTS class_counselor;
DROP TABLE IF EXISTS counselor;
DROP TABLE IF EXISTS class_info;
DROP TABLE IF EXISTS major;
DROP TABLE IF EXISTS college;
DROP TABLE IF EXISTS sys_user;

-- ==================================================================
-- 阶段二：建表（按依赖关系顺序）
-- 基础数据表（sys_user → college → major → class_info → counselor → class_counselor → dorm_building → dorm_room → import_batch → import_error_record）
-- 核心业务表（student → student_detail → material_type → student_material → file_record → material_review → issued_item_type → item_issue_record → checkin_status → operation_log）
-- ==================================================================



-- 系统用户表。
-- 三种角色共用同一张登录表：ADMIN（管理员）、COUNSELOR（辅导员）、STUDENT（学生）。
-- username 唯一索引，password_hash 存 bcrypt 加密值。
-- 学生由导入建档时自动创建 sys_user 记录，不开放注册。
-- status=0 表示账号被禁用。

CREATE TABLE sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    real_name VARCHAR(50) NOT NULL,
    role VARCHAR(20) NOT NULL,
    phone VARCHAR(20) DEFAULT NULL,
    email VARCHAR(100) DEFAULT NULL,
    avatar VARCHAR(255) DEFAULT NULL,
    status TINYINT NOT NULL DEFAULT 1,
    last_login_time DATETIME DEFAULT NULL,
    remark VARCHAR(255) DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_sys_user_username (username),
    KEY idx_sys_user_role (role),
    KEY idx_sys_user_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- 学院表。
-- 学院是学校的一级教学单位，一个学院下有多个专业。
-- student_no_prefix 是学号前缀（如 1104 表示计算机学院），用于自动生成学号。

CREATE TABLE college (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    college_code VARCHAR(50) NOT NULL,
    college_name VARCHAR(100) NOT NULL,
    student_no_prefix VARCHAR(4) NOT NULL,
    description VARCHAR(255) DEFAULT NULL,
    status TINYINT NOT NULL DEFAULT 1,
    remark VARCHAR(255) DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_college_code (college_code),
    UNIQUE KEY uk_college_name (college_name),
    UNIQUE KEY uk_college_student_no_prefix (student_no_prefix),
    KEY idx_college_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- 专业表。
-- 专业隶属于某个学院（college_id 外键关联 college.id）。
-- degree_type 表示培养层次（本科、硕士），school_years 表示学制年数。

CREATE TABLE major (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    college_id BIGINT NOT NULL,
    major_code VARCHAR(50) NOT NULL,
    major_name VARCHAR(100) NOT NULL,
    degree_type VARCHAR(50) DEFAULT NULL,
    school_years TINYINT DEFAULT 4,
    description VARCHAR(255) DEFAULT NULL,
    status TINYINT NOT NULL DEFAULT 1,
    remark VARCHAR(255) DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_major_code (major_code),
    KEY idx_major_college_id (college_id),
    KEY idx_major_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- 班级表。
-- 班级隶属于某个学院和专业（college_id + major_id）。
-- enrollment_year 是入学年份，用于按年级筛选。

CREATE TABLE class_info (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    class_code VARCHAR(50) NOT NULL,
    class_name VARCHAR(100) NOT NULL,
    college_id BIGINT NOT NULL,
    major_id BIGINT NOT NULL,
    enrollment_year INT NOT NULL,
    status TINYINT NOT NULL DEFAULT 1,
    remark VARCHAR(255) DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_class_code (class_code),
    KEY idx_class_college_id (college_id),
    KEY idx_class_major_id (major_id),
    KEY idx_class_enrollment_year (enrollment_year),
    KEY idx_class_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- 辅导员表。
-- 辅导员对应一个 sys_user（user_id 唯一），通过 class_counselor 表关联多个班级。
-- 一个辅导员可以管理多个班级，一个班级也可以有多个辅导员（relation_type 区分主次）。

CREATE TABLE counselor (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    counselor_no VARCHAR(50) NOT NULL,
    name VARCHAR(50) NOT NULL,
    gender VARCHAR(10) DEFAULT NULL,
    phone VARCHAR(20) DEFAULT NULL,
    email VARCHAR(100) DEFAULT NULL,
    college_id BIGINT DEFAULT NULL,
    office_location VARCHAR(100) DEFAULT NULL,
    status TINYINT NOT NULL DEFAULT 1,
    remark VARCHAR(255) DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_counselor_user_id (user_id),
    UNIQUE KEY uk_counselor_no (counselor_no),
    KEY idx_counselor_college_id (college_id),
    KEY idx_counselor_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- 辅导员与班级的多对多关联表。
-- relation_type：PRIMARY（主辅导员）、SECONDARY（副辅导员）。
-- (class_id, counselor_id, deleted) 联合唯一。

CREATE TABLE class_counselor (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    class_id BIGINT NOT NULL,
    counselor_id BIGINT NOT NULL,
    relation_type VARCHAR(20) NOT NULL DEFAULT 'PRIMARY',
    start_date DATE DEFAULT NULL,
    end_date DATE DEFAULT NULL,
    status TINYINT NOT NULL DEFAULT 1,
    remark VARCHAR(255) DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_class_counselor (class_id, counselor_id, deleted),
    KEY idx_class_counselor_class_id (class_id),
    KEY idx_class_counselor_counselor_id (counselor_id),
    KEY idx_class_counselor_relation_type (relation_type),
    KEY idx_class_counselor_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- 宿舍楼表。
-- gender_type：MALE（男宿）、FEMALE（女宿）、MIXED（混宿，按房间分）。
-- 同一栋楼可能包含不同类型的房间。

CREATE TABLE dorm_building (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    building_code VARCHAR(50) NOT NULL,
    building_name VARCHAR(100) NOT NULL,
    campus VARCHAR(100) DEFAULT NULL,
    gender_type VARCHAR(20) DEFAULT 'MIXED',
    floor_count INT DEFAULT NULL,
    manager_name VARCHAR(50) DEFAULT NULL,
    manager_phone VARCHAR(20) DEFAULT NULL,
    status TINYINT NOT NULL DEFAULT 1,
    remark VARCHAR(255) DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_dorm_building_code (building_code),
    KEY idx_dorm_building_gender_type (gender_type),
    KEY idx_dorm_building_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- 宿舍房间表。
-- (building_id, room_no) 联合唯一。
-- capacity 是房间容量，gender_limit 限制入住性别。
-- status 可标记房间是否可用。

CREATE TABLE dorm_room (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    building_id BIGINT NOT NULL,
    room_no VARCHAR(50) NOT NULL,
    room_type VARCHAR(50) DEFAULT NULL,
    capacity INT NOT NULL DEFAULT 4,
    gender_limit VARCHAR(20) DEFAULT 'MIXED',
    status TINYINT NOT NULL DEFAULT 1,
    remark VARCHAR(255) DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_dorm_room_building_room (building_id, room_no),
    KEY idx_dorm_room_building_id (building_id),
    KEY idx_dorm_room_gender_limit (gender_limit),
    KEY idx_dorm_room_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- 导入批次表。
-- 记录每次 CSV 导入的元信息：文件名、导入类型、成功/失败计数。
-- 用于追踪导入历史和查看失败结果文件。

CREATE TABLE import_batch (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    batch_no VARCHAR(50) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    import_type VARCHAR(50) NOT NULL DEFAULT 'STUDENT',
    total_count INT NOT NULL DEFAULT 0,
    success_count INT NOT NULL DEFAULT 0,
    fail_count INT NOT NULL DEFAULT 0,
    operator_id BIGINT NOT NULL,
    import_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    result_file_path VARCHAR(500) DEFAULT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SUCCESS',
    remark VARCHAR(255) DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_import_batch_no (batch_no),
    KEY idx_import_operator_id (operator_id),
    KEY idx_import_time (import_time),
    KEY idx_import_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- 导入错误记录表。
-- 记录 CSV 导入过程中校验失败的行，包含原始数据行和错误信息。
-- 通过 batch_id 关联到导入批次。

CREATE TABLE import_error_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    batch_id BIGINT NOT NULL,
    row_no INT NOT NULL,
    raw_data TEXT DEFAULT NULL,
    error_field VARCHAR(100) DEFAULT NULL,
    error_message VARCHAR(500) NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_import_error_batch_id (batch_id),
    KEY idx_import_error_row_no (row_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- =====================================================================
-- 学生表（核心实体）。
-- 学生的"主表"，关联了用户账号、学籍信息、所属学院/专业/班级/宿舍。
-- 业务主键是 admission_no（录取编号），由教务处导入时确定。
-- student_no 在建档时自动生成（学院前缀 + 序号）。
-- id_card 唯一索引，student_status 存英文枚举（ADMITTED/CHECKED_IN/GRADUATED 等）。
-- version 字段用于乐观锁并发控制。deleted 字段用于逻辑删除。
-- 所有管理端的"新生管理"查询最终都关联到此表。
-- =====================================================================

CREATE TABLE student (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    admission_no VARCHAR(50) NOT NULL,
    student_no VARCHAR(50) DEFAULT NULL,
    name VARCHAR(50) NOT NULL,
    gender VARCHAR(10) DEFAULT NULL,
    id_card VARCHAR(30) NOT NULL,
    birth_date DATE DEFAULT NULL,
    enrollment_year INT NOT NULL,
    college_id BIGINT NOT NULL,
    major_id BIGINT NOT NULL,
    class_id BIGINT NOT NULL,
    dorm_room_id BIGINT DEFAULT NULL,
    admission_type VARCHAR(50) DEFAULT NULL,
    student_status VARCHAR(30) NOT NULL DEFAULT 'ADMITTED',
    source_batch_id BIGINT DEFAULT NULL,
    status TINYINT NOT NULL DEFAULT 1,
    remark VARCHAR(255) DEFAULT NULL,
    version INT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_student_user_id (user_id),
    UNIQUE KEY uk_student_admission_no (admission_no),
    UNIQUE KEY uk_student_student_no (student_no),
    UNIQUE KEY uk_student_id_card (id_card),
    KEY idx_student_name (name),
    KEY idx_student_college_id (college_id),
    KEY idx_student_major_id (major_id),
    KEY idx_student_class_id (class_id),
    KEY idx_student_dorm_room_id (dorm_room_id),
    KEY idx_student_enrollment_year (enrollment_year),
    KEY idx_student_status (student_status),
    KEY idx_student_source_batch_id (source_batch_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- 学生补充信息表。
-- 与 student 一对一（student_id 唯一），存储学生填报的个人信息。
-- fill_status：0=未填报，1=已填报。
-- submit_time 记录首次填报时间。
-- 关键约束：phone、family_address、emergency_contact_* 至少填写才允许推进流程。

CREATE TABLE student_detail (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    phone VARCHAR(20) DEFAULT NULL,
    email VARCHAR(100) DEFAULT NULL,
    nation VARCHAR(50) DEFAULT NULL,
    political_status VARCHAR(50) DEFAULT NULL,
    native_place VARCHAR(100) DEFAULT NULL,
    household_address VARCHAR(255) DEFAULT NULL,
    current_address VARCHAR(255) DEFAULT NULL,
    family_address VARCHAR(255) DEFAULT NULL,
    emergency_contact_name VARCHAR(50) DEFAULT NULL,
    emergency_contact_relation VARCHAR(50) DEFAULT NULL,
    emergency_contact_phone VARCHAR(20) DEFAULT NULL,
    arrival_time DATETIME DEFAULT NULL,
    arrival_station VARCHAR(100) DEFAULT NULL,
    transport_type VARCHAR(50) DEFAULT NULL,
    need_pickup TINYINT DEFAULT 0,
    health_note VARCHAR(255) DEFAULT NULL,
    fill_status TINYINT NOT NULL DEFAULT 0,
    submit_time DATETIME DEFAULT NULL,
    remark VARCHAR(255) DEFAULT NULL,
    version INT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_student_detail_student_id (student_id),
    KEY idx_student_detail_phone (phone),
    KEY idx_student_detail_fill_status (fill_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- 材料类型定义表。
-- 系统预定义学生需要提交的材料种类，如录取通知书、身份证、学生档案等。
-- submit_mode：ONLINE（线上上传）、ONSITE（线下提交）、BOTH（线上或线下均可）。
-- need_file：是否需要上传文件（线下提交的材料可能不需要文件）。
-- sort_order 控制前端展示顺序。

CREATE TABLE material_type (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    material_code VARCHAR(50) NOT NULL,
    material_name VARCHAR(100) NOT NULL,
    submit_mode VARCHAR(20) NOT NULL DEFAULT 'ONSITE',
    default_required TINYINT NOT NULL DEFAULT 1,
    need_file TINYINT NOT NULL DEFAULT 0,
    description VARCHAR(255) DEFAULT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    status TINYINT NOT NULL DEFAULT 1,
    remark VARCHAR(255) DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_material_type_code (material_code),
    KEY idx_material_type_status (status),
    KEY idx_material_type_submit_mode (submit_mode)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- 学生材料记录表。
-- 存储每个学生需要提交的每种材料的状态和审核信息。
-- (student_id, material_type_id) 联合唯一，确保每种材料每种学生只有一条记录。
-- material_status：PENDING（待提交）、SUBMITTED（已提交/待审核）、APPROVED（已通过）、REJECTED（已驳回）。
-- version 字段用于乐观锁，防止重复审核。
-- 材料状态回退会影响 checkin_status 的流程步骤推进。

CREATE TABLE student_material (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    material_type_id BIGINT NOT NULL,
    required_flag TINYINT NOT NULL DEFAULT 1,
    submit_mode VARCHAR(20) NOT NULL DEFAULT 'ONSITE',
    material_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    submit_time DATETIME DEFAULT NULL,
    receive_time DATETIME DEFAULT NULL,
    receiver_id BIGINT DEFAULT NULL,
    latest_file_id BIGINT DEFAULT NULL,
    reviewer_id BIGINT DEFAULT NULL,
    review_time DATETIME DEFAULT NULL,
    review_comment VARCHAR(255) DEFAULT NULL,
    version INT NOT NULL DEFAULT 0,
    remark VARCHAR(255) DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_student_material_student_type (student_id, material_type_id),
    KEY idx_student_material_student_id (student_id),
    KEY idx_student_material_type_id (material_type_id),
    KEY idx_student_material_required (required_flag),
    KEY idx_student_material_status (material_status),
    KEY idx_student_material_reviewer_id (reviewer_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- 文件记录表。
-- 存储学生上传的每个文件的元信息（原始名、存储名、路径、大小、MIME 类型）。
-- 文件存储在磁盘上，数据库只保存路径和元数据。
-- review_status：PENDING（待审核）、APPROVED（已通过）、REJECTED（已驳回）。

CREATE TABLE file_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    student_material_id BIGINT DEFAULT NULL,
    uploader_id BIGINT NOT NULL,
    file_type VARCHAR(50) NOT NULL,
    original_name VARCHAR(255) NOT NULL,
    stored_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(500) NOT NULL,
    file_size BIGINT NOT NULL,
    mime_type VARCHAR(100) DEFAULT NULL,
    upload_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    review_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    status TINYINT NOT NULL DEFAULT 1,
    remark VARCHAR(255) DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    KEY idx_file_student_id (student_id),
    KEY idx_file_student_material_id (student_material_id),
    KEY idx_file_uploader_id (uploader_id),
    KEY idx_file_type (file_type),
    KEY idx_file_review_status (review_status),
    KEY idx_file_upload_time (upload_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- 材料审核记录表。
-- 每次审核操作生成一条记录，包含审核人、审核结果、审核意见和时间。
-- 无主键自增 ID（用 id），但不设逻辑删除，审核记录永久保留。
-- 通过 student_material_id 关联到被审核的材料。

CREATE TABLE material_review (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    student_material_id BIGINT NOT NULL,
    file_id BIGINT DEFAULT NULL,
    student_id BIGINT NOT NULL,
    reviewer_id BIGINT NOT NULL,
    review_status VARCHAR(20) NOT NULL,
    review_comment VARCHAR(255) DEFAULT NULL,
    review_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_material_review_student_material_id (student_material_id),
    KEY idx_material_review_file_id (file_id),
    KEY idx_material_review_student_id (student_id),
    KEY idx_material_review_reviewer_id (reviewer_id),
    KEY idx_material_review_status (review_status),
    KEY idx_material_review_time (review_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- 发放事项类型定义表。
-- 系统预定义需要发放给学生的物品，如正式学号、校园卡、宿舍钥匙等。
-- need_identifier：是否需要录入编号（学号/校园卡号需要，学生手册不需要）。
-- sort_order 控制发放顺序。

CREATE TABLE issued_item_type (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    item_code VARCHAR(50) NOT NULL,
    item_name VARCHAR(100) NOT NULL,
    default_required TINYINT NOT NULL DEFAULT 1,
    need_identifier TINYINT NOT NULL DEFAULT 0,
    description VARCHAR(255) DEFAULT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    status TINYINT NOT NULL DEFAULT 1,
    remark VARCHAR(255) DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_issued_item_type_code (item_code),
    KEY idx_issued_item_type_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- 发放事项记录表。
-- 存储每个学生的每种发放事项的状态和标识信息。
-- (student_id, item_type_id) 联合唯一。
-- issue_status：PENDING（待发放）、ISSUED（已发放）。
-- item_identifier 存储具体编号（如学号、校园卡号、钥匙编号）。
-- version 字段用于乐观锁，防止重复发放。

CREATE TABLE item_issue_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    item_type_id BIGINT NOT NULL,
    item_identifier VARCHAR(100) DEFAULT NULL,
    issue_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    issue_time DATETIME DEFAULT NULL,
    issuer_id BIGINT DEFAULT NULL,
    receive_confirm_time DATETIME DEFAULT NULL,
    version INT NOT NULL DEFAULT 0,
    remark VARCHAR(255) DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_item_issue_student_item (student_id, item_type_id),
    KEY idx_item_issue_student_id (student_id),
    KEY idx_item_issue_item_type_id (item_type_id),
    KEY idx_item_issue_status (issue_status),
    KEY idx_item_issue_issuer_id (issuer_id),
    KEY idx_item_issue_time (issue_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- =====================================================================
-- 报到状态表（核心流程表）。
-- 与 student 一对一，跟踪每个学生的完整报到流程。
-- 流程共 6 步：NOT_STARTED -> INFO_COMPLETED -> MATERIAL_COMPLETED ->
-- PAID -> REGISTERED -> ITEMS_ISSUED -> FINISHED。
-- 每个步骤有独立的完成标记和时间戳。
-- abnormal_flag=1 表示该学生被标记为异常，需要管理员介入处理。
-- current_step 表示当前所处的流程步骤。
-- version 字段用于乐观锁，所有状态推进操作必须通过条件 UPDATE 保证原子性。
-- =====================================================================

CREATE TABLE checkin_status (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    info_completed TINYINT NOT NULL DEFAULT 0,
    info_completed_time DATETIME DEFAULT NULL,
    material_completed TINYINT NOT NULL DEFAULT 0,
    material_completed_time DATETIME DEFAULT NULL,
    material_operator_id BIGINT DEFAULT NULL,
    payment_submitted TINYINT NOT NULL DEFAULT 0,
    payment_submitted_time DATETIME DEFAULT NULL,
    payment_proof_file_id BIGINT DEFAULT NULL,
    payment_proof_note VARCHAR(255) DEFAULT NULL,
    paid TINYINT NOT NULL DEFAULT 0,
    paid_time DATETIME DEFAULT NULL,
    paid_operator_id BIGINT DEFAULT NULL,
    registered TINYINT NOT NULL DEFAULT 0,
    registered_time DATETIME DEFAULT NULL,
    registered_operator_id BIGINT DEFAULT NULL,
    items_issued TINYINT NOT NULL DEFAULT 0,
    items_issued_time DATETIME DEFAULT NULL,
    items_operator_id BIGINT DEFAULT NULL,
    final_checked TINYINT NOT NULL DEFAULT 0,
    final_checked_time DATETIME DEFAULT NULL,
    final_operator_id BIGINT DEFAULT NULL,
    current_step VARCHAR(50) NOT NULL DEFAULT 'NOT_STARTED',
    abnormal_flag TINYINT NOT NULL DEFAULT 0,
    abnormal_reason VARCHAR(255) DEFAULT NULL,
    remark VARCHAR(255) DEFAULT NULL,
    version INT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_checkin_status_student_id (student_id),
    KEY idx_checkin_info_completed (info_completed),
    KEY idx_checkin_material_completed (material_completed),
    KEY idx_checkin_paid (paid),
    KEY idx_checkin_registered (registered),
    KEY idx_checkin_items_issued (items_issued),
    KEY idx_checkin_final_checked (final_checked),
    KEY idx_checkin_abnormal_flag (abnormal_flag),
    KEY idx_checkin_current_step (current_step)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- 操作日志表。
-- 记录所有关键操作的审计日志，包括谁在什么时间做了什么操作。
-- 记录操作人、操作类型、目标对象、IP 地址、操作结果。
-- 用于安全审计和问题排查。
-- 不设逻辑删除，日志永久保留。

CREATE TABLE operation_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    operator_id BIGINT DEFAULT NULL,
    operator_name VARCHAR(50) DEFAULT NULL,
    operator_role VARCHAR(20) DEFAULT NULL,
    module VARCHAR(50) NOT NULL,
    operation_type VARCHAR(50) NOT NULL,
    operation_desc VARCHAR(255) DEFAULT NULL,
    target_id BIGINT DEFAULT NULL,
    target_type VARCHAR(50) DEFAULT NULL,
    request_method VARCHAR(20) DEFAULT NULL,
    request_uri VARCHAR(255) DEFAULT NULL,
    ip_address VARCHAR(50) DEFAULT NULL,
    operation_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    result VARCHAR(20) NOT NULL DEFAULT 'SUCCESS',
    error_message TEXT DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_log_operator_id (operator_id),
    KEY idx_log_operation_time (operation_time),
    KEY idx_log_module (module),
    KEY idx_log_result (result)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- ==================================================================
-- 阶段三：插入演示数据
-- 数据覆盖未开始、待材料、待缴费、待注册、待发放、异常、已完成等课堂展示场景
-- ==================================================================

-- 插入演示用户（17 条）
-- admin / teacher001 / student001~student015
-- 密码均为 bcrypt 加密的 "123456"（$2y$10$OtT...）。

INSERT INTO sys_user (
    id, username, password_hash, real_name, role, phone, email, avatar, status,
    last_login_time, remark, create_time, update_time, deleted
) VALUES
    (1, 'admin', '$2y$10$OtT.xoK0TVvWP6fDeDj/0eyjEK42G/EE3vmkX1qXbtMWOAqXjR4ai', '系统管理员', 'ADMIN', '13800000001', 'admin@freshman.edu.cn', NULL, 1, NULL, '默认管理员账号', NOW(), NOW(), 0),
    (2, 'teacher001', '$2y$10$OtT.xoK0TVvWP6fDeDj/0eyjEK42G/EE3vmkX1qXbtMWOAqXjR4ai', '王老师', 'COUNSELOR', '13800000002', 'teacher001@freshman.edu.cn', NULL, 1, NULL, '默认辅导员账号', NOW(), NOW(), 0),
    (3, 'student001', '$2y$10$OtT.xoK0TVvWP6fDeDj/0eyjEK42G/EE3vmkX1qXbtMWOAqXjR4ai', '张晨', 'STUDENT', '13800000003', 'student001@freshman.edu.cn', NULL, 1, NULL, '学生A：已完成闭环', NOW(), NOW(), 0),
    (4, 'student002', '$2y$10$OtT.xoK0TVvWP6fDeDj/0eyjEK42G/EE3vmkX1qXbtMWOAqXjR4ai', '李明', 'STUDENT', '13800000004', 'student002@freshman.edu.cn', NULL, 1, NULL, '学生B：待发宿舍钥匙', NOW(), NOW(), 0),
    (5, 'student003', '$2y$10$OtT.xoK0TVvWP6fDeDj/0eyjEK42G/EE3vmkX1qXbtMWOAqXjR4ai', '赵雪', 'STUDENT', '13800000005', 'student003@freshman.edu.cn', NULL, 1, NULL, '学生C：材料处理中', NOW(), NOW(), 0),
    (6, 'student004', '$2y$10$OtT.xoK0TVvWP6fDeDj/0eyjEK42G/EE3vmkX1qXbtMWOAqXjR4ai', '陈宇', 'STUDENT', '13800000006', 'student004@freshman.edu.cn', NULL, 1, NULL, '学生D：异常驳回', NOW(), NOW(), 0),
    (7, 'student005', '$2y$10$OtT.xoK0TVvWP6fDeDj/0eyjEK42G/EE3vmkX1qXbtMWOAqXjR4ai', '周婷', 'STUDENT', '13800000007', 'student005@freshman.edu.cn', NULL, 1, NULL, '学生E：未开始', NOW(), NOW(), 0),
    (8, 'student006', '$2y$10$OtT.xoK0TVvWP6fDeDj/0eyjEK42G/EE3vmkX1qXbtMWOAqXjR4ai', '林悦', 'STUDENT', '13800000008', 'student006@freshman.edu.cn', NULL, 1, NULL, '学生F：待注册', NOW(), NOW(), 0),
    (9, 'student007', '$2y$10$OtT.xoK0TVvWP6fDeDj/0eyjEK42G/EE3vmkX1qXbtMWOAqXjR4ai', '吴彬', 'STUDENT', '13800000009', 'student007@freshman.edu.cn', NULL, 1, NULL, '学生G：待发放多项物品', NOW(), NOW(), 0),
    (10, 'student008', '$2y$10$OtT.xoK0TVvWP6fDeDj/0eyjEK42G/EE3vmkX1qXbtMWOAqXjR4ai', '顾然', 'STUDENT', '13800000010', 'student008@freshman.edu.cn', NULL, 1, NULL, '学生H：待缴费', NOW(), NOW(), 0),
    (11, 'student009', '$2y$10$OtT.xoK0TVvWP6fDeDj/0eyjEK42G/EE3vmkX1qXbtMWOAqXjR4ai', '许安然', 'STUDENT', '13800000011', 'student009@freshman.edu.cn', NULL, 1, NULL, '学生I：待材料', NOW(), NOW(), 0),
    (12, 'student010', '$2y$10$OtT.xoK0TVvWP6fDeDj/0eyjEK42G/EE3vmkX1qXbtMWOAqXjR4ai', '程远航', 'STUDENT', '13800000012', 'student010@freshman.edu.cn', NULL, 1, NULL, '学生J：待最终报到', NOW(), NOW(), 0),
    (13, 'student011', '$2y$10$OtT.xoK0TVvWP6fDeDj/0eyjEK42G/EE3vmkX1qXbtMWOAqXjR4ai', '沈嘉木', 'STUDENT', '13800000013', 'student011@freshman.edu.cn', NULL, 1, NULL, '学生K：异常待处理', NOW(), NOW(), 0),
    (14, 'student012', '$2y$10$OtT.xoK0TVvWP6fDeDj/0eyjEK42G/EE3vmkX1qXbtMWOAqXjR4ai', '唐思涵', 'STUDENT', '13800000014', 'student012@freshman.edu.cn', NULL, 1, NULL, '学生L：待发放多项物品', NOW(), NOW(), 0),
    (15, 'student013', '$2y$10$OtT.xoK0TVvWP6fDeDj/0eyjEK42G/EE3vmkX1qXbtMWOAqXjR4ai', '赵新宇', 'STUDENT', '13800000015', 'student013@freshman.edu.cn', NULL, 1, NULL, '学生M：待注册', NOW(), NOW(), 0),
    (16, 'student014', '$2y$10$OtT.xoK0TVvWP6fDeDj/0eyjEK42G/EE3vmkX1qXbtMWOAqXjR4ai', '周书禾', 'STUDENT', '13800000016', 'student014@freshman.edu.cn', NULL, 1, NULL, '学生N：待缴费', NOW(), NOW(), 0),
    (17, 'student015', '$2y$10$OtT.xoK0TVvWP6fDeDj/0eyjEK42G/EE3vmkX1qXbtMWOAqXjR4ai', '林晓雨', 'STUDENT', '13800000017', 'student015@freshman.edu.cn', NULL, 1, NULL, '学生O：待材料', NOW(), NOW(), 0);

-- 插入学院（2 条）
-- CS（计算机学院，学号前缀 1104）
-- MGMT（管理学院，学号前缀 1201）

INSERT INTO college (
    id, college_code, college_name, student_no_prefix, description, status, remark, create_time, update_time, deleted
) VALUES
    (1, 'CS', '计算机学院', '1104', '负责计算机类专业培养', 1, '课堂展示基础数据', NOW(), NOW(), 0),
    (2, 'MGMT', '管理学院', '1201', '负责管理类专业培养', 1, '课堂展示基础数据', NOW(), NOW(), 0);

-- 插入专业（4 条）
-- SE（软件工程）、CS01（计算机科学与技术）— 属计算机学院
-- ACC（会计学）、BAM（工商管理）— 属管理学院

INSERT INTO major (
    id, college_id, major_code, major_name, degree_type, school_years, description,
    status, remark, create_time, update_time, deleted
) VALUES
    (1, 1, 'SE', '软件工程', '本科', 4, '软件工程本科专业', 1, NULL, NOW(), NOW(), 0),
    (2, 1, 'CS01', '计算机科学与技术', '本科', 4, '计算机科学与技术本科专业', 1, NULL, NOW(), NOW(), 0),
    (3, 2, 'ACC', '会计学', '本科', 4, '会计学本科专业', 1, NULL, NOW(), NOW(), 0),
    (4, 2, 'BAM', '工商管理', '本科', 4, '工商管理本科专业', 1, NULL, NOW(), NOW(), 0);

-- 插入班级（3 条）
-- SE2601（软件工程 2026 级 1 班）— 计算机学院
-- CS2601（计算机 2026 级 1 班）— 计算机学院
-- ACC2601（会计 2026 级 1 班）— 管理学院

INSERT INTO class_info (
    id, class_code, class_name, college_id, major_id, enrollment_year, status,
    remark, create_time, update_time, deleted
) VALUES
    (1, 'SE2601', '软件工程2601班', 1, 1, 2026, 1, NULL, NOW(), NOW(), 0),
    (2, 'CS2601', '计算机2601班', 1, 2, 2026, 1, NULL, NOW(), NOW(), 0),
    (3, 'ACC2601', '会计2601班', 2, 3, 2026, 1, NULL, NOW(), NOW(), 0);

-- 插入辅导员（1 条）
-- 王老师（T2026001），关联 sys_user.id=2，管理计算机学院的班级

INSERT INTO counselor (
    id, user_id, counselor_no, name, gender, phone, email, college_id,
    office_location, status, remark, create_time, update_time, deleted
) VALUES
    (1, 2, 'T2026001', '王老师', '女', '13800000002', 'teacher001@freshman.edu.cn',
     1, '行政楼302', 1, '默认辅导员', NOW(), NOW(), 0);

-- 插入班级辅导员关联（2 条）
-- 王老师同时担任 SE2601 和 CS2601 的主辅导员

INSERT INTO class_counselor (
    id, class_id, counselor_id, relation_type, start_date, end_date, status,
    remark, create_time, update_time, deleted
) VALUES
    (1, 1, 1, 'PRIMARY', '2026-04-01', NULL, 1, '软件工程主辅导员', NOW(), NOW(), 0),
    (2, 2, 1, 'PRIMARY', '2026-04-01', NULL, 1, '计算机主辅导员', NOW(), NOW(), 0);

-- 插入宿舍楼（2 条）
-- 东区一号宿舍（男生宿舍）、西区第一组团（女生宿舍）

INSERT INTO dorm_building (
    id, building_code, building_name, campus, gender_type, floor_count,
    manager_name, manager_phone, status, remark, create_time, update_time, deleted
) VALUES
    (1, 'EAST-1', '东区一号宿舍', '东区', 'MALE', 6, '刘阿姨', '13900000011', 1, '2026级男生宿舍演示楼', NOW(), NOW(), 0),
    (2, 'WEST-1', '西区第一组团', '西区', 'FEMALE', 6, '赵阿姨', '13900000012', 1, '2026级女生宿舍演示楼', NOW(), NOW(), 0);

-- 插入宿舍房间（4 条）
-- 东区一号宿舍 E1-201 / E1-202，西区第一组团 W1-301 / W1-302

INSERT INTO dorm_room (
    id, building_id, room_no, room_type, capacity, gender_limit, status,
    remark, create_time, update_time, deleted
) VALUES
    (1, 1, 'E1-201', '四人间', 4, 'MALE', 1, NULL, NOW(), NOW(), 0),
    (2, 1, 'E1-202', '四人间', 4, 'MALE', 1, NULL, NOW(), NOW(), 0),
    (3, 2, 'W1-301', '四人间', 4, 'FEMALE', 1, NULL, NOW(), NOW(), 0),
    (4, 2, 'W1-302', '四人间', 4, 'FEMALE', 1, NULL, NOW(), NOW(), 0);

-- 插入导入批次（1 条）
-- 模拟 2026 级新生 CSV 导入批次，成功导入 15 条记录

INSERT INTO import_batch (
    id, batch_no, file_name, import_type, total_count, success_count, fail_count,
    operator_id, import_time, result_file_path, status, remark, create_time, update_time
) VALUES
    (1, 'IMP20260428001', 'freshman_students_2026_demo.csv', 'STUDENT', 15, 15, 0, 1,
     '2026-04-28 09:00:00', '/upload/import/result/IMP20260428001.csv', 'SUCCESS',
     '2026级新生导入批次', NOW(), NOW());

-- 插入学生（15 条，覆盖主要演示场景）

INSERT INTO student (
    id, user_id, admission_no, student_no, name, gender, id_card, birth_date,
    enrollment_year, college_id, major_id, class_id, dorm_room_id, admission_type,
    student_status, source_batch_id, status, remark, version, create_time, update_time, deleted
) VALUES
    (1, 3, 'ADM20260001', '202611040001', '张晨', '男', '110101200601010011', '2006-01-01',
     2026, 1, 1, 1, 1, '普通本科', 'CHECKED_IN', 1, 1, '学生A：最终报到完成', 1, NOW(), NOW(), 0),
    (2, 4, 'ADM20260002', '202611040002', '李明', '男', '110101200602020022', '2006-02-02',
     2026, 1, 2, 2, 2, '普通本科', 'ADMITTED', 1, 1, '学生B：已缴费已注册，宿舍钥匙待发放', 1, NOW(), NOW(), 0),
    (3, 5, 'ADM20260003', '202612010001', '赵雪', '女', '110101200603030033', '2006-03-03',
     2026, 2, 3, 3, 3, '普通本科', 'ADMITTED', 1, 1, '学生C：已填报信息，部分材料待核验', 0, NOW(), NOW(), 0),
    (4, 6, 'ADM20260004', '202611040003', '陈宇', '男', '110101200604040044', '2006-04-04',
     2026, 1, 1, 1, 1, '普通本科', 'ADMITTED', 1, 1, '学生D：党组织关系证明驳回', 0, NOW(), NOW(), 0),
    (5, 7, 'ADM20260005', '202612010002', '周婷', '女', '110101200605050055', '2006-05-05',
     2026, 2, 3, 3, 4, '普通本科', 'ADMITTED', 1, 1, '学生E：完全未报到', 0, NOW(), NOW(), 0),
    (6, 8, 'ADM20260006', '202611040004', '林悦', '女', '110101200606060066', '2006-06-06',
     2026, 1, 2, 2, 3, '普通本科', 'ADMITTED', 1, 1, '学生F：材料与缴费已完成，待注册', 0, NOW(), NOW(), 0),
    (7, 9, 'ADM20260007', '202611040005', '吴彬', '男', '110101200607070077', '2006-07-07',
     2026, 1, 1, 1, 2, '普通本科', 'ADMITTED', 1, 1, '学生G：已注册，待发放多项物品', 0, NOW(), NOW(), 0),
    (8, 10, 'ADM20260008', '202612010003', '顾然', '男', '110101200608080088', '2006-08-08',
     2026, 2, 3, 3, 1, '普通本科', 'ADMITTED', 1, 1, '学生H：材料已完成，待缴费', 0, NOW(), NOW(), 0),
    (9, 11, 'ADM20260009', '202611040006', '许安然', '女', '110101200609090099', '2006-09-09',
     2026, 1, 2, 2, 3, '普通本科', 'ADMITTED', 1, 1, '学生I：信息已填，待材料审核', 0, NOW(), NOW(), 0),
    (10, 12, 'ADM20260010', '202611040007', '程远航', '男', '110101200610101010', '2006-10-10',
     2026, 1, 1, 1, 1, '普通本科', 'ADMITTED', 1, 1, '学生J：事项已发放，待最终报到', 0, NOW(), NOW(), 0),
    (11, 13, 'ADM20260011', '202612010004', '沈嘉木', '男', '110101200611111111', '2006-11-11',
     2026, 2, 3, 3, 2, '普通本科', 'ADMITTED', 1, 1, '学生K：材料异常待处理', 0, NOW(), NOW(), 0),
    (12, 14, 'ADM20260012', '202611040008', '唐思涵', '女', '110101200612121212', '2006-12-12',
     2026, 1, 2, 2, 4, '普通本科', 'ADMITTED', 1, 1, '学生L：已注册，待发放多项物品', 0, NOW(), NOW(), 0),
    (13, 15, 'ADM20260013', '202611040009', '赵新宇', '男', '110101200601131313', '2006-01-13',
     2026, 1, 1, 1, 2, '普通本科', 'ADMITTED', 1, 1, '学生M：已缴费，待注册', 0, NOW(), NOW(), 0),
    (14, 16, 'ADM20260014', '202612010005', '周书禾', '女', '110101200602141414', '2006-02-14',
     2026, 2, 3, 3, 4, '普通本科', 'ADMITTED', 1, 1, '学生N：材料已完成，待缴费', 0, NOW(), NOW(), 0),
    (15, 17, 'ADM20260015', '202612010006', '林晓雨', '女', '110101200603151515', '2006-03-15',
     2026, 2, 3, 3, 3, '普通本科', 'ADMITTED', 1, 1, '学生O：信息已填，待材料审核', 0, NOW(), NOW(), 0);

-- 插入学生补充信息（15 条）

INSERT INTO student_detail (
    id, student_id, phone, email, nation, political_status, native_place,
    household_address, current_address, family_address, emergency_contact_name,
    emergency_contact_relation, emergency_contact_phone, arrival_time, arrival_station,
    transport_type, need_pickup, health_note, fill_status, submit_time, remark,
    version, create_time, update_time
) VALUES
    (1, 1, '13800010001', 'zhangchen@student.edu.cn', '汉族', '共青团员', '江苏南京',
     '江苏省南京市鼓楼区1号', '江苏省南京市鼓楼区1号', '江苏省南京市鼓楼区1号',
     '张父', '父亲', '13910000001', '2026-05-02 09:30:00', '南京南站', '高铁', 0,
     '健康', 1, '2026-04-28 10:00:00', '信息已完成', 1, NOW(), NOW()),
    (2, 2, '13800010002', 'liming@student.edu.cn', '汉族', '共青团员', '山东青岛',
     '山东省青岛市市南区2号', '山东省青岛市市南区2号', '山东省青岛市市南区2号',
     '李母', '母亲', '13910000002', '2026-05-02 13:30:00', '青岛站', '火车', 0,
     '健康', 1, '2026-04-28 11:00:00', '信息已完成', 1, NOW(), NOW()),
    (3, 3, '13800010003', 'zhaoxue@student.edu.cn', '汉族', '群众', '浙江杭州',
     '浙江省杭州市西湖区3号', '浙江省杭州市西湖区3号', '浙江省杭州市西湖区3号',
     '赵父', '父亲', '13910000003', '2026-05-03 09:00:00', '杭州东站', '高铁', 1,
     '需要接站', 1, '2026-04-29 09:00:00', '信息已完成', 1, NOW(), NOW()),
    (4, 4, '13800010004', 'chenyu@student.edu.cn', '汉族', '中共预备党员', '河南郑州',
     '河南省郑州市金水区4号', '河南省郑州市金水区4号', '河南省郑州市金水区4号',
     '陈母', '母亲', '13910000004', '2026-05-03 11:00:00', '郑州东站', '高铁', 0,
     '健康', 1, '2026-04-29 11:00:00', '信息已完成', 1, NOW(), NOW()),
    (5, 5, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL,
     NULL, NULL, NULL, 0, NULL, 0, NULL, '尚未填报', 0, NOW(), NOW()),
    (6, 6, '13800010006', 'linyue@student.edu.cn', '汉族', '共青团员', '浙江宁波',
     '浙江省宁波市海曙区6号', '浙江省宁波市海曙区6号', '浙江省宁波市海曙区6号',
     '林母', '母亲', '13910000006', '2026-05-03 13:00:00', '宁波站', '高铁', 0,
     '健康', 1, '2026-04-29 14:00:00', '待注册演示账号', 0, NOW(), NOW()),
    (7, 7, '13800010007', 'wubin@student.edu.cn', '汉族', '群众', '安徽合肥',
     '安徽省合肥市蜀山区7号', '安徽省合肥市蜀山区7号', '安徽省合肥市蜀山区7号',
     '吴父', '父亲', '13910000007', '2026-05-04 09:20:00', '合肥南站', '高铁', 0,
     '健康', 1, '2026-04-30 09:00:00', '待发放多项物品', 0, NOW(), NOW()),
    (8, 8, '13800010008', 'guran@student.edu.cn', '汉族', '共青团员', '江西南昌',
     '江西省南昌市东湖区8号', '江西省南昌市东湖区8号', '江西省南昌市东湖区8号',
     '顾母', '母亲', '13910000008', '2026-05-04 10:00:00', '南昌西站', '高铁', 0,
     '健康', 1, '2026-04-30 10:00:00', '待缴费演示账号', 0, NOW(), NOW()),
    (9, 9, '13800010009', 'xuanran@student.edu.cn', '汉族', '群众', '湖南长沙',
     '湖南省长沙市岳麓区9号', '湖南省长沙市岳麓区9号', '湖南省长沙市岳麓区9号',
     '许父', '父亲', '13910000009', '2026-05-04 10:30:00', '长沙南站', '高铁', 1,
     '需要接站', 1, '2026-04-30 10:30:00', '待材料审核', 0, NOW(), NOW()),
    (10, 10, '13800010010', 'chengyuanhang@student.edu.cn', '汉族', '共青团员', '湖北武汉',
     '湖北省武汉市洪山区10号', '湖北省武汉市洪山区10号', '湖北省武汉市洪山区10号',
     '程母', '母亲', '13910000010', '2026-05-04 11:00:00', '武汉站', '高铁', 0,
     '健康', 1, '2026-04-30 11:00:00', '待最终报到演示账号', 0, NOW(), NOW()),
    (11, 11, '13800010011', 'shenjiamu@student.edu.cn', '汉族', '群众', '福建厦门',
     '福建省厦门市思明区11号', '福建省厦门市思明区11号', '福建省厦门市思明区11号',
     '沈父', '父亲', '13910000011', '2026-05-04 11:20:00', '厦门北站', '高铁', 0,
     '脚踝扭伤，需人工跟进', 1, '2026-04-30 11:20:00', '异常待处理', 0, NOW(), NOW()),
    (12, 12, '13800010012', 'tangsihan@student.edu.cn', '汉族', '共青团员', '江苏苏州',
     '江苏省苏州市姑苏区12号', '江苏省苏州市姑苏区12号', '江苏省苏州市姑苏区12号',
     '唐母', '母亲', '13910000012', '2026-05-04 13:20:00', '苏州站', '高铁', 0,
     '健康', 1, '2026-04-30 13:20:00', '待发放多项物品', 0, NOW(), NOW()),
    (13, 13, '13800010013', 'zhaoxinyu@student.edu.cn', '汉族', '共青团员', '河北石家庄',
     '河北省石家庄市长安区13号', '河北省石家庄市长安区13号', '河北省石家庄市长安区13号',
     '赵母', '母亲', '13910000013', '2026-05-04 14:00:00', '石家庄站', '高铁', 0,
     '健康', 1, '2026-04-30 14:00:00', '待注册演示账号', 0, NOW(), NOW()),
    (14, 14, '13800010014', 'zhoushuhe@student.edu.cn', '汉族', '群众', '广东广州',
     '广东省广州市天河区14号', '广东省广州市天河区14号', '广东省广州市天河区14号',
     '周父', '父亲', '13910000014', '2026-05-04 14:20:00', '广州南站', '高铁', 0,
     '健康', 1, '2026-04-30 14:20:00', '待缴费演示账号', 0, NOW(), NOW()),
    (15, 15, '13800010015', 'linxiaoyu@student.edu.cn', '汉族', '共青团员', '四川成都',
     '四川省成都市武侯区15号', '四川省成都市武侯区15号', '四川省成都市武侯区15号',
     '林母', '母亲', '13910000015', '2026-05-04 15:00:00', '成都东站', '高铁', 1,
     '需要接站', 1, '2026-04-30 15:00:00', '待材料审核', 0, NOW(), NOW());

-- 插入材料类型（7 种）
-- 录取通知书（BOTH）、身份证（BOTH）、学生档案（ONSITE）
-- 党组织关系证明（ONSITE）、团组织关系证明（ONSITE）
-- 近期免冠证件照（ONLINE）、其他证明材料（BOTH）

INSERT INTO material_type (
    id, material_code, material_name, submit_mode, default_required, need_file,
    description, sort_order, status, remark, create_time, update_time, deleted
) VALUES
    (1, 'ADMISSION_NOTICE', '录取通知书', 'BOTH', 1, 1, '报到时需提供录取通知书', 1, 1, NULL, NOW(), NOW(), 0),
    (2, 'ID_CARD', '身份证', 'BOTH', 1, 1, '报到时需提供身份证原件及复印件', 2, 1, NULL, NOW(), NOW(), 0),
    (3, 'STUDENT_ARCHIVE', '学生档案', 'ONSITE', 1, 0, '现场提交纸质档案', 3, 1, NULL, NOW(), NOW(), 0),
    (4, 'PARTY_RELATION_PROOF', '党组织关系证明', 'ONSITE', 1, 0, '党员需提供党组织关系证明', 4, 1, NULL, NOW(), NOW(), 0),
    (5, 'LEAGUE_RELATION_PROOF', '团组织关系证明', 'ONSITE', 1, 0, '团员需提供团组织关系证明', 5, 1, NULL, NOW(), NOW(), 0),
    (6, 'ID_PHOTO', '近期免冠证件照', 'ONLINE', 1, 1, '上传电子版证件照', 6, 1, NULL, NOW(), NOW(), 0),
    (7, 'OTHER', '其他证明材料', 'BOTH', 1, 0, '根据学校通知补充提交', 7, 1, NULL, NOW(), NOW(), 0);

-- 插入学生材料记录（15 学生 × 7 材料类型）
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
             AND mt.material_code NOT IN ('ID_PHOTO') THEN '2026-05-02 09:35:00'
        ELSE NULL
    END,
    CASE
        WHEN s.admission_no IN ('ADM20260001', 'ADM20260002', 'ADM20260003', 'ADM20260004', 'ADM20260006', 'ADM20260007', 'ADM20260008', 'ADM20260009', 'ADM20260010', 'ADM20260011', 'ADM20260012', 'ADM20260013', 'ADM20260014', 'ADM20260015')
             AND mt.material_code NOT IN ('ID_PHOTO') THEN 1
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
JOIN material_type mt ON mt.deleted = 0;

-- 插入文件记录（8 条）
INSERT INTO file_record (
    student_id, student_material_id, uploader_id, file_type, original_name,
    stored_name, file_path, file_size, mime_type, upload_time, review_status,
    status, remark, create_time, update_time, deleted
)
SELECT s.id, sm.id, s.user_id, mt.material_code, payload.original_name, payload.stored_name,
       payload.file_path, payload.file_size, payload.mime_type, payload.upload_time, payload.review_status,
       1, payload.remark, NOW(), NOW(), 0
FROM (
    SELECT 'ADM20260001' AS admission_no, 'ADMISSION_NOTICE' AS material_code, '录取通知书-张晨.png' AS original_name,
           'demo_admission_notice_zhangchen.png' AS stored_name, 'materials/1/demo_admission_notice_zhangchen.png' AS file_path,
           2259491 AS file_size, 'image/png' AS mime_type, '2026-05-02 09:25:00' AS upload_time, 'APPROVED' AS review_status,
           '学生A录取通知书' AS remark
    UNION ALL
    SELECT 'ADM20260001', 'ID_PHOTO', '近期免冠证件照-张晨.png', 'demo_id_photo_zhangchen.png',
           'materials/1/demo_id_photo_zhangchen.png', 1563862, 'image/png', '2026-05-02 09:26:00', 'APPROVED', '学生A证件照'
    UNION ALL
    SELECT 'ADM20260003', 'ADMISSION_NOTICE', '录取通知书-赵雪.pdf', '20260429093000_admission_3.pdf',
           'materials/3/20260429093000_admission_3.pdf', 198721, 'application/pdf', '2026-04-29 09:30:00', 'PENDING', '学生C录取通知书待核验'
    UNION ALL
    SELECT 'ADM20260003', 'ID_CARD', '身份证-赵雪.jpg', '20260429093500_idcard_3.jpg',
           'materials/3/20260429093500_idcard_3.jpg', 102456, 'image/jpeg', '2026-04-29 09:35:00', 'PENDING', '学生C身份证待核验'
    UNION ALL
    SELECT 'ADM20260004', 'PARTY_RELATION_PROOF', '党组织关系证明-陈宇.pdf', '20260429113000_party_4.pdf',
           'materials/4/20260429113000_party_4.pdf', 164232, 'application/pdf', '2026-04-29 11:30:00', 'REJECTED', '学生D党组织关系证明被驳回'
    UNION ALL
    SELECT 'ADM20260009', 'ID_PHOTO', '近期免冠证件照-许安然.jpg', '20260430103500_id_photo_9.jpg',
           'materials/9/20260430103500_id_photo_9.jpg', 113456, 'image/jpeg', '2026-04-30 10:35:00', 'PENDING', '学生I证件照待审核'
    UNION ALL
    SELECT 'ADM20260011', 'OTHER', '补充证明材料-沈嘉木.pdf', '20260430112000_other_11.pdf',
           'materials/11/20260430112000_other_11.pdf', 144232, 'application/pdf', '2026-04-30 11:20:00', 'REJECTED', '学生K补充材料被驳回'
    UNION ALL
    SELECT 'ADM20260015', 'ID_CARD', '身份证-林晓雨.jpg', '20260430150500_idcard_15.jpg',
           'materials/15/20260430150500_idcard_15.jpg', 100256, 'image/jpeg', '2026-04-30 15:05:00', 'PENDING', '学生O身份证待审核'
) payload
JOIN student s ON s.admission_no = payload.admission_no
JOIN material_type mt ON mt.material_code = payload.material_code
JOIN student_material sm ON sm.student_id = s.id AND sm.material_type_id = mt.id;

UPDATE student_material sm
JOIN file_record fr ON fr.student_material_id = sm.id AND fr.deleted = 0
SET sm.latest_file_id = fr.id,
    sm.update_time = NOW();

-- 插入材料审核记录
INSERT INTO material_review (
    student_material_id, file_id, student_id, reviewer_id, review_status,
    review_comment, review_time, create_time, update_time
)
SELECT sm.id, fr.id, s.id, 1, reviews.review_status, reviews.review_comment, reviews.review_time, NOW(), NOW()
FROM (
    SELECT 'ADM20260001' AS admission_no, 'ADMISSION_NOTICE' AS material_code, 'APPROVED' AS review_status, '录取通知书信息一致' AS review_comment, '2026-05-02 09:40:00' AS review_time
    UNION ALL
    SELECT 'ADM20260001', 'ID_PHOTO', 'APPROVED', '证件照清晰可用', '2026-05-02 09:44:00'
    UNION ALL
    SELECT 'ADM20260004', 'PARTY_RELATION_PROOF', 'REJECTED', '党组织关系证明缺少盖章', '2026-05-02 11:23:00'
    UNION ALL
    SELECT 'ADM20260011', 'OTHER', 'REJECTED', '补充证明材料缺少签字', '2026-05-02 11:40:00'
) reviews
JOIN student s ON s.admission_no = reviews.admission_no
JOIN material_type mt ON mt.material_code = reviews.material_code
JOIN student_material sm ON sm.student_id = s.id AND sm.material_type_id = mt.id
LEFT JOIN file_record fr ON fr.student_material_id = sm.id AND fr.deleted = 0;

-- 插入发放事项类型（5 种）
-- 正式学号（need_identifier=1）、校园卡（1）、宿舍钥匙（1）
-- 报到单（0）、学生手册（0）

INSERT INTO issued_item_type (
    id, item_code, item_name, default_required, need_identifier, description,
    sort_order, status, remark, create_time, update_time, deleted
) VALUES
    (1, 'STUDENT_NO', '正式学号', 1, 1, '新生正式学号发放', 1, 1, NULL, NOW(), NOW(), 0),
    (2, 'CAMPUS_CARD', '校园卡', 1, 1, '校园一卡通发放', 2, 1, NULL, NOW(), NOW(), 0),
    (3, 'DORM_KEY', '宿舍钥匙', 1, 1, '宿舍钥匙发放', 3, 1, NULL, NOW(), NOW(), 0),
    (4, 'REGISTRATION_FORM', '报到单或注册证明', 1, 0, '注册完成后领取报到单', 4, 1, NULL, NOW(), NOW(), 0),
    (5, 'STUDENT_HANDBOOK', '学生手册', 1, 0, '领取学生手册', 5, 1, NULL, NOW(), NOW(), 0);

-- 插入发放事项记录（15 学生 × 5 事项）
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
JOIN issued_item_type it ON it.deleted = 0;

-- 插入报到状态（15 条）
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
JOIN student_detail sd ON sd.student_id = s.id;

-- 插入导入错误记录（1 条）
-- 模拟导入时专业编码不存在的错误行

INSERT INTO import_error_record (
    id, batch_id, row_no, raw_data, error_field, error_message, create_time
) VALUES
    (1, 1, 6, '姓名为空,专业编码不存在', 'major_code', '示例错误：专业编码不存在，已写入错误记录', NOW());

-- 插入操作日志（3 条）
-- 系统管理员导入新生、驳回异常材料、完成闭环报到

INSERT INTO operation_log (
    id, operator_id, operator_name, operator_role, module, operation_type,
    operation_desc, target_id, target_type, request_method, request_uri,
    ip_address, operation_time, result, error_message, create_time
) VALUES
    (1, 1, '系统管理员', 'ADMIN', 'IMPORT', 'IMPORT_STUDENT',
     '导入2026级新生基础信息', 1, 'import_batch', 'POST', '/api/admin/import/students',
     '127.0.0.1', '2026-04-28 09:05:00', 'SUCCESS', NULL, NOW()),
    (2, 1, '系统管理员', 'ADMIN', 'MATERIAL_REVIEW', 'REVIEW_REJECT',
     '驳回学生D党组织关系证明', 1, 'student_material', 'POST', '/api/admin/materials/review',
     '127.0.0.1', '2026-05-02 11:23:00', 'SUCCESS', NULL, NOW()),
    (3, 1, '系统管理员', 'ADMIN', 'CHECKIN', 'FINAL_CHECKIN',
     '完成张晨最终报到闭环', 1, 'student', 'PUT', '/api/admin/checkin/1/final',
     '127.0.0.1', '2026-05-02 10:40:00', 'SUCCESS', NULL, NOW());


-- ==================================================================
-- 阶段四：并发控制示例
-- 展示最终报到、发放事项、材料核验三种场景的条件更新 SQL
-- 实际代码中通过 MyBatis-Plus @Version 注解和 Mapper XML 中的条件 UPDATE 实现
-- ==================================================================

-- 并发控制示例：最终报到必须使用事务 + 条件更新 + version 乐观锁。
-- 影响行数为 1：更新成功。
-- 影响行数为 0：已经报到、前置条件不满足，或版本冲突。
--
-- UPDATE checkin_status
-- SET final_checked = 1,
--     final_checked_time = NOW(),
--     final_operator_id = ?,
--     current_step = 'FINISHED',
--     version = version + 1,
--     update_time = NOW()
-- WHERE student_id = ?
--   AND info_completed = 1
--   AND material_completed = 1
--   AND paid = 1
--   AND registered = 1
--   AND items_issued = 1
--   AND final_checked = 0
--   AND version = ?;
--
-- 并发控制示例：发放事项必须使用条件更新避免重复发放。
--
-- UPDATE item_issue_record
-- SET issue_status = 'ISSUED',
--     item_identifier = ?,
--     issue_time = NOW(),
--     issuer_id = ?,
--     receive_confirm_time = NOW(),
--     version = version + 1,
--     update_time = NOW()
-- WHERE id = ?
--   AND issue_status = 'PENDING'
--   AND version = ?;
--
-- 并发控制示例：材料核验必须使用条件更新避免重复审核。
--
-- UPDATE student_material
-- SET material_status = ?,
--     reviewer_id = ?,
--     review_time = NOW(),
--     review_comment = ?,
--     version = version + 1,
--     update_time = NOW()
-- WHERE id = ?
--   AND material_status IN ('SUBMITTED', 'PENDING')
--   AND version = ?;
