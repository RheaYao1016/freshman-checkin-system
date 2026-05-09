<script setup>
import { computed } from 'vue';
import { useRouter } from 'vue-router';
import { ArrowDown, Bell, SwitchButton } from '@element-plus/icons-vue';
import { clearAuthInfo, getRealName, getRole, getUsername } from '../utils/auth';

const props = defineProps({
  roleLabel: {
    type: String,
    default: '',
  },
});

const router = useRouter();

const displayName = computed(() => getRealName() || getUsername() || '未登录用户');
const role = computed(() => getRole());
const initials = computed(() => (displayName.value || '智').slice(0, 1));

function handleLogout() {
  clearAuthInfo();
  router.push('/login');
}
</script>

<template>
  <header class="app-header panel-card">
    <div class="brand">
      <div class="brand-mark">
        <div class="brand-cap" />
      </div>
      <div>
        <div class="brand-title">智慧迎新系统</div>
        <div class="brand-subtitle">高校新生报到信息管理平台</div>
      </div>
    </div>

    <div class="header-actions">
      <div class="role-pill">
        <span class="role-dot" />
        {{ props.roleLabel || role }}
      </div>

      <button class="tool-button" type="button" aria-label="通知">
        <el-icon><Bell /></el-icon>
      </button>

      <el-dropdown trigger="click">
        <div class="user-box">
          <div class="avatar">{{ initials }}</div>
          <div class="user-meta">
            <strong>{{ displayName }}</strong>
            <span>{{ role }}</span>
          </div>
          <el-icon><ArrowDown /></el-icon>
        </div>

        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item disabled>{{ getUsername() }}</el-dropdown-item>
            <el-dropdown-item divided @click="handleLogout">
              <el-icon><SwitchButton /></el-icon>
              退出登录
            </el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
  </header>
</template>

<style scoped>
.app-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  padding: 18px 24px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 14px;
}

.brand-mark {
  position: relative;
  width: 48px;
  height: 48px;
  border-radius: 16px;
  background: linear-gradient(135deg, var(--color-primary), var(--color-primary-3));
  box-shadow: 0 12px 24px rgba(79, 70, 229, 0.28);
}

.brand-mark::before {
  position: absolute;
  inset: 13px 11px 11px;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.92);
  clip-path: polygon(50% 0%, 100% 28%, 100% 78%, 50% 100%, 0% 78%, 0% 28%);
  content: '';
}

.brand-cap {
  position: absolute;
  left: 10px;
  right: 10px;
  top: 10px;
  height: 10px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.95);
}

.brand-title {
  color: var(--color-text);
  font-family: 'Poppins', 'Noto Sans SC', sans-serif;
  font-size: 28px;
  font-weight: 700;
  line-height: 1.1;
}

.brand-subtitle {
  margin-top: 4px;
  color: var(--color-text-soft);
  font-size: 13px;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.role-pill {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  border-radius: 999px;
  padding: 10px 14px;
  color: var(--color-text);
  background: rgba(79, 70, 229, 0.08);
  font-size: 13px;
  font-weight: 600;
}

.role-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: linear-gradient(135deg, var(--color-primary), var(--color-primary-3));
}

.tool-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  border: 0;
  border-radius: 14px;
  color: var(--color-text);
  background: rgba(255, 255, 255, 0.78);
  box-shadow: inset 0 0 0 1px rgba(148, 163, 184, 0.18);
  cursor: pointer;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.tool-button:hover,
.user-box:hover {
  transform: translateY(-1px);
  box-shadow: 0 14px 28px rgba(99, 102, 241, 0.14);
}

.user-box {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 12px 8px 8px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.82);
  box-shadow: inset 0 0 0 1px rgba(148, 163, 184, 0.18);
  cursor: pointer;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.avatar {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 42px;
  height: 42px;
  border-radius: 14px;
  color: #fff;
  background: linear-gradient(135deg, #60a5fa, #7c3aed);
  font-weight: 700;
}

.user-meta {
  display: flex;
  flex-direction: column;
}

.user-meta strong {
  color: var(--color-text);
  font-size: 14px;
}

.user-meta span {
  color: var(--color-text-soft);
  font-size: 12px;
}

@media (max-width: 960px) {
  .app-header {
    flex-direction: column;
    align-items: stretch;
  }

  .header-actions {
    justify-content: space-between;
  }
}

@media (max-width: 640px) {
  .brand-title {
    font-size: 22px;
  }

  .brand-subtitle,
  .role-pill {
    display: none;
  }
}
</style>
