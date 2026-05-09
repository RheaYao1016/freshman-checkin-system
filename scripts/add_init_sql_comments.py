#!/usr/bin/env python3
"""
为 init.sql 添加中文注释。
只加注释，不改任何 SQL 语句。
"""

import re

init_sql_path = "/home/lee/yry/code/freshman-checkin-system/docker/init.sql"

with open(init_sql_path, "r", encoding="utf-8") as f:
    content = f.read()

# ============================================================
# 1. 文件头注释
# ============================================================
header = """\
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

"""

# ============================================================
# 2. 定义要插入的注释
# ============================================================

# 表的中文名映射，用于 CREATE TABLE 前的注释
table_comments = {
    "sys_user": """\
-- 系统用户表。
-- 三种角色共用同一张登录表：ADMIN（管理员）、COUNSELOR（辅导员）、STUDENT（学生）。
-- username 唯一索引，password_hash 存 bcrypt 加密值。
-- 学生由导入建档时自动创建 sys_user 记录，不开放注册。
-- status=0 表示账号被禁用。""",

    "college": """\
-- 学院表。
-- 学院是学校的一级教学单位，一个学院下有多个专业。
-- student_no_prefix 是学号前缀（如 1104 表示计算机学院），用于自动生成学号。""",

    "major": """\
-- 专业表。
-- 专业隶属于某个学院（college_id 外键关联 college.id）。
-- degree_type 表示培养层次（本科、硕士），school_years 表示学制年数。""",

    "class_info": """\
-- 班级表。
-- 班级隶属于某个学院和专业（college_id + major_id）。
-- enrollment_year 是入学年份，用于按年级筛选。""",

    "counselor": """\
-- 辅导员表。
-- 辅导员对应一个 sys_user（user_id 唯一），通过 class_counselor 表关联多个班级。
-- 一个辅导员可以管理多个班级，一个班级也可以有多个辅导员（relation_type 区分主次）。""",

    "class_counselor": """\
-- 辅导员与班级的多对多关联表。
-- relation_type：PRIMARY（主辅导员）、SECONDARY（副辅导员）。
-- (class_id, counselor_id, deleted) 联合唯一。""",

    "dorm_building": """\
-- 宿舍楼表。
-- gender_type：MALE（男宿）、FEMALE（女宿）、MIXED（混宿，按房间分）。
-- 同一栋楼可能包含不同类型的房间。""",

    "dorm_room": """\
-- 宿舍房间表。
-- (building_id, room_no) 联合唯一。
-- capacity 是房间容量，gender_limit 限制入住性别。
-- status 可标记房间是否可用。""",

    "import_batch": """\
-- 导入批次表。
-- 记录每次 CSV 导入的元信息：文件名、导入类型、成功/失败计数。
-- 用于追踪导入历史和查看失败结果文件。""",

    "import_error_record": """\
-- 导入错误记录表。
-- 记录 CSV 导入过程中校验失败的行，包含原始数据行和错误信息。
-- 通过 batch_id 关联到导入批次。""",

    "student": """\
-- =====================================================================
-- 学生表（核心实体）。
-- 学生的"主表"，关联了用户账号、学籍信息、所属学院/专业/班级/宿舍。
-- 业务主键是 admission_no（录取编号），由教务处导入时确定。
-- student_no 在建档时自动生成（学院前缀 + 序号）。
-- id_card 唯一索引，student_status 存英文枚举（ADMITTED/CHECKED_IN/GRADUATED 等）。
-- version 字段用于乐观锁并发控制。deleted 字段用于逻辑删除。
-- 所有管理端的"新生管理"查询最终都关联到此表。
-- =====================================================================""" ,

    "student_detail": """\
-- 学生补充信息表。
-- 与 student 一对一（student_id 唯一），存储学生填报的个人信息。
-- fill_status：0=未填报，1=已填报。
-- submit_time 记录首次填报时间。
-- 关键约束：phone、family_address、emergency_contact_* 至少填写才允许推进流程。""",

    "material_type": """\
-- 材料类型定义表。
-- 系统预定义学生需要提交的材料种类，如录取通知书、身份证、学生档案等。
-- submit_mode：ONLINE（线上上传）、ONSITE（线下提交）、BOTH（线上或线下均可）。
-- need_file：是否需要上传文件（线下提交的材料可能不需要文件）。
-- sort_order 控制前端展示顺序。""",

    "student_material": """\
-- 学生材料记录表。
-- 存储每个学生需要提交的每种材料的状态和审核信息。
-- (student_id, material_type_id) 联合唯一，确保每种材料每种学生只有一条记录。
-- material_status：PENDING（待提交）、SUBMITTED（已提交/待审核）、APPROVED（已通过）、REJECTED（已驳回）。
-- version 字段用于乐观锁，防止重复审核。
-- 材料状态回退会影响 checkin_status 的流程步骤推进。""",

    "file_record": """\
-- 文件记录表。
-- 存储学生上传的每个文件的元信息（原始名、存储名、路径、大小、MIME 类型）。
-- 文件存储在磁盘上，数据库只保存路径和元数据。
-- review_status：PENDING（待审核）、APPROVED（已通过）、REJECTED（已驳回）。""",

    "material_review": """\
-- 材料审核记录表。
-- 每次审核操作生成一条记录，包含审核人、审核结果、审核意见和时间。
-- 无主键自增 ID（用 id），但不设逻辑删除，审核记录永久保留。
-- 通过 student_material_id 关联到被审核的材料。""",

    "issued_item_type": """\
-- 发放事项类型定义表。
-- 系统预定义需要发放给学生的物品，如正式学号、校园卡、宿舍钥匙等。
-- need_identifier：是否需要录入编号（学号/校园卡号需要，学生手册不需要）。
-- sort_order 控制发放顺序。""",

    "item_issue_record": """\
-- 发放事项记录表。
-- 存储每个学生的每种发放事项的状态和标识信息。
-- (student_id, item_type_id) 联合唯一。
-- issue_status：PENDING（待发放）、ISSUED（已发放）。
-- item_identifier 存储具体编号（如学号、校园卡号、钥匙编号）。
-- version 字段用于乐观锁，防止重复发放。""",

    "checkin_status": """\
-- =====================================================================
-- 报到状态表（核心流程表）。
-- 与 student 一对一，跟踪每个学生的完整报到流程。
-- 流程共 6 步：NOT_STARTED -> INFO_COMPLETED -> MATERIAL_COMPLETED ->
-- PAID -> REGISTERED -> ITEMS_ISSUED -> FINISHED。
-- 每个步骤有独立的完成标记和时间戳。
-- abnormal_flag=1 表示该学生被标记为异常，需要管理员介入处理。
-- current_step 表示当前所处的流程步骤。
-- version 字段用于乐观锁，所有状态推进操作必须通过条件 UPDATE 保证原子性。
-- =====================================================================""" ,

    "operation_log": """\
-- 操作日志表。
-- 记录所有关键操作的审计日志，包括谁在什么时间做了什么操作。
-- 记录操作人、操作类型、目标对象、IP 地址、操作结果。
-- 用于安全审计和问题排查。
-- 不设逻辑删除，日志永久保留。""",
}

