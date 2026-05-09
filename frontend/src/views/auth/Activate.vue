<script setup>
import { reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import { Lock, User } from '@element-plus/icons-vue';
import { activate } from '../../api/auth';

const router = useRouter();
const loading = ref(false);
const formRef = ref(null);

const form = reactive({
  admissionNo: '',
  name: '',
  idCardLast6: '',
  username: '',
  password: '',
  confirmPassword: '',
});

const rules = {
  admissionNo: [{ required: true, message: '请输入录取编号', trigger: 'blur' }],
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  idCardLast6: [
    { required: true, message: '请输入身份证号后 6 位', trigger: 'blur' },
    { min: 6, max: 6, message: '请输入 6 位身份证号后缀', trigger: 'blur' },
  ],
  username: [{ required: true, message: '请输入激活后的登录账号', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度至少为 6 位', trigger: 'blur' },
  ],
  confirmPassword: [{ required: true, message: '请再次输入密码', trigger: 'blur' }],
};

async function handleActivate() {
  await formRef.value?.validate();
  loading.value = true;

  try {
    const data = await activate(form);
    ElMessage.success(`激活成功，请使用账号 ${data.username} 登录`);
    router.push('/login');
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <div class="activate-page">
    <div class="activate-shell">
      <section class="activate-copy panel-card">
        <div class="copy-badge">新生账号激活</div>
        <h1>首次使用前，请先完成账号激活</h1>
        <p>仅限已录取并已由管理员导入系统的新生使用。若未查到录取信息，请及时联系学院或系统管理员处理。</p>

        <div class="copy-list">
          <article>
            <strong>激活前提</strong>
            <span>系统中已经存在你的录取编号、新生档案与关联账号；这里只能激活，不能自行注册新账号。</span>
          </article>
          <article>
            <strong>身份校验</strong>
            <span>需核对录取编号、姓名与身份证号后 6 位，信息不一致将无法激活。</span>
          </article>
          <article>
            <strong>激活结果</strong>
            <span>激活成功后将更新你的登录账号和密码，不会修改录取编号和正式学号。</span>
          </article>
          <article>
            <strong>课堂演示</strong>
            <span>默认答辩演示链路可使用 `ADM20269999 / 林晓雨 / 123456` 激活为 `student_demo`。</span>
          </article>
        </div>
      </section>

      <section class="activate-card panel-card">
        <div class="activate-card__header">
          <div>
            <h2>账号激活</h2>
            <p>激活成功后即可返回登录页使用新账号登录。</p>
          </div>
          <el-button text @click="router.push('/login')">返回登录</el-button>
        </div>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="handleActivate">
          <div class="form-grid">
            <el-form-item label="录取编号" prop="admissionNo">
              <el-input v-model="form.admissionNo" placeholder="例如 ADM20260001 或 ADM20269999" />
            </el-form-item>
            <el-form-item label="姓名" prop="name">
              <el-input v-model="form.name" placeholder="请输入姓名" />
            </el-form-item>
            <el-form-item label="身份证号后 6 位" prop="idCardLast6">
              <el-input v-model="form.idCardLast6" maxlength="6" placeholder="请输入后 6 位" />
            </el-form-item>
            <el-form-item label="登录账号" prop="username">
              <el-input v-model="form.username" placeholder="激活后用于登录的账号">
                <template #prefix>
                  <el-icon><User /></el-icon>
                </template>
              </el-input>
            </el-form-item>
            <el-form-item label="密码" prop="password">
              <el-input v-model="form.password" show-password placeholder="请输入密码">
                <template #prefix>
                  <el-icon><Lock /></el-icon>
                </template>
              </el-input>
            </el-form-item>
            <el-form-item label="确认密码" prop="confirmPassword">
              <el-input v-model="form.confirmPassword" show-password placeholder="请再次输入密码">
                <template #prefix>
                  <el-icon><Lock /></el-icon>
                </template>
              </el-input>
            </el-form-item>
          </div>

          <div class="form-note">
            登录账号、录取编号、正式学号是不同概念。激活仅修改登录账号和密码，不会修改你的录取编号与学号，也不会新增学生记录。
          </div>

          <el-button class="activate-button" type="primary" size="large" :loading="loading" @click="handleActivate">
            提交激活
          </el-button>
        </el-form>
      </section>
    </div>
  </div>
</template>

<style scoped>
.activate-page {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  padding: 32px 16px;
}

.activate-shell {
  display: grid;
  grid-template-columns: minmax(0, 420px) minmax(0, 680px);
  gap: 24px;
  width: min(1180px, 100%);
}

.activate-copy,
.activate-card {
  padding: 30px;
}

.activate-copy {
  display: grid;
  align-content: start;
  gap: 16px;
  background:
    radial-gradient(circle at top left, rgba(99, 102, 241, 0.18), transparent 38%),
    linear-gradient(180deg, rgba(255, 255, 255, 0.94), rgba(238, 242, 255, 0.9));
}

.copy-badge {
  display: inline-flex;
  width: fit-content;
  border-radius: 999px;
  padding: 8px 14px;
  color: #1d4ed8;
  background: rgba(219, 234, 254, 0.9);
  font-size: 13px;
  font-weight: 700;
}

.activate-copy h1 {
  margin: 0;
  color: var(--color-text);
  font-family: 'Poppins', 'Noto Sans SC', sans-serif;
  font-size: 34px;
  line-height: 1.3;
}

.activate-copy p {
  margin: 0;
  color: var(--color-text-soft);
  line-height: 1.8;
}

.copy-list {
  display: grid;
  gap: 14px;
  margin-top: 8px;
}

.copy-list article {
  display: grid;
  gap: 6px;
  border-radius: 18px;
  padding: 16px 18px;
  background: rgba(255, 255, 255, 0.8);
}

.copy-list strong {
  color: var(--color-text);
}

.copy-list span {
  color: var(--color-text-soft);
  line-height: 1.7;
}

.activate-card__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 8px;
}

.activate-card__header h2 {
  margin: 0;
  font-size: 30px;
}

.activate-card__header p {
  margin: 8px 0 0;
  color: var(--color-text-soft);
  font-size: 14px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 2px 14px;
}

.form-note {
  margin: 8px 0 18px;
  border-radius: 16px;
  padding: 14px 16px;
  color: var(--color-text-soft);
  line-height: 1.7;
  background: rgba(238, 242, 255, 0.78);
}

.activate-button {
  width: 100%;
  border-radius: 16px;
  background: linear-gradient(135deg, var(--color-primary), #2563eb);
}

@media (max-width: 980px) {
  .activate-shell {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .activate-copy,
  .activate-card {
    padding: 24px 20px;
  }

  .form-grid {
    grid-template-columns: 1fr;
  }

  .activate-card__header {
    flex-direction: column;
  }
}
</style>
