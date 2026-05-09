/**
 * 学生端 API。
 * 包括：个人资料、报到进度、材料上传/下载、线下提交、发放事项查询。
 */
import request, { downloadRequest } from './request';

function trimText(value) {
  return typeof value === 'string' ? value.trim() : value;
}

export function getProfile() {
  return request.get('/student/profile');
}

export function updateProfile(data) {
  return request.put('/student/profile', data);
}

export function getAssignment() {
  return request.get('/student/assignment');
}

export function getCheckin() {
  return request.get('/student/checkin');
}

export function getPayment() {
  return request.get('/student/payment');
}

export function submitPayment(file, note) {
  const formData = new FormData();
  formData.append('file', file);
  if (trimText(note)) {
    formData.append('note', trimText(note));
  }
  return request.post('/student/payment/submit', formData);
}

export function withdrawPayment() {
  return request.put('/student/payment/withdraw');
}

export function getMaterials() {
  return request.get('/student/materials');
}

export function uploadMaterial(studentMaterialId, file) {
  const formData = new FormData();
  formData.append('file', file);
  return request.post(`/student/materials/${studentMaterialId}/upload`, formData);
}

export function offlineSubmitMaterial(studentMaterialId) {
  return request.put(`/student/materials/${studentMaterialId}/offline-submit`);
}

export function withdrawMaterial(studentMaterialId) {
  return request.put(`/student/materials/${studentMaterialId}/withdraw`);
}

export function downloadMyFile(fileId) {
  return downloadRequest(`/student/files/${fileId}/download`);
}

export function getIssuedItems() {
  return request.get('/student/issued-items');
}
