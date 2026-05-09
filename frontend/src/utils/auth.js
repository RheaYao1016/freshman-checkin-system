/**
 * 认证工具。
 * localStorage 中 token 和用户信息的读写、登录状态判断、角色路由映射。
 */
const TOKEN_KEY = 'freshman_checkin_token';
const USER_KEY = 'freshman_checkin_user';

export function getToken() {
  return localStorage.getItem(TOKEN_KEY) || '';
}

export function setToken(token) {
  localStorage.setItem(TOKEN_KEY, token || '');
}

export function clearToken() {
  localStorage.removeItem(TOKEN_KEY);
}

export function getUserInfo() {
  const raw = localStorage.getItem(USER_KEY);

  if (!raw) {
    return {};
  }

  try {
    return JSON.parse(raw);
  } catch {
    localStorage.removeItem(USER_KEY);
    return {};
  }
}

export function setUserInfo(userInfo) {
  localStorage.setItem(USER_KEY, JSON.stringify(userInfo || {}));
}

export function getRole() {
  return getUserInfo().role || '';
}

export function getUsername() {
  return getUserInfo().username || '';
}

export function getRealName() {
  return getUserInfo().realName || '';
}

export function getUserId() {
  return getUserInfo().userId || null;
}

// KEYWORD: setAuthInfo login成功存入token和用户信息到localStorage
export function setAuthInfo(payload) {
  setToken(payload?.token || '');
  setUserInfo({
    userId: payload?.userId ?? null,
    username: payload?.username || '',
    realName: payload?.realName || '',
    role: payload?.role || '',
  });
}

export function clearAuthInfo() {
  clearToken();
  localStorage.removeItem(USER_KEY);
}

export function isLoggedIn() {
  return Boolean(getToken());
}

// KEYWORD: getHomeRouteByRole 角色首页路由映射 ADMIN->/admin/dashboard STUDENT->/student/dashboard
export function getHomeRouteByRole(role) {
  if (role === 'ADMIN') {
    return '/admin/dashboard';
  }
  if (role === 'COUNSELOR') {
    return '/counselor/dashboard';
  }
  if (role === 'STUDENT') {
    return '/student/dashboard';
  }
  return '/login';
}
