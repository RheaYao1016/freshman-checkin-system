#!/usr/bin/env python3
"""
解析 init.sql 并读取 MySQL DESC 信息，生成数据库表导出文档。
输出 Markdown 文件到 docs/my_files/sql导出/。
"""

import re
import os

INIT_SQL_PATH = "/home/lee/yry/code/freshman-checkin-system/docker/init.sql"
OUTPUT_DIR = "/home/lee/yry/code/freshman-checkin-system/docs/my_files/sql导出"
MYSQL_DESC_FILE = "/tmp/mysql_desc_output.txt"

# 表的中文名称
TABLE_CN_NAMES = {
    "sys_user": "系统用户表",
    "college": "学院表",
    "major": "专业表",
    "class_info": "班级表",
    "counselor": "辅导员表",
    "class_counselor": "辅导员班级关联表",
    "dorm_building": "宿舍楼表",
    "dorm_room": "宿舍房间表",
    "import_batch": "导入批次表",
    "import_error_record": "导入错误记录表",
    "student": "学生表",
    "student_detail": "学生补充信息表",
    "material_type": "材料类型定义表",
    "student_material": "学生材料记录表",
    "file_record": "文件记录表",
    "material_review": "材料审核记录表",
    "issued_item_type": "发放事项类型定义表",
    "item_issue_record": "发放事项记录表",
    "checkin_status": "报到状态表",
    "operation_log": "操作日志表",
}

# 表排序（建表顺序）
TABLE_ORDER = [
    "sys_user", "college", "major", "class_info", "counselor", "class_counselor",
    "dorm_building", "dorm_room", "import_batch", "import_error_record",
    "student", "student_detail", "material_type", "student_material",
    "file_record", "material_review", "issued_item_type", "item_issue_record",
    "checkin_status", "operation_log",
]

