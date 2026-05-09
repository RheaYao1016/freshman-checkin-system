/**
 * 前端路由配置。路由按角色(STUDENT/COUNSELOR/ADMIN)分模块组织。
 * 路由守卫(beforeEach)逻辑：1) 已登录用户访问登录页跳转首页；
 * 2) 未登录用户访问需认证页面跳转登录页；3) 角色不匹配跳转角色首页。
 */
import { createRouter, createWebHistory } from 'vue-router';
import { ElMessage } from 'element-plus';
import Login from '../views/auth/Login.vue';
import Activate from '../views/auth/Activate.vue';
import StudentDashboard from '../views/student/Dashboard.vue';
import StudentProfile from '../views/student/Profile.vue';
import StudentCheckinStatus from '../views/student/CheckinStatus.vue';
import StudentMaterials from '../views/student/Materials.vue';
import StudentIssuedItems from '../views/student/IssuedItems.vue';
import CounselorDashboard from '../views/counselor/Dashboard.vue';
import CounselorStudents from '../views/counselor/Students.vue';
import CounselorStudentDetail from '../views/counselor/StudentDetail.vue';
import CounselorIssuedItems from '../views/counselor/IssuedItems.vue';
import CounselorStatistics from '../views/counselor/Statistics.vue';
import AdminDashboard from '../views/admin/Dashboard.vue';
import AdminStudents from '../views/admin/Students.vue';
import AdminStudentDetail from '../views/admin/StudentDetail.vue';
import AdminMaterialsReview from '../views/admin/MaterialsReview.vue';
import AdminIssuedItems from '../views/admin/IssuedItems.vue';
import AdminCheckinProcess from '../views/admin/CheckinProcess.vue';
import AdminStatistics from '../views/admin/Statistics.vue';
import AdminImportExport from '../views/admin/ImportExport.vue';
import AdminBaseData from '../views/admin/BaseData.vue';
import AdminUsers from '../views/admin/Users.vue';
import AdminOperationLogs from '../views/admin/OperationLogs.vue';
import { clearAuthInfo, getHomeRouteByRole, getRole, isLoggedIn } from '../utils/auth';

