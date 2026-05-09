/**
 * 辅导员端 API。
 * 包括：班级学生列表、学生详情、材料核验、缴费注册确认、统计、导出。
 */
import request, { downloadRequest } from './request';
import { createActionRequestMeta } from '../utils/actionGuard';

function normalizeParams(params) {
  if (!params || typeof params !== 'object') {
    return params;
  }
  return Object.fromEntries(Object.entries(params).map(([key, value]) => {
    if (typeof value !== 'string') {
      return [key, value];
    }
    const trimmed = value.trim();
    const normalized = key === 'keyword' ? trimmed.replace(/\s+/g, '') : trimmed;
    return [key, normalized === '' ? undefined : normalized];
  }));
}

export function getClasses() {
  return request.get('/counselor/classes');
}

export function getStudents(params) {
  return request.get('/counselor/students', { params: normalizeParams(params) });
}

export function exportStudents(params) {
  return downloadRequest('/counselor/export/students', normalizeParams(params));
}

export function getStudentDetail(id) {
  return request.get(`/counselor/students/${id}`);
}

export function getStudentIssuedItems(id) {
  return request.get(`/counselor/students/${id}/issued-items`);
}

export function updateStudentProfile(id, data) {
  return request.put(`/counselor/students/${id}/profile`, data, {
    meta: createActionRequestMeta('保存更新'),
  });
}

export function getStatistics() {
  return request.get('/counselor/statistics');
}

export function reviewMaterial(studentMaterialId, data) {
  return request.put(`/counselor/materials/${studentMaterialId}/review`, data, {
    meta: createActionRequestMeta('核验'),
  });
}

export function restoreMaterial(studentMaterialId) {
  return request.put(`/counselor/materials/${studentMaterialId}/restore`, null, {
    meta: createActionRequestMeta('恢复待核验'),
  });
}

export function confirmPay(studentId) {
  return request.put(`/counselor/checkin/${studentId}/pay`, null, {
    meta: createActionRequestMeta('确认缴费'),
  });
}

export function confirmRegister(studentId) {
  return request.put(`/counselor/checkin/${studentId}/register`, null, {
    meta: createActionRequestMeta('确认注册'),
  });
}

export function finalCheckin(studentId, data) {
  return request.put(`/counselor/checkin/${studentId}/final`, data, {
    meta: createActionRequestMeta('最终报到'),
  });
}

export function issueItem(issueRecordId, data) {
  return request.put(`/counselor/issued-items/${issueRecordId}/issue`, data, {
    meta: createActionRequestMeta('发放'),
  });
}

export function downloadCounselorFile(fileId) {
  return downloadRequest(`/counselor/files/${fileId}/download`, {}, createActionRequestMeta('下载'));
}