# 表的字段说明（中文含义）
FIELD_COMMENTS = {
    "sys_user": {
        "id": "主键 ID",
        "username": "用户名（登录用，学生初始化等于录取编号）",
        "password_hash": "密码哈希（bcrypt 加密）",
        "real_name": "真实姓名",
        "role": "角色：ADMIN/COUNSELOR/STUDENT",
        "phone": "手机号",
        "email": "邮箱",
        "avatar": "头像 URL",
        "status": "状态：1=启用，0=禁用",
        "last_login_time": "最后登录时间",
        "remark": "备注",
        "create_time": "创建时间",
        "update_time": "更新时间",
        "deleted": "逻辑删除：0=未删除，1=已删除",
    },
    "college": {
        "id": "主键 ID",
        "college_code": "学院编码（如 CS、MGMT）",
        "college_name": "学院名称",
        "student_no_prefix": "学号前缀（4 位数字，如 1104）",
        "description": "学院描述",
        "status": "状态：1=启用",
        "remark": "备注",
        "create_time": "创建时间",
        "update_time": "更新时间",
        "deleted": "逻辑删除：0=未删除",
    },
    "major": {
        "id": "主键 ID",
        "college_id": "所属学院 ID",
        "major_code": "专业编码（如 SE、CS01）",
        "major_name": "专业名称",
        "degree_type": "培养层次（本科、硕士，用于区分同名专业）",
        "school_years": "学制年数（默认 4 年）",
        "description": "专业描述",
        "status": "状态：1=启用",
        "remark": "备注",
        "create_time": "创建时间",
        "update_time": "更新时间",
        "deleted": "逻辑删除",
    },
    "class_info": {
        "id": "主键 ID",
        "class_code": "班级编码（如 SE2601）",
        "class_name": "班级名称",
        "college_id": "所属学院 ID",
        "major_id": "所属专业 ID",
        "enrollment_year": "入学年份",
        "status": "状态：1=启用",
        "remark": "备注",
        "create_time": "创建时间",
        "update_time": "更新时间",
        "deleted": "逻辑删除",
    },
    "counselor": {
        "id": "主键 ID",
        "user_id": "关联系统用户 ID",
        "counselor_no": "辅导员编号（如 T2026001）",
        "name": "辅导员姓名",
        "gender": "性别",
        "phone": "手机号",
        "email": "邮箱",
        "college_id": "所属学院 ID",
        "office_location": "办公地点",
        "status": "状态：1=启用",
        "remark": "备注",
        "create_time": "创建时间",
        "update_time": "更新时间",
        "deleted": "逻辑删除",
    },
    "class_counselor": {
        "id": "主键 ID",
        "class_id": "班级 ID",
        "counselor_id": "辅导员 ID",
        "relation_type": "关联类型：PRIMARY（主）/ SECONDARY（副）",
        "start_date": "开始日期",
        "end_date": "结束日期",
        "status": "状态",
        "remark": "备注",
        "create_time": "创建时间",
        "update_time": "更新时间",
        "deleted": "逻辑删除",
    },
    "dorm_building": {
        "id": "主键 ID",
        "building_code": "宿舍楼编码（如 D-A）",
        "building_name": "宿舍楼名称",
        "campus": "校区",
        "gender_type": "性别类型：MALE/FEMALE/MIXED",
        "floor_count": "楼层数",
        "manager_name": "管理员姓名",
        "manager_phone": "管理员电话",
        "status": "状态",
        "remark": "备注",
        "create_time": "创建时间",
        "update_time": "更新时间",
        "deleted": "逻辑删除",
    },
    "dorm_room": {
        "id": "主键 ID",
        "building_id": "所属宿舍楼 ID",
        "room_no": "房间号（如 101）",
        "room_type": "房间类型（四人间等）",
        "capacity": "容量（默认 4 人）",
        "gender_limit": "性别限制：MALE/FEMALE/MIXED",
        "status": "状态",
        "remark": "备注",
        "create_time": "创建时间",
        "update_time": "更新时间",
        "deleted": "逻辑删除",
    },
    "import_batch": {
        "id": "主键 ID",
        "batch_no": "批次编号（如 IMP20260428001）",
        "file_name": "导入文件名",
        "import_type": "导入类型（默认 STUDENT）",
        "total_count": "总记录数",
        "success_count": "成功数",
        "fail_count": "失败数",
        "operator_id": "操作人 ID",
        "import_time": "导入时间",
        "result_file_path": "结果文件路径",
        "status": "状态：SUCCESS/FAILED",
        "remark": "备注",
        "create_time": "创建时间",
        "update_time": "更新时间",
    },
    "import_error_record": {
        "id": "主键 ID",
        "batch_id": "所属导入批次 ID",
        "row_no": "CSV 行号",
        "raw_data": "原始数据行",
        "error_field": "错误字段",
        "error_message": "错误信息",
        "create_time": "创建时间",
    },
    "student": {
        "id": "主键 ID",
        "user_id": "关联系统用户 ID",
        "admission_no": "录取编号（业务主键，导入时确定）",
        "student_no": "学号（建档时自动生成）",
        "name": "学生姓名",
        "gender": "性别",
        "id_card": "身份证号（唯一）",
        "birth_date": "出生日期",
        "enrollment_year": "入学年份",
        "college_id": "所属学院 ID",
        "major_id": "所属专业 ID",
        "class_id": "所属班级 ID",
        "dorm_room_id": "宿舍房间 ID",
        "admission_type": "招生类型（普通本科等）",
        "student_status": "学籍状态：ADMITTED/CHECKED_IN 等",
        "source_batch_id": "来源导入批次 ID",
        "status": "状态：1=启用",
        "remark": "备注",
        "version": "乐观锁版本号",
        "create_time": "创建时间",
        "update_time": "更新时间",
        "deleted": "逻辑删除：0=未删除",
    },
    "student_detail": {
        "id": "主键 ID",
        "student_id": "学生 ID（唯一）",
        "phone": "手机号",
        "email": "邮箱",
        "nation": "民族",
        "political_status": "政治面貌",
        "native_place": "籍贯",
        "household_address": "户籍地址",
        "current_address": "当前地址",
        "family_address": "家庭地址",
        "emergency_contact_name": "紧急联系人姓名",
        "emergency_contact_relation": "紧急联系人关系",
        "emergency_contact_phone": "紧急联系人电话",
        "arrival_time": "到校时间",
        "arrival_station": "到达车站",
        "transport_type": "交通方式",
        "need_pickup": "是否需要接站：0=否，1=是",
        "health_note": "健康状况备注",
        "fill_status": "填报状态：0=未填报，1=已填报",
        "submit_time": "首次提交时间",
        "remark": "备注",
        "version": "乐观锁版本号",
        "create_time": "创建时间",
        "update_time": "更新时间",
    },
    "material_type": {
        "id": "主键 ID",
        "material_code": "材料编码（如 ADMISSION_NOTICE）",
        "material_name": "材料名称",
        "submit_mode": "提交方式：ONLINE/ONSITE/BOTH",
        "default_required": "默认是否必须：1=是，0=否",
        "need_file": "是否需要文件上传：1=是，0=否",
        "description": "描述",
        "sort_order": "排序序号",
        "status": "状态",
        "remark": "备注",
        "create_time": "创建时间",
        "update_time": "更新时间",
        "deleted": "逻辑删除",
    },
    "student_material": {
        "id": "主键 ID",
        "student_id": "学生 ID",
        "material_type_id": "材料类型 ID",
        "required_flag": "是否必须：1=是，0=否",
        "submit_mode": "提交方式（继承自材料类型）",
        "material_status": "材料状态：PENDING/SUBMITTED/APPROVED/REJECTED",
        "submit_time": "提交时间",
        "receive_time": "线下接收时间",
        "receiver_id": "接收人 ID",
        "latest_file_id": "最新文件 ID",
        "reviewer_id": "审核人 ID",
        "review_time": "审核时间",
        "review_comment": "审核意见",
        "version": "乐观锁版本号",
        "remark": "备注",
        "create_time": "创建时间",
        "update_time": "更新时间",
    },
    "file_record": {
        "id": "主键 ID",
        "student_id": "学生 ID",
        "student_material_id": "关联学生材料 ID",
        "uploader_id": "上传人 ID",
        "file_type": "文件类型",
        "original_name": "原始文件名",
        "stored_name": "存储文件名",
        "file_path": "文件存储路径",
        "file_size": "文件大小（字节）",
        "mime_type": "MIME 类型",
        "upload_time": "上传时间",
        "review_status": "审核状态：PENDING/APPROVED/REJECTED",
        "status": "状态：1=有效",
        "remark": "备注",
        "create_time": "创建时间",
        "update_time": "更新时间",
        "deleted": "逻辑删除",
    },
    "material_review": {
        "id": "主键 ID",
        "student_material_id": "关联学生材料 ID",
        "file_id": "关联文件 ID",
        "student_id": "学生 ID",
        "reviewer_id": "审核人 ID",
        "review_status": "审核结果：APPROVED/REJECTED",
        "review_comment": "审核意见",
        "review_time": "审核时间",
        "create_time": "创建时间",
        "update_time": "更新时间",
    },
    "issued_item_type": {
        "id": "主键 ID",
        "item_code": "事项编码（如 STUDENT_NO、CAMPUS_CARD）",
        "item_name": "事项名称",
        "default_required": "默认是否必须：1=是，0=否",
        "need_identifier": "是否需要录入编号：1=是，0=否",
        "description": "描述",
        "sort_order": "排序序号",
        "status": "状态",
        "remark": "备注",
        "create_time": "创建时间",
        "update_time": "更新时间",
        "deleted": "逻辑删除",
    },
    "item_issue_record": {
        "id": "主键 ID",
        "student_id": "学生 ID",
        "item_type_id": "发放事项类型 ID",
        "item_identifier": "事项编号（学号/卡号等）",
        "issue_status": "发放状态：PENDING/ISSUED",
        "issue_time": "发放时间",
        "issuer_id": "发放人 ID",
        "receive_confirm_time": "领取确认时间",
        "version": "乐观锁版本号",
        "remark": "备注",
        "create_time": "创建时间",
        "update_time": "更新时间",
    },
    "checkin_status": {
        "id": "主键 ID",
        "student_id": "学生 ID（唯一）",
        "info_completed": "信息填报完成：0/1",
        "info_completed_time": "信息填报完成时间",
        "material_completed": "材料完成：0/1",
        "material_completed_time": "材料完成时间",
        "material_operator_id": "材料审核操作人",
        "paid": "已缴费：0/1",
        "paid_time": "缴费时间",
        "paid_operator_id": "缴费确认人",
        "registered": "已注册：0/1",
        "registered_time": "注册时间",
        "registered_operator_id": "注册确认人",
        "items_issued": "事项已发放：0/1",
        "items_issued_time": "事项发放完成时间",
        "items_operator_id": "发放操作人",
        "final_checked": "最终报到完成：0/1",
        "final_checked_time": "最终报到时间",
        "final_operator_id": "最终报到操作人",
        "current_step": "当前步骤（NOT_STARTED → FINISHED）",
        "abnormal_flag": "异常标记：0=正常，1=异常",
        "abnormal_reason": "异常原因",
        "remark": "备注",
        "version": "乐观锁版本号",
        "create_time": "创建时间",
        "update_time": "更新时间",
    },
    "operation_log": {
        "id": "主键 ID",
        "operator_id": "操作人 ID",
        "operator_name": "操作人姓名",
        "operator_role": "操作人角色",
        "module": "操作模块",
        "operation_type": "操作类型",
        "operation_desc": "操作描述",
        "target_id": "目标对象 ID",
        "target_type": "目标对象类型",
        "request_method": "请求方法",
        "request_uri": "请求 URI",
        "ip_address": "操作 IP",
        "operation_time": "操作时间",
        "result": "操作结果：SUCCESS/FAILED",
        "error_message": "错误信息",
        "create_time": "创建时间",
    },
}


