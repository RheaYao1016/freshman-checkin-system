/**
 * 角色导航菜单组件。根据 role 属性渲染对应导航菜单项(STUDENT/COUNSELOR/ADMIN)。
 */
<script setup>
import { computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import {
  Bell,
  DataAnalysis,
  Document,
  FolderOpened,
  House,
  Menu,
  OfficeBuilding,
  Operation,
  Finished,
  Reading,
  Tickets,
} from '@element-plus/icons-vue';

const props = defineProps({
  role: {
    type: String,
    required: true,
  },
  mode: {
    type: String,
    default: 'horizontal',
  },
});

const route = useRoute();
const router = useRouter();

const iconMap = {
  House,
  Reading,
  FolderOpened,
  Tickets,
  Bell,
  Menu,
  Document,
  DataAnalysis,
  OfficeBuilding,
  Operation,
  Finished,
};

const menuMap = {
  STUDENT: [
    { label: '首页', path: '/student/dashboard', icon: 'House' },
    { label: '个人信息', path: '/student/profile', icon: 'Reading' },
    { label: '报到状态', path: '/student/checkin', icon: 'Finished' },
    { label: '材料清单', path: '/student/materials', icon: 'FolderOpened' },
    { label: '发放事项', path: '/student/issued-items', icon: 'Tickets' },
  ],
  COUNSELOR: [
    { label: '首页', path: '/counselor/dashboard', icon: 'House' },
    { label: '本班学生', path: '/counselor/students', icon: 'Menu' },
    { label: '发放事项', path: '/counselor/issued-items', icon: 'Tickets' },
    { label: '报到统计', path: '/counselor/statistics', icon: 'DataAnalysis' },
  ],
  ADMIN: [
    { label: '首页', path: '/admin/dashboard', icon: 'House' },
    { label: '新生管理', path: '/admin/students', icon: 'Reading' },
    { label: '材料核验', path: '/admin/materials', icon: 'Document' },
    { label: '发放事项', path: '/admin/issued-items', icon: 'Tickets' },
    { label: '报到处理', path: '/admin/checkin', icon: 'Finished' },
    { label: '统计分析', path: '/admin/statistics', icon: 'DataAnalysis' },
    { label: '导入导出', path: '/admin/import-export', icon: 'Operation' },
    { label: '基础数据', path: '/admin/base-data', icon: 'OfficeBuilding' },
    { label: '用户管理', path: '/admin/users', icon: 'Menu' },
    { label: '操作日志', path: '/admin/logs', icon: 'Document' },
  ],
};

const items = computed(() => menuMap[props.role] || []);

function handleClick(item) {
  if (!item.disabled) {
    router.push(item.path);
  }
}
</script>

<template>
  <nav :class="['role-menu', mode]">
    <button
      v-for="item in items"
      :key="item.path"
      :class="['menu-item', { active: route.path === item.path, disabled: item.disabled }]"
      type="button"
      @click="handleClick(item)"
    >
      <el-icon>
        <component :is="iconMap[item.icon]" />
      </el-icon>
      <span>{{ item.label }}</span>
      <small v-if="item.disabled">待开放</small>
    </button>
  </nav>
</template>

<style scoped>
.role-menu {
  display: flex;
  gap: 12px;
}

.role-menu.horizontal {
  flex-wrap: wrap;
  padding: 10px 6px 4px;
}

.role-menu.vertical {
  flex-direction: column;
}

.menu-item {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  min-height: 48px;
  border: 0;
  border-radius: 16px;
  padding: 12px 16px;
  color: var(--color-text);
  background: rgba(255, 255, 255, 0.66);
  box-shadow: inset 0 0 0 1px rgba(148, 163, 184, 0.16);
  cursor: pointer;
  transition: transform 0.2s ease, box-shadow 0.2s ease, background 0.2s ease;
}

.menu-item span {
  font-size: 14px;
  font-weight: 600;
}

.menu-item small {
  margin-left: 2px;
  color: var(--color-text-soft);
  font-size: 11px;
}

.menu-item:hover {
  transform: translateY(-1px);
  box-shadow: 0 14px 28px rgba(99, 102, 241, 0.14);
}

.menu-item.active {
  color: #fff;
  background: linear-gradient(135deg, var(--color-primary), #2563eb);
  box-shadow: 0 18px 32px rgba(79, 70, 229, 0.24);
}

.menu-item.active small {
  color: rgba(255, 255, 255, 0.82);
}

.menu-item.disabled {
  color: var(--color-text-soft);
  opacity: 0.9;
}

.menu-item.disabled:hover {
  transform: none;
}
</style>