const routes = [
  {
    path: '/',
    redirect: () => (isLoggedIn() ? getHomeRouteByRole(getRole()) : '/login'),
  },
  {
    // 认证路由（登录/激活）
    path: '/login',
    name: 'login',
    component: Login,
    meta: {
      title: '登录',
    },
  },
  {
    path: '/activate',
    name: 'activate',
    component: Activate,
    meta: {
      title: '新生账号激活',
    },
  },
  {
    // 学生端路由
    path: '/student/dashboard',
    name: 'student-dashboard',
    component: StudentDashboard,
    meta: {
      requiresAuth: true,
      role: 'STUDENT',
      title: '学生工作台',
    },
  },
  {
    path: '/student/profile',
    name: 'student-profile',
    component: StudentProfile,
    meta: { requiresAuth: true, role: 'STUDENT', title: '个人信息' },
  },
  {
    path: '/student/checkin',
    name: 'student-checkin',
    component: StudentCheckinStatus,
    meta: { requiresAuth: true, role: 'STUDENT', title: '报到状态' },
  },
  {
    path: '/student/materials',
    name: 'student-materials',
    component: StudentMaterials,
    meta: { requiresAuth: true, role: 'STUDENT', title: '材料清单' },
  },
  {
    path: '/student/issued-items',
    name: 'student-issued-items',
    component: StudentIssuedItems,
    meta: { requiresAuth: true, role: 'STUDENT', title: '发放事项' },
  },
  {
    // 辅导员端路由
    path: '/counselor/dashboard',
    name: 'counselor-dashboard',
    component: CounselorDashboard,
    meta: {
      requiresAuth: true,
      role: 'COUNSELOR',
      title: '辅导员工作台',
    },
  },
  {
    path: '/counselor/students',
    name: 'counselor-students',
    component: CounselorStudents,
    meta: { requiresAuth: true, role: 'COUNSELOR', title: '本班学生' },
  },
  {
    path: '/counselor/students/:id',
    name: 'counselor-student-detail',
    component: CounselorStudentDetail,
    meta: { requiresAuth: true, role: 'COUNSELOR', title: '学生详情' },
  },
  {
    path: '/counselor/issued-items',
    name: 'counselor-issued-items',
    component: CounselorIssuedItems,
    meta: { requiresAuth: true, role: 'COUNSELOR', title: '发放事项' },
  },
  {
    path: '/counselor/statistics',
    name: 'counselor-statistics',
    component: CounselorStatistics,
    meta: { requiresAuth: true, role: 'COUNSELOR', title: '报到统计' },
  },
  {
    // 管理员端路由
    path: '/admin/dashboard',
    name: 'admin-dashboard',
    component: AdminDashboard,
    meta: {
      requiresAuth: true,
      role: 'ADMIN',
      title: '管理员工作台',
    },
  },
  {
    path: '/admin/students',
    name: 'admin-students',
    component: AdminStudents,
    meta: { requiresAuth: true, role: 'ADMIN', title: '新生管理' },
  },
  {
    path: '/admin/students/:id',
    name: 'admin-student-detail',
    component: AdminStudentDetail,
    meta: { requiresAuth: true, role: 'ADMIN', title: '学生详情' },
  },
  {
    path: '/admin/materials',
    name: 'admin-materials',
    component: AdminMaterialsReview,
    meta: { requiresAuth: true, role: 'ADMIN', title: '材料核验' },
  },
  {
    path: '/admin/issued-items',
    name: 'admin-issued-items',
    component: AdminIssuedItems,
    meta: { requiresAuth: true, role: 'ADMIN', title: '发放事项' },
  },
  {
    path: '/admin/checkin',
    name: 'admin-checkin',
    component: AdminCheckinProcess,
    meta: { requiresAuth: true, role: 'ADMIN', title: '报到处理' },
  },
  {
    path: '/admin/statistics',
    name: 'admin-statistics',
    component: AdminStatistics,
    meta: { requiresAuth: true, role: 'ADMIN', title: '统计分析' },
  },
  {
    path: '/admin/import-export',
    name: 'admin-import-export',
    component: AdminImportExport,
    meta: { requiresAuth: true, role: 'ADMIN', title: '导入导出' },
  },
  {
    path: '/admin/base-data',
    name: 'admin-base-data',
    component: AdminBaseData,
    meta: { requiresAuth: true, role: 'ADMIN', title: '基础数据' },
  },
  {
    path: '/admin/users',
    name: 'admin-users',
    component: AdminUsers,
    meta: { requiresAuth: true, role: 'ADMIN', title: '用户管理' },
  },
  {
    path: '/admin/logs',
    name: 'admin-logs',
    component: AdminOperationLogs,
    meta: { requiresAuth: true, role: 'ADMIN', title: '操作日志' },
  },
  {
    // 未匹配路由 -> 跳转登录页
    path: '/:pathMatch(.*)*',
    redirect: () => (isLoggedIn() ? getHomeRouteByRole(getRole()) : '/login'),
  },
];

const router = createRouter({
  history: createWebHistory(),
  routes,
});

// KEYWORD: beforeEach路由守卫 登录校验 角色权限校验 role拦截
router.beforeEach((to, from, next) => {
  const loggedIn = isLoggedIn();
  const role = getRole();

  if (to.meta?.title) {
    document.title = `${to.meta.title} - 智慧迎新系统`;
  }

  if (to.path === '/login' || to.path === '/activate') {
    next(loggedIn ? getHomeRouteByRole(role) : undefined);
    return;
  }

  if (to.meta?.requiresAuth && !loggedIn) {
    clearAuthInfo();
    next('/login');
    return;
  }

  if (to.meta?.requiresAuth && to.meta.role && role !== to.meta.role) {
    ElMessage.warning('当前账号无权限访问该页面，已返回本角色首页');
    next(loggedIn ? getHomeRouteByRole(role) : '/login');
    return;
  }

  next();
});

export default router;
