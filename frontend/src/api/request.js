/**
 * Axios HTTP 请求封装。
 * 配置 baseURL=/api、请求拦截器(注入 JWT)、响应拦截器(统一处理结果和错误)、
 * 文件下载(downloadRequest以blob接收，处理content-disposition和错误blob)。
 */
import axios from 'axios';
import { ElMessage } from 'element-plus';
import router from '../router';
import { clearAuthInfo, getHomeRouteByRole, getRole, getToken } from '../utils/auth';

const request = axios.create({
  baseURL: '/api',
  timeout: 15000,
});

// KEYWORD: 请求拦截器 Authorization Bearer token注入 localStorage读取
// 请求拦截器：从 localStorage 读取 token，注入 Authorization 头
request.interceptors.request.use((config) => {
  const token = getToken();

  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }

  return config;
});

// KEYWORD: 响应拦截器 code判断 401跳转登录 403跳转首页 200返回data
// 响应拦截器：code===200 返回 data；401 清除登录态跳转登录；403/404 支持动作级提示；其他弹错误提示
request.interceptors.response.use(
  (response) => {
    const payload = response.data;
    const meta = response.config?.meta || {};

    if (!payload || typeof payload.code !== 'number') {
      ElMessage.error('后端返回格式异常');
      return Promise.reject(new Error('Invalid response format'));
    }

    if (payload.code === 200) {
      return payload.data;
    }

    if (payload.code === 401) {
      clearAuthInfo();
      ElMessage.error(payload.message || '登录已失效，请重新登录');
      router.push('/login');
      return Promise.reject(new Error(payload.message || 'Unauthorized'));
    }

    if (payload.code === 403) {
      ElMessage.error(resolveActionErrorMessage(403, meta, payload.message));
      if (!meta.stayOnForbidden) {
        router.push(getHomeRouteByRole(getRole()));
      }
      return Promise.reject(new Error(payload.message || 'Forbidden'));
    }

    if (payload.code === 404) {
      ElMessage.error(resolveActionErrorMessage(404, meta, payload.message));
      return Promise.reject(new Error(payload.message || 'Not Found'));
    }

    ElMessage.error(payload.message || '请求失败');
    return Promise.reject(new Error(payload.message || 'Request failed'));
  },
  (error) => {
    const status = error?.response?.status;
    const meta = error?.config?.meta || {};

    if (status === 401) {
      clearAuthInfo();
      ElMessage.error('登录已失效，请重新登录');
      router.push('/login');
    } else if (status === 403) {
      ElMessage.error(resolveActionErrorMessage(403, meta, '无权限访问该资源'));
      if (!meta.stayOnForbidden) {
        router.push(getHomeRouteByRole(getRole()));
      }
    } else if (status === 404) {
      ElMessage.error(resolveActionErrorMessage(404, meta, '请求资源不存在'));
    } else if (error.code === 'ECONNABORTED') {
      ElMessage.error('请求超时，请稍后重试');
    } else {
      ElMessage.error(error?.message || '网络异常，请检查后端服务');
    }

    return Promise.reject(error);
  },
);

export async function downloadRequest(url, params = {}, meta = {}) {
  try {
    const response = await axios.get(`/api${url}`, {
      params,
      responseType: 'blob',
      timeout: 30000,
      meta,
      headers: {
        Authorization: getToken() ? `Bearer ${getToken()}` : '',
      },
    });

    const payload = await tryParseBlobJson(response.data);
    if (payload?.code && payload.code !== 200) {
      handleDownloadErrorPayload(payload, meta);
      throw new Error(payload.message || '下载失败');
    }

    const blob = response.data instanceof Blob
      ? response.data
      : new Blob([response.data], { type: response.data?.type || 'application/octet-stream' });
    const fileName = resolveDownloadFileName(url, response.headers, blob.type);
    const objectUrl = window.URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = objectUrl;
    link.download = fileName;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    window.URL.revokeObjectURL(objectUrl);
  } catch (error) {
    const payload = await tryParseBlobJson(error?.response?.data);
    if (payload?.message) {
      handleDownloadErrorPayload(payload, meta);
      throw new Error(payload.message);
    }

    const status = error?.response?.status;
    if (status === 401) {
      clearAuthInfo();
      ElMessage.error('登录已失效，请重新登录');
      router.push('/login');
    } else if (status === 403) {
      ElMessage.error(resolveActionErrorMessage(403, meta, '无权限下载该资源'));
    } else if (status === 404) {
      ElMessage.error(resolveActionErrorMessage(404, meta, '下载资源不存在'));
    } else if (error.code === 'ECONNABORTED') {
      ElMessage.error('下载超时，请稍后重试');
    } else if (!error?.message?.includes('下载失败')) {
      ElMessage.error(error?.message || '下载失败，请稍后重试');
    }
    throw error;
  }
}