def parse_mysql_desc():
    """解析 MySQL DESC 输出，返回 {表名: [列信息]}"""
    result = {}
    current_table = None
    columns = []
    with open(MYSQL_DESC_FILE, "r", encoding="utf-8") as f:
        for line in f:
            line = line.rstrip()
            if line.startswith("===== ") and line.endswith(" ====="):
                if current_table and columns:
                    result[current_table] = columns
                current_table = line[6:-6]
                columns = []
            elif current_table and line and not line.startswith("Field\t"):
                parts = line.strip().split("\t")
                if len(parts) >= 5:
                    # 注意：split("\t") 会丢弃尾部空字符串，
                    # 所以 Extra 为空时 parts 只有 5 个元素
                    col = {
                        "field": parts[0],
                        "type": parts[1],
                        "null": parts[2],
                        "key": parts[3],
                        "default": parts[4] if parts[4] != "NULL" else "",
                        "extra": parts[5] if len(parts) > 5 else "",
                    }
                    columns.append(col)
    if current_table and columns:
        result[current_table] = columns
    return result


def parse_init_sql():
    """解析 init.sql，提取每个表的 INSERT 语句"""
    with open(INIT_SQL_PATH, "r", encoding="utf-8") as f:
        content = f.read()

    # 提取每个表的 INSERT 语句
    inserts = {}
    # 一次匹配整个 INSERT 块（可能有多行 VALUES）
    current_table = None
    current_insert = []
    in_insert = False

    for line in content.split("\n"):
        stripped = line.strip()
        # 跳过注释
        if stripped.startswith("--"):
            continue

        insert_match = re.match(r"INSERT INTO (\w+)", stripped)
        if insert_match:
            if current_table and current_insert:
                inserts[current_table] = "\n".join(current_insert)
            current_table = insert_match.group(1)
            current_insert = [line]
            in_insert = True
        elif in_insert:
            if stripped.endswith(";"):
                current_insert.append(line)
                if current_table:
                    inserts[current_table] = "\n".join(current_insert)
                current_table = None
                current_insert = []
                in_insert = False
            elif current_table:
                current_insert.append(line)

    return inserts


