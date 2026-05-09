/**
 * 状态枚举映射工具。
 * 提供所有状态(材料/发放/报到步骤/操作日志等)的中文文字和 Element Plus 类型的映射。
 */
export const BOOLEAN_STATUS = {
  1: { text: '已完成', type: 'success' },
  0: { text: '未完成', type: 'warning' },
};

export const MATERIAL_STATUS = {
  PENDING: { text: '待提交', type: 'warning' },
  SUBMITTED: { text: '待核验', type: 'primary' },
  APPROVED: { text: '已通过', type: 'success' },
  REJECTED: { text: '已驳回', type: 'danger' },
};

export const STUDENT_STATUS = {
  ADMITTED: { text: '未报到', type: 'warning' },
  CHECKED_IN: { text: '已报到在读', type: 'success' },
  SUSPENDED: { text: '休学', type: 'info' },
  LEFT: { text: '退学', type: 'danger' },
};

export const ISSUE_STATUS = {
  PENDING: { text: '待发放', type: 'warning' },
  ISSUED: { text: '已发放', type: 'success' },
};

export const CHECKIN_STEP = {
  NOT_STARTED: { text: '未开始', type: 'info' },
  INFO_COMPLETED: { text: '信息已填报', type: 'primary' },
  MATERIAL_COMPLETED: { text: '材料已完成', type: 'success' },
  PAID: { text: '已缴费', type: 'success' },
  REGISTERED: { text: '已注册', type: 'success' },
  ITEMS_ISSUED: { text: '事项已发放', type: 'success' },
  FINISHED: { text: '最终报到完成', type: 'success' },
  ABNORMAL: { text: '异常', type: 'danger' },
};

export const OPERATOR_ROLE_META = {
  ADMIN: { text: '管理员', type: 'primary' },
  COUNSELOR: { text: '辅导员', type: 'success' },
  STUDENT: { text: '学生', type: 'info' },
};

export const OPERATION_MODULE_META = {
  STUDENT: { text: '新生管理', type: 'primary' },
  STUDENT_PROFILE: { text: '学生资料', type: 'info' },
  COUNSELOR_STUDENT: { text: '辅导员学生', type: 'success' },
  MATERIAL_REVIEW: { text: '材料核验', type: 'warning' },
  MATERIAL_FILE: { text: '材料文件', type: 'info' },
  ITEM_ISSUE: { text: '发放事项', type: 'primary' },
  CHECKIN: { text: '报到处理', type: 'success' },
  IMPORT: { text: '导入导出', type: 'danger' },
};

export const OPERATION_TYPE_META = {
  CREATE_STUDENT: { text: '新增学生', type: 'success' },
  UPDATE_STUDENT: { text: '编辑学生', type: 'warning' },
  ENABLE_STUDENT: { text: '启用学生', type: 'success' },
  DISABLE_STUDENT: { text: '禁用学生', type: 'danger' },
  IMPORT_STUDENT: { text: '导入学生', type: 'danger' },
  REVIEW_APPROVED: { text: '材料通过', type: 'success' },
  DISABLE_USER: { text: '禁用账号', type: 'danger' },
  REVIEW_REJECT: { text: '材料驳回', type: 'warning' },
  RESTORE_MATERIAL: { text: '恢复待核验', type: 'info' },
  ISSUE_ITEM: { text: '发放事项', type: 'primary' },
  CONFIRM_PAY: { text: '确认缴费', type: 'success' },
  CONFIRM_REGISTER: { text: '确认注册', type: 'success' },
  FINAL_CHECKIN: { text: '最终报到', type: 'success' },
  UPDATE_PROFILE: { text: '学生更新资料', type: 'info' },
  UPDATE_STUDENT_PROFILE: { text: '辅导员编辑学生资料', type: 'warning' },
  UPLOAD_FILE: { text: '上传材料文件', type: 'primary' },
  OFFLINE_SUBMIT: { text: '线下提交材料', type: 'warning' },
  SUBMIT_PAYMENT_PROOF: { text: '提交缴费凭证', type: 'primary' },
  WITHDRAW_PAYMENT_PROOF: { text: '撤回缴费凭证', type: 'warning' },
  RESET_PASSWORD: { text: '重置密码', type: 'danger' },
};

