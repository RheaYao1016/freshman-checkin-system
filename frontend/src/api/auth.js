/**
 * 认证相关 API。
 * login: 登录(username/admissionNo/studentNo三种方式)
 * activate: 新生账号激活
 * getMe: 获取当前登录用户信息
 */
import request from './request';

export function login(data) {
  return request.post('/auth/login', data);
}

export function activate(data) {
  return request.post('/auth/activate', data);
}

export function getMe() {
  return request.get('/auth/me');
}