# INSERT 阶段的分组注释
insert_groups = {
    "sys_user": """\
-- 插入演示用户（7 条）
-- admin      — 系统管理员（ADMIN）
-- teacher001 — 辅导员王老师（COUNSELOR）
-- student001~005 — 5 名测试学生（STUDENT）
-- 密码均为 bcrypt 加密的 "123456"（$2y$10$OtT...）。""",

    "college": """\
-- 插入学院（2 条）
-- CS（计算机学院，学号前缀 1104）
-- MGMT（管理学院，学号前缀 1201）""",

    "major": """\
-- 插入专业（4 条）
-- SE（软件工程）、CS01（计算机科学与技术）— 属计算机学院
-- ACC（会计学）、BAM（工商管理）— 属管理学院""",

    "class_info": """\
-- 插入班级（3 条）
-- SE2601（软件工程 2026 级 1 班）— 计算机学院
-- CS2601（计算机 2026 级 1 班）— 计算机学院
-- ACC2601（会计 2026 级 1 班）— 管理学院""",

    "counselor": """\
-- 插入辅导员（1 条）
-- 王老师（T2026001），关联 sys_user.id=2，管理计算机学院的班级""",

    "class_counselor": """\
-- 插入班级辅导员关联（2 条）
-- 王老师同时担任 SE2601 和 CS2601 的主辅导员""",

    "dorm_building": """\
-- 插入宿舍楼（2 条）
-- 东区一号宿舍（男生宿舍）、西区第一组团（女生宿舍）""",

    "dorm_room": """\
-- 插入宿舍房间（4 条）
-- E1-201/E1-202（男生四人间）、W1-301/W1-302（女生四人间）""",

    "import_batch": """\
-- 插入导入批次（1 条）
-- 模拟 2026 级新生 CSV 导入批次，成功导入 5 条记录""",

    "student": """\
-- 插入学生（5 条，覆盖不同报到场景）
-- 学生A（张晨）：已完成全部报到（CHECKED_IN）
-- 学生B（李明）：已缴费已注册，宿舍钥匙未发放
-- 学生C（赵雪）：已填报信息，部分材料已上传
-- 学生D（陈宇）：党组织关系证明被驳回（异常）
-- 学生E（周婷）：完全未开始报到""",

    "student_detail": """\
-- 插入学生补充信息（5 条，对应 5 名学生）
-- 前 4 人已填报信息（fill_status=1），学生E 未填报（fill_status=0）
-- 包含联系信息、家庭地址、紧急联系人、到校信息等""",

    "material_type": """\
-- 插入材料类型（7 种）
-- 录取通知书（BOTH）、身份证（BOTH）、学生档案（ONSITE）
-- 党组织关系证明（ONSITE）、团组织关系证明（ONSITE）
-- 近期免冠证件照（ONLINE）、其他证明材料（BOTH）""",

    "student_material": """\
-- 插入学生材料记录（35 条 = 5 学生 × 7 材料类型）
-- 学生A：全部已通过（APPROVED）
-- 学生B：全部已通过（APPROVED），无线上文件
-- 学生C：部分已提交（SUBMITTED），部分待提交（PENDING）
-- 学生D：大部分通过，党组织关系证明被驳回（REJECTED）
-- 学生E：全部待提交（PENDING）""",

    "file_record": """\
-- 插入文件记录（5 条）
-- 学生A上传了录取通知书 PDF 和证件照 JPG（已审核）
-- 学生C上传了录取通知书 PDF 和身份证 JPG（待审核）
-- 学生D上传了党组织关系证明 PDF（已驳回）""",

    "material_review": """\
-- 插入材料审核记录（4 条）
-- 学生A录取通知书审核通过、证件照审核通过
-- 学生D党组织关系证明被驳回（缺少盖章）
-- 学生D身份证现场核验通过""",

    "issued_item_type": """\
-- 插入发放事项类型（5 种）
-- 正式学号（need_identifier=1）、校园卡（1）、宿舍钥匙（1）
-- 报到单（0）、学生手册（0）""",

    "item_issue_record": """\
-- 插入发放事项记录（25 条 = 5 学生 × 5 发放事项）
-- 学生A：5 项全部已发放（ISSUED）
-- 学生B：4 项已发放，宿舍钥匙待发放（PENDING）
-- 学生C~E：全部待发放（PENDING）""",

    "checkin_status": """\
-- 插入报到状态（5 条，对应 5 名学生，覆盖主要流程节点）
-- 学生A：FINISHED（全部完成）
-- 学生B：REGISTERED（已缴费已注册）
-- 学生C：INFO_COMPLETED（已填信息，材料待核验）
-- 学生D：ABNORMAL（异常，党组织关系证明驳回）
-- 学生E：NOT_STARTED（未开始）""",

    "import_error_record": """\
-- 插入导入错误记录（1 条）
-- 模拟导入时专业编码不存在的错误行""",

    "operation_log": """\
-- 插入操作日志（2 条）
-- 系统管理员导入新生、驳回学生D党组织关系证明""",
}

