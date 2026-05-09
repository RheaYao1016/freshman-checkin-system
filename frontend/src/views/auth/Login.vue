<script setup>
import { reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import { Lock, User } from '@element-plus/icons-vue';
import { login } from '../../api/auth';
import { getHomeRouteByRole, setAuthInfo } from '../../utils/auth';

const router = useRouter();
const loading = ref(false);
const formRef = ref(null);

const form = reactive({
  username: '',
  password: '',
});

const demoAccounts = [
  { label: '管理员', username: 'admin', password: '123456', hint: '系统配置、全校数据与权限总控' },
  { label: '辅导员', username: 'teacher001', password: '123456', hint: '可直接处理本班材料、注册与发放事项' },
  { label: '学生', username: 'student007', password: '123456', hint: '推荐演示待发放场景，需运行库已同步 15 人基线' },
];

const rules = {
  username: [{ required: true, message: '请输入登录账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
};

function fillDemo(account) {
  form.username = account.username;
  form.password = account.password;
}

async function handleLogin() {
  await formRef.value?.validate();
  loading.value = true;

  try {
    const data = await login(form);
    setAuthInfo(data);
    ElMessage.success('登录成功');
    router.push(getHomeRouteByRole(data.role));
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <div class="login-page">
    <div class="login-shell">
      <section class="login-copy">
        <div class="copy-brand">
          <div class="brand-badge">Freshman Check-in</div>
          <h1>智慧迎新系统</h1>
          <p>面向高校新生报到全流程的统一工作平台</p>
        </div>

        <div class="copy-points">
          <article class="point-card">
            <strong>统一迎新入口</strong>
            <span>覆盖新生档案、材料核验、缴费注册、事项发放与最终报到。</span>
          </article>
          <article class="point-card">
            <strong>角色协同办理</strong>
            <span>管理员、辅导员、学生围绕同一套真实业务数据协作完成迎新流程。</span>
          </article>
          <article class="point-card">
            <strong>录取信息驱动</strong>
            <span>学生可使用登录账号登录，也可使用录取编号或正式学号进入系统。</span>
          </article>
        </div>
      </section>

      <section class="login-card panel-card">
        <div class="login-card__header">
          <div>
            <h2>账号登录</h2>
            <p>请输入登录账号与密码，进入对应角色工作台。</p>
          </div>
          <el-button text type="primary" @click="router.push('/activate')">新生账号激活</el-button>
        </div>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="handleLogin">
          <el-form-item label="登录账号" prop="username">
            <el-input v-model="form.username" size="large" placeholder="支持账号 / 录取编号 / 学号登录">
              <template #prefix>
                <el-icon><User /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              size="large"
              show-password
              placeholder="请输入密码"
              @keyup.enter="handleLogin"
            >
              <template #prefix>
                <el-icon><Lock /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-button class="login-button" type="primary" size="large" :loading="loading" @click="handleLogin">
            登录并进入工作台
          </el-button>
        </el-form>

        <div class="account-box">
          <div class="account-box__head">
            <div>
              <h3>示范账号</h3>
              <p>点击任一账号卡片可自动填充</p>
            </div>
            <span class="badge-soft status-info">推荐学生演示账号：student007 / 123456（需已同步运行库）</span>
          </div>

          <div class="account-grid">
            <button
              v-for="account in demoAccounts"
              :key="account.label"
              type="button"
              class="account-card"
              @click="fillDemo(account)"
            >
              <strong>{{ account.label }}</strong>
              <span>{{ account.username }} / {{ account.password }}</span>
              <small>{{ account.hint }}</small>
            </button>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.login-page {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  padding: 32px 16px;
}

.login-shell {
  display: grid;
  grid-template-columns: minmax(0, 1.05fr) minmax(420px, 500px);
  gap: 28px;
  width: min(1220px, 100%);
}

.login-copy {
  position: relative;
  overflow: hidden;
  border-radius: 32px;
  padding: 40px 36px;
  background:
    radial-gradient(circle at top left, rgba(255, 255, 255, 0.76), transparent 38%),
    linear-gradient(135deg, rgba(59, 130, 246, 0.96), rgba(99, 102, 241, 0.96) 48%, rgba(124, 58, 237, 0.96));
  color: #fff;
  box-shadow: var(--shadow-lg);
}

.login-copy::after {
  position: absolute;
  right: -8%;
  bottom: -14%;
  width: 320px;
  height: 320px;
  border-radius: 36%;
  background: rgba(255, 255, 255, 0.08);
  transform: rotate(24deg);
  content: '';
}

.copy-brand,
.copy-points {
  position: relative;
  z-index: 1;
}

.brand-badge {
  display: inline-flex;
  align-items: center;
  border-radius: 999px;
  padding: 8px 14px;
  background: rgba(255, 255, 255, 0.18);
  font-size: 13px;
  font-weight: 700;
}

.copy-brand h1 {
  margin: 18px 0 12px;
  font-family: 'Poppins', 'Noto Sans SC', sans-serif;
  font-size: 54px;
  line-height: 1.04;
}

.copy-brand p {
  margin: 0;
  max-width: 520px;
  font-size: 19px;
  line-height: 1.7;
  opacity: 0.94;
}

.copy-points {
  display: grid;
  gap: 16px;
  margin-top: 42px;
}

.point-card {
  display: grid;
  gap: 6px;
  border-radius: 22px;
  padding: 18px 20px;
  background: rgba(255, 255, 255, 0.14);
  backdrop-filter: blur(12px);
}

.point-card strong {
  font-size: 18px;
}

.point-card span {
  font-size: 14px;
  line-height: 1.7;
  opacity: 0.9;
}

.login-card {
  padding: 34px 30px 28px;
}

.login-card__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 8px;
}

.login-card__header h2 {
  margin: 0;
  color: var(--color-text);
  font-size: 32px;
}

.login-card__header p {
  margin: 10px 0 0;
  color: var(--color-text-soft);
  font-size: 14px;
}

.login-button {
  width: 100%;
  margin-top: 8px;
  border: 0;
  border-radius: 16px;
  background: linear-gradient(135deg, var(--color-primary), #2563eb);
  box-shadow: 0 18px 28px rgba(79, 70, 229, 0.2);
}

.account-box {
  display: grid;
  gap: 14px;
  margin-top: 24px;
  border-radius: 22px;
  padding: 18px;
  background: linear-gradient(180deg, rgba(238, 242, 255, 0.92), rgba(255, 255, 255, 0.78));
}

.account-box__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
}

.account-box__head h3 {
  margin: 0;
  color: var(--color-text);
  font-size: 16px;
}

.account-box__head p {
  margin: 6px 0 0;
  color: var(--color-text-soft);
  font-size: 13px;
}

.account-grid {
  display: grid;
  gap: 12px;
}

.account-card {
  display: grid;
  gap: 6px;
  width: 100%;
  border: 1px solid rgba(99, 102, 241, 0.14);
  border-radius: 18px;
  padding: 15px 16px;
  color: var(--color-text);
  text-align: left;
  background: rgba(255, 255, 255, 0.92);
  cursor: pointer;
  transition: transform 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease;
}

.account-card:hover {
  transform: translateY(-1px);
  border-color: rgba(79, 70, 229, 0.3);
  box-shadow: 0 14px 28px rgba(79, 70, 229, 0.12);
}

.account-card strong {
  font-size: 15px;
}

.account-card span {
  color: #1e293b;
  font-weight: 700;
}

.account-card small {
  color: var(--color-text-soft);
  line-height: 1.6;
}

@media (max-width: 980px) {
  .login-shell {
    grid-template-columns: 1fr;
  }

  .login-copy {
    min-height: 320px;
  }
}

@media (max-width: 640px) {
  .login-copy,
  .login-card {
    padding: 28px 22px;
  }

  .copy-brand h1 {
    font-size: 40px;
  }

  .login-card__header,
  .account-box__head {
    flex-direction: column;
  }
}
</style>
