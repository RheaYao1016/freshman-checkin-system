import { ElMessage } from 'element-plus';

function isNil(value) {
  return value === null || value === undefined;
}

function isBlankString(value) {
  return typeof value === 'string' && value.trim().length === 0;
}

export function ensureActionId(value, actionLabel, idLabel = 'ID') {
  if (isNil(value) || isBlankString(value)) {
    ElMessage.error(`${actionLabel}失败：缺少有效的${idLabel}，已阻止请求。请刷新页面后重试。`);
    return false;
  }
  return true;
}

export function createActionRequestMeta(actionLabel, options = {}) {
  return {
    actionLabel,
    stayOnForbidden: true,
    notFoundMessage: `${actionLabel}失败：未命中接口或记录不存在。请确认当前运行的是本仓库最新后端，并已重启 8080 服务。`,
    forbiddenMessage: `${actionLabel}失败：当前账号没有权限执行该操作，或该学生不在你的班级范围内。`,
    ...options,
  };
}