# ============================================================
# 3. 构建新的带注释内容
# ============================================================

lines = content.split("\n")
result = []
i = 0

# 先加文件头
# 找到 SET NAMES 之后的第一条 DROP TABLE，在 DROP 之前插入阶段注释
# 或者直接加到文件开头
result.append(header)

# 跳过原有内容的前几行（CREATE DATABASE 等），保留它们
# 我们逐行处理，在合适位置插入注释
in_drop = False
in_create = False
current_create_table = ""
in_insert = False
current_insert_table = ""

# 重新处理：先保留文件原有结构，再插入注释
# 更简单的方式：分阶段构建
# 阶段1：建库语句
# 阶段2：DROP 语句
# 阶段3：CREATE TABLE 语句（每个前面加注释）
# 阶段4：INSERT 语句（每个前面加注释）
# 阶段5：并发控制示例

# 让我们按行处理
current_table_name = None
waiting_for_create_comment = False
waiting_for_insert_comment = False

for line in content.split("\n"):
    stripped = line.strip()

    # ---- DROP 阶段 ----
    if stripped == "SET NAMES utf8mb4;":
        result.append(line)
        result.append("")
        result.append("-- ==================================================================")
        result.append("-- 阶段一：删表（按依赖关系逆序）")
        result.append("-- 先删子表（有外键依赖的），再删父表")
        result.append("-- ==================================================================")
        result.append("")
        continue

    # ---- DROP TABLE 语句 ----
    if stripped.startswith("DROP TABLE IF EXISTS"):
        if not in_drop:
            in_drop = True
        result.append(line)
        continue

    # ---- 从 DROP 过渡到 CREATE ----
    if in_drop and not stripped.startswith("DROP TABLE IF EXISTS"):
        in_drop = False
        result.append("")
        result.append("-- ==================================================================")
        result.append("-- 阶段二：建表（按依赖关系顺序）")
        result.append("-- 基础数据表（sys_user → college → major → class_info → counselor → class_counselor → dorm_building → dorm_room → import_batch → import_error_record）")
        result.append("-- 核心业务表（student → student_detail → material_type → student_material → file_record → material_review → issued_item_type → item_issue_record → checkin_status → operation_log）")
        result.append("-- ==================================================================")
        result.append("")
        result.append(line)
        continue

    # ---- CREATE TABLE 语句 ----
    create_match = re.match(r"CREATE TABLE (\w+)", stripped)
    if create_match:
        table_name = create_match.group(1)
        comment = table_comments.get(table_name, f"-- {table_name} 表")
        result.append("")
        result.append(comment)
        result.append("")
        result.append(line)
        in_create = True
        continue

    # ---- INSERT 语句 ----
    insert_match = re.match(r"INSERT INTO (\w+)", stripped)
    if insert_match:
        table_name = insert_match.group(1)
        if not in_insert:
            # 第一次 INSERT，加阶段标题
            result.append("")
            result.append("-- ==================================================================")
            result.append("-- 阶段三：插入演示数据")
            result.append("-- 数据覆盖正常、异常、未开始等各业务场景")
            result.append("-- ==================================================================")
            result.append("")
            in_insert = True

        comment = insert_groups.get(table_name, f"-- 插入 {table_name} 数据")
        result.append(comment)
        result.append("")
        result.append(line)
        continue

    # ---- 并发控制示例 ----
    if stripped.startswith("-- 并发控制示例"):
        if in_insert:
            result.append("")
            result.append("-- ==================================================================")
            result.append("-- 阶段四：并发控制示例")
            result.append("-- 展示最终报到、发放事项、材料核验三种场景的条件更新 SQL")
            result.append("-- 实际代码中通过 MyBatis-Plus @Version 注解和 Mapper XML 中的条件 UPDATE 实现")
            result.append("-- ==================================================================")
            result.append("")
            in_insert = False
        result.append(line)
        continue

    # 其余行原样保留
    result.append(line)

# 写入回文件
output = "\n".join(result)

with open(init_sql_path, "w", encoding="utf-8") as f:
    f.write(output)

print(f"✅ init.sql 注释添加完成")