async function tryParseBlobJson(blob) {
  if (!(blob instanceof Blob)) {
    return null;
  }
  if (!blob.type?.includes('json')) {
    return null;
  }
  try {
    return JSON.parse(await blob.text());
  } catch {
    return null;
  }
}

function handleDownloadErrorPayload(payload, meta = {}) {
  if (payload.code === 401) {
    clearAuthInfo();
    ElMessage.error(payload.message || '登录已失效，请重新登录');
    router.push('/login');
    return;
  }
  if (payload.code === 403) {
    ElMessage.error(resolveActionErrorMessage(403, meta, payload.message || '无权限访问该资源'));
    return;
  }
  if (payload.code === 404) {
    ElMessage.error(resolveActionErrorMessage(404, meta, payload.message || '下载资源不存在'));
    return;
  }
  ElMessage.error(payload.message || '下载失败');
}

function resolveActionErrorMessage(status, meta, fallbackMessage) {
  if (status === 404) {
    return meta.notFoundMessage || fallbackMessage || '请求资源不存在';
  }
  if (status === 403) {
    return meta.forbiddenMessage || fallbackMessage || '无权限访问该资源';
  }
  return fallbackMessage || '请求失败';
}

function resolveDownloadFileName(url, headers, mimeType) {
  const disposition = headers['content-disposition'] || '';
  const matched = disposition.match(/filename\*=UTF-8''([^;]+)/i);
  const fallback = disposition.match(/filename="?([^"]+)"?/i);
  const headerName = matched?.[1] || fallback?.[1];
  if (headerName) {
    return decodeURIComponent(headerName);
  }

  if (url.includes('/export/students/template')) {
    return 'students-template.csv';
  }
  if (url.includes('/export/students/sample')) {
    const [, query = ''] = url.split('?');
    const type = new URLSearchParams(query).get('type') || 'sample';
    return {
      dynamic: 'freshman_import_动态示例.csv',
      sample: 'freshman_import_sample.csv',
      mixed: 'freshman_import_混合专业班级_示例.csv',
      duplicate: 'freshman_import_重复数据演示.csv',
      se2601: 'freshman_import_软件工程2601班_示例.csv',
      cs2601: 'freshman_import_计算机科学与技术2601班_示例.csv',
      acc2601: 'freshman_import_会计学2601班_示例.csv',
    }[type] || 'freshman_import_sample.csv';
  }
  if (url.includes('/counselor/export/students')) {
    return 'counselor_students_filtered.csv';
  }
  if (url.includes('/export/students')) {
    return 'students_filtered.csv';
  }
  if (url.includes('/export/logs')) {
    return 'operation_logs_filtered.csv';
  }
  if (url.includes('/export/checkin')) {
    return 'checkin_process_filtered.csv';
  }
  if (url.includes('/export/materials')) {
    return 'material_review_filtered.csv';
  }
  if (url.includes('/export/issued-items')) {
    return 'issued_items_filtered.csv';
  }
  const extension = inferExtension(mimeType);
  return extension ? `download.${extension}` : 'download';
}

function inferExtension(mimeType) {
  return {
    'application/pdf': 'pdf',
    'image/jpeg': 'jpg',
    'image/png': 'png',
    'text/csv': 'csv',
    'application/csv': 'csv',
    'application/vnd.ms-excel': 'csv',
  }[mimeType] || '';
}

export default request;
