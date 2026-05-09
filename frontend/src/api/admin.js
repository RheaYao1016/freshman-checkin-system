/**
 * 管理员端 API。
 * 包括：学生管理、材料核验、发放事项、报到处理、统计、
 * 导入导出、基础数据、用户管理、操作日志。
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

export function getStudents(params) {
  return request.get('/admin/students', { params: normalizeParams(params) });
}

export function getStudentDetail(id) {
  return request.get(`/admin/students/${id}`);
}

export function createStudent(data) {
  return request.post('/admin/students', data);
}

export function updateStudent(id, data) {
  return request.put(`/admin/students/${id}`, data);
}

export function enableStudent(id) {
  return request.put(`/admin/students/${id}/enable`);
}

export function disableStudent(id) {
  return request.put(`/admin/students/${id}/disable`);
}

export function getStudentMaterials(id) {
  return request.get(`/admin/students/${id}/materials`);
}

export function downloadAdminFile(fileId) {
  return downloadRequest(`/admin/files/${fileId}/download`, {}, createActionRequestMeta('下载'));
}

export function reviewMaterial(studentMaterialId, data) {
  return request.put(`/admin/materials/${studentMaterialId}/review`, data, {
    meta: createActionRequestMeta('核验'),
  });
}

export function restoreMaterial(studentMaterialId) {
  return request.put(`/admin/materials/${studentMaterialId}/restore`, null, {
    meta: createActionRequestMeta('恢复待核验'),
  });
}

export function getStudentIssuedItems(id) {
  return request.get(`/admin/students/${id}/issued-items`);
}

export function issueItem(issueRecordId, data) {
  return request.put(`/admin/issued-items/${issueRecordId}/issue`, data, {
    meta: createActionRequestMeta('发放'),
  });
}

export function confirmPay(studentId) {
  return request.put(`/admin/checkin/${studentId}/pay`, null, {
    meta: createActionRequestMeta('确认缴费'),
  });
}

export function confirmRegister(studentId) {
  return request.put(`/admin/checkin/${studentId}/register`, null, {
    meta: createActionRequestMeta('确认注册'),
  });
}

export function finalCheckin(studentId, data) {
  return request.put(`/admin/checkin/${studentId}/final`, data, {
    meta: createActionRequestMeta('最终报到'),
  });
}

export function exportStudents(params) {
  return downloadRequest('/admin/export/students', normalizeParams(params));
}

export function downloadStudentTemplate() {
  return downloadRequest('/admin/export/students/template');
}

export function downloadStudentSample(type = 'sample') {
  return downloadRequest('/admin/export/students/sample', { type });
}

export function exportCheckin(params) {
  return downloadRequest('/admin/export/checkin', normalizeParams(params));
}

export function exportMaterials(params) {
  return downloadRequest('/admin/export/materials', normalizeParams(params));
}

export function exportIssuedItems(params) {
  return downloadRequest('/admin/export/issued-items', normalizeParams(params));
}

export function exportOperationLogs(params) {
  return downloadRequest('/admin/export/logs', normalizeParams(params));
}

export function importStudents(file) {
  const formData = new FormData();
  formData.append('file', file);
  return request.post('/admin/import/students', formData);
}

export function rebuildIdentifiers() {
  return request.post('/admin/students/rebuild-identifiers');
}

export function getImportBatches(params) {
  return request.get('/admin/import/batches', { params: normalizeParams(params) });
}

export function getImportErrors(batchId) {
  return request.get(`/admin/import/batches/${batchId}/errors`);
}

export function getOperationLogs(params) {
  return request.get('/admin/logs', { params: normalizeParams(params) });
}

export function getBaseOptions() {
  return request.get('/admin/base/options');
}

export function getColleges(params) {
  return request.get('/admin/base/colleges', { params: normalizeParams(params) });
}

export function createCollege(data) {
  return request.post('/admin/base/colleges', data);
}

export function updateCollege(id, data) {
  return request.put(`/admin/base/colleges/${id}`, data);
}

export function getMajors(params) {
  return request.get('/admin/base/majors', { params: normalizeParams(params) });
}

export function createMajor(data) {
  return request.post('/admin/base/majors', data);
}

export function updateMajor(id, data) {
  return request.put(`/admin/base/majors/${id}`, data);
}

export function getClasses(params) {
  return request.get('/admin/base/classes', { params: normalizeParams(params) });
}

export function createClass(data) {
  return request.post('/admin/base/classes', data);
}

export function updateClass(id, data) {
  return request.put(`/admin/base/classes/${id}`, data);
}

export function getDormRooms(params) {
  return request.get('/admin/base/dorm-rooms', { params: normalizeParams(params) });
}

export function createDormRoom(data) {
  return request.post('/admin/base/dorm-rooms', data);
}

export function updateDormRoom(id, data) {
  return request.put(`/admin/base/dorm-rooms/${id}`, data);
}

export function getMaterialTypes(params) {
  return request.get('/admin/base/material-types', { params: normalizeParams(params) });
}

export function createMaterialType(data) {
  return request.post('/admin/base/material-types', data);
}

export function updateMaterialType(id, data) {
  return request.put(`/admin/base/material-types/${id}`, data);
}

export function getIssuedItemTypes(params) {
  return request.get('/admin/base/issued-item-types', { params: normalizeParams(params) });
}

export function createIssuedItemType(data) {
  return request.post('/admin/base/issued-item-types', data);
}

export function updateIssuedItemType(id, data) {
  return request.put(`/admin/base/issued-item-types/${id}`, data);
}

export function getUsers(params) {
  return request.get('/admin/users', { params: normalizeParams(params) });
}

export function createUser(data) {
  return request.post('/admin/users', data);
}

export function updateUser(id, data) {
  return request.put(`/admin/users/${id}`, data);
}

export function enableUser(id) {
  return request.put(`/admin/users/${id}/enable`);
}

export function disableUser(id) {
  return request.put(`/admin/users/${id}/disable`);
}

export function resetUserPassword(id) {
  return request.put(`/admin/users/${id}/reset-password`);
}
