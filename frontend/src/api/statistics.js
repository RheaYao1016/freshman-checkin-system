/**
 * 统计相关 API。
 * 管理员端概览统计、学院统计、材料统计、发放统计、异常学生查询。
 */
import request from './request';

export function getAdminOverview() {
  return request.get('/admin/statistics');
}

export function getCollegeStatistics() {
  return request.get('/admin/statistics/college');
}

export function getMaterialStatistics() {
  return request.get('/admin/statistics/materials');
}

export function getIssuedItemStatistics() {
  return request.get('/admin/statistics/issued-items');
}

export function getAbnormalStudents() {
  return request.get('/admin/statistics/abnormal');
}
