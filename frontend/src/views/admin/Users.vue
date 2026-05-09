/**
 * 用户管理页(管理员端)。
 * 管理员、辅导员、学生账号的统一账号状态管理。
 * 学生账号由导入自动创建，但其激活态、启停用状态也在此页统一查看。
 * 主要接口：getUsers、createUser、updateUser、enableUser、disableUser、resetUserPassword
 */
<script setup>
import { computed, onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import AppLayout from '../../components/AppLayout.vue';
import DataSection from '../../components/DataSection.vue';
import {
  createUser,
  disableUser,
  enableUser,
  getUsers,
  resetUserPassword,
  updateUser,
} from '../../api/admin';
import { formatDateTime, getOperatorRoleMeta, getStatusMeta } from '../../utils/status';

const loading = ref(false);
const records = ref([]);
const total = ref(0);
const dialogVisible = ref(false);
const dialogMode = ref('create');
const submitting = ref(false);
const currentRow = ref(null);

const query = reactive({
  keyword: '',
  role: '',
  status: '',
  pageNum: 1,
  pageSize: 10,
});

const form = reactive(buildEmptyForm());
const isStudentAccountMode = computed(
  () => dialogMode.value === 'edit' && currentRow.value?.role === 'STUDENT',
);
const dialogTitle = computed(() => {
  if (dialogMode.value === 'create') {
    return '新增账号';
  }
  return isStudentAccountMode.value ? '编辑学生账号' : '编辑账号';
});

const summaryCards = computed(() => {
  const totalCount = records.value.length;
  const enabledCount = records.value.filter((item) => Number(item.status) === 1).length;
  const activatedStudentCount = records.value.filter(
    (item) => item.role === 'STUDENT' && item.activationState === 'ACTIVATED',
  ).length;
  const notActivatedStudentCount = records.value.filter(
    (item) => item.role === 'STUDENT' && item.activationState === 'NOT_ACTIVATED',
  ).length;

  return [
    { label: '当前页账号数', value: `${totalCount} 个` },
    { label: '启用账号', value: `${enabledCount} 个` },
    { label: '已激活学生', value: `${activatedStudentCount} 个` },
    { label: '未激活学生', value: `${notActivatedStudentCount} 个` },
  ];
});

function roleMeta(role) {
  return getOperatorRoleMeta(role);
}

function activationMeta(state) {
  return {
    ACTIVATED: { text: '已激活', type: 'success' },
    NOT_ACTIVATED: { text: '未激活', type: 'warning' },
  }[state] || { text: '--', type: 'info' };
}

function stepMeta(step) {
  return getStatusMeta(step, 'step');
}

function disableHint(row) {
  if (row.role !== 'STUDENT') {
    return '管理员 / 辅导员沿用原有启停用规则';
  }
  return row.disableReason || (row.canDisable ? '已激活，可禁用' : '未激活，无需禁用');
}

function canEdit(row) {
  return Boolean(row);
}

function canDisableRow(row) {
  if (Number(row.status) !== 1) {
    return true;
  }
  if (row.role !== 'STUDENT') {
    return true;
  }
  return Boolean(row.canDisable);
}

function buildEmptyForm() {
  return {
    username: '',
    realName: '',
    role: 'ADMIN',
    phone: '',
    email: '',
    status: 1,
    remark: '',
  };
}

async function loadData() {
  loading.value = true;
  try {
    const data = await getUsers(query);
    records.value = data?.records || [];
    total.value = Number(data?.total || 0);
  } finally {
    loading.value = false;
  }
}

function handleSearch() {
  query.pageNum = 1;
  loadData();
}

function resetQuery() {
  Object.assign(query, {
    keyword: '',
    role: '',
    status: '',
    pageNum: 1,
    pageSize: 10,
  });
  loadData();
}

function resetForm() {
  Object.assign(form, buildEmptyForm());
}

function openCreate() {
  dialogMode.value = 'create';
  currentRow.value = null;
  resetForm();
  dialogVisible.value = true;
}

function openEdit(row) {
  dialogMode.value = 'edit';
  currentRow.value = row;
  Object.assign(form, {
    username: row.username || '',
    realName: row.realName || '',
    role: row.role || 'ADMIN',
    phone: row.phone || '',
    email: row.email || '',
    status: Number(row.status ?? 1),
    remark: row.remark || '',
  });
  dialogVisible.value = true;
}

async function submitForm() {
  submitting.value = true;
  try {
    if (dialogMode.value === 'create') {
      await createUser(form);
      ElMessage.success('账号已创建，默认密码为 123456');
    } else {
      await updateUser(currentRow.value.id, form);
      ElMessage.success('账号信息已更新');
    }
    dialogVisible.value = false;
    await loadData();
  } finally {
    submitting.value = false;
  }
}

async function handleToggle(row) {
  const enabling = Number(row.status) !== 1;
  if (!enabling && !canDisableRow(row)) {
    ElMessage.warning(disableHint(row));
    return;
  }
  await ElMessageBox.confirm(
    enabling ? `确认启用账号 ${row.username}？` : `确认禁用账号 ${row.username}？`,
    enabling ? '启用确认' : '禁用确认',
    { type: 'warning' },
  );
  if (enabling) {
    await enableUser(row.id);
    ElMessage.success('账号已启用');
  } else {
    await disableUser(row.id);
    ElMessage.success('账号已禁用');
  }
  loadData();
}

async function handleResetPassword(row) {
  await ElMessageBox.confirm(`确认将 ${row.username} 的密码重置为 123456？`, '重置密码确认', {
    type: 'warning',
  });
  await resetUserPassword(row.id);
  ElMessage.success('密码已重置为 123456');
}

onMounted(loadData);
</script>

<template>
  <AppLayout role="ADMIN" role-label="管理员端">
    <template #hero>
      <h1 class="section-title">用户管理</h1>
      <p class="section-subtitle">统一查看管理员、辅导员、学生的账号生命周期，支持启停用、重置密码与非学生账号维护。</p>
    </template>

    <section class="summary-grid">
      <article v-for="item in summaryCards" :key="item.label" class="summary-card panel-card">
        <span>{{ item.label }}</span>
        <strong>{{ item.value }}</strong>
      </article>
    </section>

    <DataSection title="筛选条件" subtitle="按账号、姓名、角色和状态筛选">
      <template #actions>
        <el-button type="primary" @click="openCreate">新增账号</el-button>
      </template>

      <el-form :model="query" label-width="84px" class="filter-form">
        <el-form-item label="关键字"><el-input v-model="query.keyword" clearable placeholder="账号 / 姓名 / 录取编号 / 学号" @keyup.enter="handleSearch" /></el-form-item>
        <el-form-item label="角色">
          <el-select v-model="query.role" clearable>
            <el-option label="管理员" value="ADMIN" />
            <el-option label="辅导员" value="COUNSELOR" />
            <el-option label="学生" value="STUDENT" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable>
            <el-option label="启用" value="1" />
            <el-option label="禁用" value="0" />
          </el-select>
        </el-form-item>
        <el-form-item class="filter-actions">
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </DataSection>

    <DataSection v-loading="loading" title="用户列表" subtitle="新生管理负责业务状态，用户管理负责账号状态；学生账号也会在此页展示激活与禁用规则">
      <el-table :data="records" stripe empty-text="暂无用户">
        <el-table-column prop="username" label="账号" min-width="150" />
        <el-table-column prop="realName" label="姓名" width="120" />
        <el-table-column label="角色" width="110">
          <template #default="{ row }">
            <el-tag round effect="light" :type="roleMeta(row.role).type">
              {{ roleMeta(row.role).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="admissionNo" label="录取编号" min-width="140" />
        <el-table-column prop="studentNo" label="学号" min-width="130" />
        <el-table-column prop="phone" label="手机号" min-width="140" />
        <el-table-column prop="email" label="邮箱" min-width="180" show-overflow-tooltip />
        <el-table-column label="激活状态" width="120">
          <template #default="{ row }">
            <span v-if="row.role !== 'STUDENT'">--</span>
            <el-tag v-else round effect="light" :type="activationMeta(row.activationState).type">
              {{ activationMeta(row.activationState).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="当前流程" min-width="130">
          <template #default="{ row }">
            <span v-if="row.role !== 'STUDENT'">--</span>
            <el-tag v-else round effect="light" :type="stepMeta(row.currentStep).type">
              {{ stepMeta(row.currentStep).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="可禁用说明" min-width="210" show-overflow-tooltip>
          <template #default="{ row }">
            {{ disableHint(row) }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag round effect="light" :type="Number(row.status) === 1 ? 'success' : 'info'">
              {{ Number(row.status) === 1 ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="最近登录" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.lastLoginTime) }}</template>
        </el-table-column>
        <el-table-column label="创建时间" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" fixed="right" width="220">
          <template #default="{ row }">
            <div class="table-action-group">
              <el-button text type="primary" :disabled="!canEdit(row)" @click="openEdit(row)">编辑</el-button>
              <el-button
                text
                :disabled="!canDisableRow(row)"
                :type="Number(row.status) === 1 ? 'danger' : 'success'"
                @click="handleToggle(row)"
              >
                {{ Number(row.status) === 1 ? '禁用' : '启用' }}
              </el-button>
              <el-button text type="primary" @click="handleResetPassword(row)">重置密码</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          @change="loadData"
        />
      </div>
    </DataSection>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="680px">
      <el-form :model="form" label-width="96px" class="user-form">
        <div v-if="isStudentAccountMode" class="form-note">
          当前仅支持在此修改学生登录账号。录取编号 {{ currentRow?.admissionNo || '--' }}、学号
          {{ currentRow?.studentNo || '--' }} 为只读标识，不可在此修改；如需调整学生资料，请前往“新生管理”对应入口，但录取编号和学号仍不开放修改。
        </div>
        <div v-else class="form-note">
          本页统一展示三类账号状态，但只支持新增或编辑管理员、辅导员账号。学生账号由新生导入创建，并在“新生账号激活”页完成首次激活。
        </div>
        <div class="form-grid" :class="{ 'student-form-grid': isStudentAccountMode }">
          <el-form-item label="登录账号" required><el-input v-model="form.username" /></el-form-item>
          <el-form-item v-if="!isStudentAccountMode" label="真实姓名" required><el-input v-model="form.realName" /></el-form-item>
          <el-form-item v-if="!isStudentAccountMode" label="角色" required>
            <el-select v-model="form.role" :disabled="dialogMode === 'edit'">
              <el-option label="管理员" value="ADMIN" />
              <el-option label="辅导员" value="COUNSELOR" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="!isStudentAccountMode" label="账号状态">
            <el-radio-group v-model="form.status">
              <el-radio-button :label="1">启用</el-radio-button>
              <el-radio-button :label="0">禁用</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="!isStudentAccountMode" label="手机号"><el-input v-model="form.phone" /></el-form-item>
          <el-form-item v-if="!isStudentAccountMode" label="邮箱"><el-input v-model="form.email" /></el-form-item>
        </div>
        <el-form-item v-if="!isStudentAccountMode" label="备注"><el-input v-model="form.remark" type="textarea" :rows="3" /></el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </AppLayout>
</template>

<style scoped>
.summary-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 18px;
  margin-bottom: 18px;
}

.summary-card {
  display: grid;
  gap: 10px;
  padding: 22px;
}

.summary-card span {
  color: var(--color-text-soft);
  font-size: 14px;
}

.summary-card strong {
  color: var(--color-text);
  font-family: 'Poppins', 'Noto Sans SC', sans-serif;
  font-size: 32px;
}

.filter-form,
.form-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 4px 14px;
}

.student-form-grid {
  grid-template-columns: minmax(0, 1fr);
}

.filter-actions {
  align-items: flex-end;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
}

.user-form {
  display: grid;
  gap: 16px;
}

.form-note {
  border-radius: 14px;
  padding: 12px 14px;
  color: var(--color-text-soft);
  font-size: 13px;
  line-height: 1.7;
  background: rgba(238, 242, 255, 0.82);
}

@media (max-width: 1080px) {
  .summary-grid,
  .filter-form,
  .form-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .summary-grid,
  .filter-form,
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