def generate_field_table(table_name, columns):
    """生成 DESC 字段结构 Markdown 表格"""
    rows = []
    rows.append("| 字段名 | 类型 | 空 | 键 | 默认值 | 额外 | 说明 |")
    rows.append("|--------|------|----|----|--------|------|------|")
    for col in columns:
        field = col["field"]
        comment = FIELD_COMMENTS.get(table_name, {}).get(field, "")
        default_display = col["default"] if col["default"] else "NULL"
        if col["default"] == "CURRENT_TIMESTAMP":
            default_display = "CURRENT_TIMESTAMP"
        elif col["default"] == "":
            default_display = "NULL"
        rows.append(
            f"| {field} | {col['type']} | {col['null']} | {col['key']} "
            f"| {default_display} | {col['extra']} | {comment} |"
        )
    return "\n".join(rows)


def escape_sql_for_md(sql_text):
    """将 SQL 文本放入 Markdown 代码块"""
    return f"```sql\n{sql_text}\n```"


def format_insert_for_display(insert_text):
    """美化 INSERT 语句显示"""
    if not insert_text:
        return "（无演示数据）"
    return insert_text


def generate_document(desc_data, insert_data):
    """生成完整的 Markdown 文档"""
    lines = []
    lines.append("# 数据库表结构与数据")
    lines.append("")
    lines.append("## 项目概述")
    lines.append("")
    lines.append("本文档展示了新生报到管理系统（freshman_checkin）的全部 20 张数据库表，")
    lines.append("包含每张表的字段结构（DESC）、建表语句（CREATE TABLE）以及演示数据（INSERT）。")
    lines.append("")
    lines.append("## 目录")
    lines.append("")
    lines.append("| 序号 | 表名 | 说明 |")
    lines.append("|------|------|------|")
    for i, tname in enumerate(TABLE_ORDER, 1):
        cn_name = TABLE_CN_NAMES.get(tname, tname)
        lines.append(f"| {i} | {tname} | {cn_name} |")
    lines.append("")

    for idx, tname in enumerate(TABLE_ORDER, 1):
        cn_name = TABLE_CN_NAMES.get(tname, tname)
        lines.append(f"---")
        lines.append("")
        lines.append(f"## 表 {idx}：{tname}（{cn_name}）")
        lines.append("")

        # 1. DESC 字段结构
        lines.append("### 字段结构")
        lines.append("")
        if tname in desc_data:
            lines.append(generate_field_table(tname, desc_data[tname]))
        else:
            lines.append("（无 DESC 数据）")
        lines.append("")

        # 2. CREATE TABLE
        lines.append("### 建表语句")
        lines.append("")
        # 从 init.sql 中提取 CREATE TABLE
        create_sql = extract_create_table(tname)
        lines.append(escape_sql_for_md(create_sql))
        lines.append("")

        # 3. INSERT 数据
        lines.append("### 表数据")
        lines.append("")
        insert_text = insert_data.get(tname, "")
        if insert_text:
            lines.append(escape_sql_for_md(insert_text))
        else:
            lines.append("（无演示数据）")
        lines.append("")

    # 追加并发控制示例
    lines.append("---")
    lines.append("")
    lines.append("## 附：并发控制示例")
    lines.append("")
    lines.append("以下是项目中使用的乐观锁条件更新示例 SQL：")
    lines.append("")
    lines.append("### 1. 最终报到（finalCheckin）")
    lines.append("")
    lines.append(escape_sql_for_md("""\
UPDATE checkin_status
SET final_checked = 1,
    final_checked_time = NOW(),
    final_operator_id = ?,
    current_step = 'FINISHED',
    version = version + 1,
    update_time = NOW()
WHERE student_id = ?
  AND info_completed = 1
  AND material_completed = 1
  AND paid = 1
  AND registered = 1
  AND items_issued = 1
  AND final_checked = 0
  AND version = ?;"""))
    lines.append("")
    lines.append("### 2. 发放事项（issueItem）")
    lines.append("")
    lines.append(escape_sql_for_md("""\
UPDATE item_issue_record
SET issue_status = 'ISSUED',
    item_identifier = ?,
    issue_time = NOW(),
    issuer_id = ?,
    receive_confirm_time = NOW(),
    version = version + 1,
    update_time = NOW()
WHERE id = ?
  AND issue_status = 'PENDING'
  AND version = ?;"""))
    lines.append("")
    lines.append("### 3. 材料核验（reviewMaterial）")
    lines.append("")
    lines.append(escape_sql_for_md("""\
UPDATE student_material
SET material_status = ?,
    reviewer_id = ?,
    review_time = NOW(),
    review_comment = ?,
    version = version + 1,
    update_time = NOW()
WHERE id = ?
  AND material_status IN ('SUBMITTED', 'PENDING')
  AND version = ?;"""))

    return "\n".join(lines)