export const OPERATION_RESULT_META = {
  SUCCESS: { text: '成功', type: 'success' },
  FAIL: { text: '失败', type: 'danger' },
};

export function getStatusMeta(value, category = 'boolean') {
  const maps = {
    boolean: BOOLEAN_STATUS,
    material: MATERIAL_STATUS,
    issue: ISSUE_STATUS,
    step: CHECKIN_STEP,
    student: STUDENT_STATUS,
  };

  const normalized = category === 'boolean' ? Number(value ?? 0) : value;
  return maps[category]?.[normalized] || { text: value ?? '--', type: 'info' };
}

export function yesNo(value) {
  return Number(value) === 1 ? '是' : '否';
}

export function formatDateTime(value) {
  if (!value) {
    return '--';
  }
  return String(value).replace('T', ' ').slice(0, 19);
}

export function getOperatorRoleMeta(value) {
  return OPERATOR_ROLE_META[value] || { text: value || '--', type: 'info' };
}

export function getOperationModuleMeta(value) {
  return OPERATION_MODULE_META[value] || { text: value || '--', type: 'info' };
}

export function getOperationTypeMeta(value) {
  return OPERATION_TYPE_META[value] || { text: value || '--', type: 'info' };
}

export function getOperationResultMeta(value) {
  return OPERATION_RESULT_META[value] || { text: value || '--', type: 'info' };
}

export function getStudentStatusMeta(value) {
  return STUDENT_STATUS[value] || { text: value || '--', type: 'info' };
}

export function getMaterialDisplayMeta(row = {}) {
  if (row.materialStatus === 'APPROVED' && Number(row.progressValid) !== 1 && row.progressBlockReason) {
    return { text: '文件缺失/材料异常', type: 'danger' };
  }
  if (row.materialStatus === 'APPROVED') {
    return MATERIAL_STATUS.APPROVED;
  }
  if (row.materialStatus === 'REJECTED') {
    return MATERIAL_STATUS.REJECTED;
  }
  if (row.materialStatus === 'SUBMITTED') {
    if (['ONSITE', 'BOTH'].includes(row.submitMode) && !row.latestFileId) {
      return { text: '已线下提交/待审核', type: 'primary' };
    }
    return { text: '已提交/待审核', type: 'primary' };
  }
  return MATERIAL_STATUS.PENDING;
}

export function getMaterialFileText(row = {}) {
  const missingFile = row.materialStatus === 'APPROVED' && Number(row.progressValid) !== 1 && row.progressBlockReason;
  if (row.submitMode === 'ONSITE') {
    return row.materialStatus === 'PENDING' ? '未提交' : '已线下提交，无附件';
  }
  if (missingFile) {
    return '文件缺失，请重新上传';
  }
  if (row.fileName) {
    return row.fileName;
  }
  if (['ONSITE', 'BOTH'].includes(row.submitMode) && ['SUBMITTED', 'APPROVED', 'REJECTED'].includes(row.materialStatus)) {
    return '已线下提交，无附件';
  }
  if (row.submitMode === 'ONLINE') {
    return '需要上传文件';
  }
  return '--';
}

export const CHECKIN_FLOW = [
  { key: 'infoCompleted', label: '信息填报', timeKey: 'infoCompletedTime' },
  { key: 'materialCompleted', label: '材料核验', timeKey: 'materialCompletedTime' },
  { key: 'paid', label: '缴费确认', timeKey: 'paidTime' },
  { key: 'registered', label: '注册确认', timeKey: 'registeredTime' },
  { key: 'itemsIssued', label: '发放事项', timeKey: 'itemsIssuedTime' },
  { key: 'finalChecked', label: '最终报到', timeKey: 'finalCheckedTime' },
];

export function buildCheckinSteps(checkin = {}) {
  const firstPendingIndex = CHECKIN_FLOW.findIndex((item) => Number(checkin[item.key]) !== 1);

  return CHECKIN_FLOW.map((item, index) => ({
    ...item,
    done: Number(checkin[item.key]) === 1,
    state:
      Number(checkin[item.key]) === 1
        ? 'done'
        : firstPendingIndex === index
          ? 'active'
          : 'todo',
    hint:
      Number(checkin[item.key]) === 1
        ? formatDateTime(checkin[item.timeKey])
        : firstPendingIndex === index
          ? '当前待处理'
          : '待完成',
  }));
}