def extract_create_table(target_table):
    """从 init.sql 中提取指定表的 CREATE TABLE 语句"""
    with open(INIT_SQL_PATH, "r", encoding="utf-8") as f:
        content = f.read()

    pattern = r"CREATE TABLE " + re.escape(target_table) + r"\s+\(.*?\) ENGINE=InnoDB[^;]*;"
    match = re.search(pattern, content, re.DOTALL)
    if match:
        return match.group(0)
    return f"-- CREATE TABLE {target_table} not found in init.sql"


def main():
    os.makedirs(OUTPUT_DIR, exist_ok=True)

    print("📖 解析 MySQL DESC 输出...")
    desc_data = parse_mysql_desc()
    print(f"   找到 {len(desc_data)} 个表的 DESC 信息")

    print("📖 解析 init.sql 中的 INSERT 语句...")
    insert_data = parse_init_sql()
    print(f"   找到 {len(insert_data)} 个表的 INSERT 数据")

    print("📝 生成 Markdown 文档...")
    doc = generate_document(desc_data, insert_data)

    output_path = os.path.join(OUTPUT_DIR, "数据库表结构与数据.md")
    with open(output_path, "w", encoding="utf-8") as f:
        f.write(doc)
    print(f"✅ 文档已生成：{output_path}")

    # 统计表数量
    table_count = doc.count("## 表 ")
    print(f"   文档包含 {table_count} 个数据库表的完整信息")


if __name__ == "__main__":
    main()
