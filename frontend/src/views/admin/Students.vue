/**
 * 新生管理页(管理员端)。
 * 支持多条件筛选、分页、排序查询学生列表、编辑学生补充信息、
 * 启用/禁用账号、导出CSV。
 * 主要接口：getStudents、getStudentDetail、updateStudent、enableStudent、disableStudent、exportStudents
 */
<script setup>
import { onMounted, reactive, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import AppLayout from '../../components/AppLayout.vue';
import DataSection from '../../components/DataSection.vue';
import ExpandableTextareaInput from '../../components/ExpandableTextareaInput.vue';
import StatusTag from '../../components/StatusTag.vue';
import {
  disableStudent,
  enableStudent,
  exportStudents,
  getStudentDetail,
  getStudents,
  updateStudent,
} from '../../api/admin';
import { formatDateTime, getStudentStatusMeta } from '../../utils/status';
import { NATION_OPTIONS, PICKUP_OPTIONS, POLITICAL_STATUS_OPTIONS, TRANSPORT_OPTIONS } from '../../utils/profileOptions';

const route = useRoute();
const router = useRouter();
const loading = ref(false);
const records = ref([]);
const total = ref(0);

const dialogVisible = ref(false);
const submitting = ref(false);
const currentRow = ref(null);
const STUDENT_STATUS_OPTIONS = [
  { label: '未报到', value: 'ADMITTED' },
  { label: '已报到在读', value: 'CHECKED_IN' },
  { label: '休学', value: 'SUSPENDED' },
  { label: '退学', value: 'LEFT' },
];

// KEYWORD: 多条件筛选 query对象 keyword/studentStatus/infoCompleted/materialCompleted/paid/registered等
const query = reactive({
  keyword: '',
  studentStatus: '',
  infoCompleted: '',
  materialCompleted: '',
  paid: '',
  registered: '',
  itemsIssued: '',
  finalChecked: '',
  abnormalFlag: '',
  sortBy: '',
  sortOrder: '',
  pageNum: 1,
  pageSize: 10,
});

const form = reactive(buildEmptyForm());

function buildEmptyForm() {
  return {
    admissionNo: '',
    studentNo: '',
    name: '',
    gender: '',
    idCard: '',
    birthDate: '',
    enrollmentYear: '',
    admissionType: '',
    collegeName: '',
    majorName: '',
    className: '',
    dormInfo: '',
    studentStatus: 'ADMITTED',
    phone: '',
    email: '',
    nation: '',
    politicalStatus: '',
    nativePlace: '',
    currentAddress: '',
    familyAddress: '',
    emergencyContactName: '',
    emergencyContactRelation: '',
    emergencyContactPhone: '',
    arrivalTime: '',
    arrivalStation: '',
    transportType: '',
    needPickup: 0,
    healthNote: '',
    remark: '',
  };
}

function normalizeQuery() {
  Object.keys(query).forEach((key) => {
    if (route.query[key] !== undefined) {
      query[key] = ['pageNum', 'pageSize'].includes(key) ? Number(route.query[key]) : route.query[key];
    }
  });
}

function buildParams() {
  return Object.fromEntries(
    Object.entries(query)
      .filter(([, value]) => value !== '' && value !== null && value !== undefined)
      .map(([key, value]) => [key, ['pageNum', 'pageSize'].includes(key) ? Number(value) : value]),
  );
}

async function loadData() {
  loading.value = true;
  try {
    const data = await getStudents(buildParams());
    records.value = data?.records || [];
    total.value = Number(data?.total || 0);
    query.pageNum = Number(data?.pageNum || query.pageNum);
    query.pageSize = Number(data?.pageSize || query.pageSize);
  } finally {
    loading.value = false;
  }
}

async function handleExport() {
  await exportStudents(buildParams());
}

function applyQuery() {
  router.push({ path: '/admin/students', query: buildParams() });
}

function handleSearch() {
  query.pageNum = 1;
  applyQuery();
}

function resetFilters() {
  Object.assign(query, {
    keyword: '',
    studentStatus: '',
    infoCompleted: '',
    materialCompleted: '',
    paid: '',
    registered: '',
    itemsIssued: '',
    finalChecked: '',
    abnormalFlag: '',
    sortBy: '',
    sortOrder: '',
    pageNum: 1,
    pageSize: 10,
  });
  applyQuery();
}

function handleSortChange({ prop, order }) {
  query.sortBy = order ? prop : '';
  query.sortOrder = order || '';
  query.pageNum = 1;
  applyQuery();
}

function resetForm() {
  Object.assign(form, buildEmptyForm());
}

async function openEdit(row) {
  currentRow.value = row;
  resetForm();
  const detail = await getStudentDetail(row.studentId);
  const profile = detail?.profile || {};
  const assignment = detail?.assignment || {};

  Object.assign(form, {
    admissionNo: profile.admissionNo || '',
    studentNo: profile.studentNo || '',
    name: profile.name || '',
    gender: profile.gender || '',
    idCard: profile.idCard || '',
    birthDate: profile.birthDate || '',
    enrollmentYear: profile.enrollmentYear || '',
    admissionType: profile.admissionType || '',
    collegeName: assignment.collegeName || '',
    majorName: assignment.majorName || '',
    className: assignment.className || '',
    dormInfo: [assignment.buildingName, assignment.roomNo].filter(Boolean).join(' '),
    studentStatus: profile.studentStatus || 'ADMITTED',
    phone: profile.phone || '',
    email: profile.email || '',
    nation: profile.nation || '',
    politicalStatus: profile.politicalStatus || '',
    nativePlace: profile.nativePlace || '',
    currentAddress: profile.currentAddress || '',
    familyAddress: profile.familyAddress || '',
    emergencyContactName: profile.emergencyContactName || '',
    emergencyContactRelation: profile.emergencyContactRelation || '',
    emergencyContactPhone: profile.emergencyContactPhone || '',
    arrivalTime: profile.arrivalTime || '',
    arrivalStation: profile.arrivalStation || '',
    transportType: profile.transportType || '',
    needPickup: Number(profile.needPickup || 0),
    healthNote: profile.healthNote || '',
    remark: profile.remark || '',
  });
  dialogVisible.value = true;
}

async function submitForm() {
  submitting.value = true;
  try {
    const payload = {
      studentStatus: form.studentStatus,
      phone: form.phone,
      email: form.email,
      nation: form.nation,
      politicalStatus: form.politicalStatus,
      nativePlace: form.nativePlace,
      currentAddress: form.currentAddress,
      familyAddress: form.familyAddress,
      emergencyContactName: form.emergencyContactName,
      emergencyContactRelation: form.emergencyContactRelation,
      emergencyContactPhone: form.emergencyContactPhone,
      arrivalTime: form.arrivalTime || null,
      arrivalStation: form.arrivalStation,
      transportType: form.transportType,
      needPickup: form.needPickup,
      healthNote: form.healthNote,
      remark: form.remark,
    };
    await updateStudent(currentRow.value.studentId, payload);
    ElMessage.success('学生信息已更新');
    dialogVisible.value = false;
    await loadData();
  } finally {
    submitting.value = false;
  }
}

async function toggleStatus(row) {
  const action = Number(row.status) === 1 ? 'disable' : 'enable';
  await ElMessageBox.confirm(
    action === 'disable' ? `确认禁用 ${row.name}？禁用后该学生将无法登录。` : `确认启用 ${row.name}？`,
    action === 'disable' ? '禁用确认' : '启用确认',
    { type: 'warning' },
  );
  if (action === 'disable') {
    await disableStudent(row.studentId);
    ElMessage.success('学生已禁用');
  } else {
    await enableStudent(row.studentId);
    ElMessage.success('学生已启用');
  }
  await loadData();
}

function goDetail(id) {
  router.push(`/admin/students/${id}`);
}

function studentRowClassName({ row }) {
  return Number(row.abnormalFlag) === 1 ? 'student-row-abnormal' : '';
}

function studentStatusTagType(value) {
  return getStudentStatusMeta(value).type;
}

function studentStatusText(value) {
  return getStudentStatusMeta(value).text;
}

watch(
  () => route.query,
  () => {
    normalizeQuery();
    loadData();
  },
  { deep: true },
);

onMounted(async () => {
  normalizeQuery();
  await loadData();
});
</script>

<template>
  <AppLayout role="ADMIN" role-label="管理员端">
    <template #hero>
      <h1 class="section-title">新生管理</h1>
      <p class="section-subtitle">学生基础数据由教务导入建档，编辑页仅允许修改学籍状态与补充信息，账号启停单独处理。</p>
    </template>

    <DataSection title="学生查询" subtitle="默认按班级、学号、录取编号排序，同班学生连续展示">
      <template #actions>
        <el-button @click="handleExport">导出当前筛选</el-button>
      </template>

      <el-form :model="query" label-width="88px" class="filter-form">
        <el-form-item label="关键字">
          <el-input v-model="query.keyword" clearable placeholder="姓名 / 录取编号 / 学号" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="学籍状态">
          <el-select v-model="query.studentStatus" clearable placeholder="全部">
            <el-option v-for="item in STUDENT_STATUS_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="信息填报"><el-select v-model="query.infoCompleted" clearable placeholder="全部"><el-option label="已完成" value="1" /><el-option label="未完成" value="0" /></el-select></el-form-item>
        <el-form-item label="材料"><el-select v-model="query.materialCompleted" clearable placeholder="全部"><el-option label="已完成" value="1" /><el-option label="未完成" value="0" /></el-select></el-form-item>
        <el-form-item label="缴费"><el-select v-model="query.paid" clearable placeholder="全部"><el-option label="已缴费" value="1" /><el-option label="未缴费" value="0" /></el-select></el-form-item>
        <el-form-item label="注册"><el-select v-model="query.registered" clearable placeholder="全部"><el-option label="已注册" value="1" /><el-option label="未注册" value="0" /></el-select></el-form-item>
        <el-form-item label="发放事项"><el-select v-model="query.itemsIssued" clearable placeholder="全部"><el-option label="已完成" value="1" /><el-option label="未完成" value="0" /></el-select></el-form-item>
        <el-form-item label="最终报到"><el-select v-model="query.finalChecked" clearable placeholder="全部"><el-option label="已报到" value="1" /><el-option label="未报到" value="0" /></el-select></el-form-item>
        <el-form-item label="异常"><el-select v-model="query.abnormalFlag" clearable placeholder="全部"><el-option label="异常" value="1" /><el-option label="正常" value="0" /></el-select></el-form-item>
        <el-form-item class="filter-actions">
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="resetFilters">重置</el-button>
        </el-form-item>
      </el-form>
    </DataSection>

    <DataSection v-loading="loading" title="新生列表" subtitle="录取编号、学号与分配基础字段均以导入结果为准，编辑时只读展示">
      <el-table :data="records" stripe empty-text="暂无学生数据" class="student-table" :row-class-name="studentRowClassName" @sort-change="handleSortChange">
        <el-table-column prop="admissionNo" label="录取编号" min-width="140" sortable="custom" />
        <el-table-column prop="studentNo" label="学号" min-width="120" sortable="custom" />
        <el-table-column prop="name" label="姓名" width="100" sortable="custom" />
        <el-table-column prop="studentStatus" label="学籍状态" min-width="130" sortable="custom">
          <template #default="{ row }">
            <el-tag round effect="light" :type="studentStatusTagType(row.studentStatus)">
              {{ studentStatusText(row.studentStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="currentStep" label="当前步骤" min-width="130" sortable="custom"><template #default="{ row }"><StatusTag :value="row.currentStep" category="step" /></template></el-table-column>
        <el-table-column prop="gender" label="性别" width="80" />
        <el-table-column prop="collegeName" label="学院" min-width="120" />
        <el-table-column prop="majorName" label="专业" min-width="130" />
        <el-table-column prop="className" label="班级" min-width="130" />
        <el-table-column prop="arrivalTime" label="到校时间" min-width="170" sortable="custom">
          <template #default="{ row }">{{ formatDateTime(row.arrivalTime) }}</template>
        </el-table-column>
        <el-table-column prop="status" label="账号状态" width="110" sortable="custom">
          <template #default="{ row }">
            <el-tag round effect="light" :type="Number(row.status) === 1 ? 'success' : 'info'">
              {{ Number(row.status) === 1 ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="信息" width="90"><template #default="{ row }"><StatusTag :value="row.infoCompleted" /></template></el-table-column>
        <el-table-column label="材料" width="90"><template #default="{ row }"><StatusTag :value="row.materialCompleted" /></template></el-table-column>
        <el-table-column label="缴费" width="90"><template #default="{ row }"><StatusTag :value="row.paid" /></template></el-table-column>
        <el-table-column label="注册" width="90"><template #default="{ row }"><StatusTag :value="row.registered" /></template></el-table-column>
        <el-table-column label="发放" width="90"><template #default="{ row }"><StatusTag :value="row.itemsIssued" /></template></el-table-column>
        <el-table-column prop="finalChecked" label="最终" width="90" sortable="custom"><template #default="{ row }"><StatusTag :value="row.finalChecked" /></template></el-table-column>
        <el-table-column prop="abnormalFlag" label="异常" width="90" sortable="custom">
          <template #default="{ row }">
            <el-tag round effect="light" :type="Number(row.abnormalFlag) === 1 ? 'danger' : 'info'">
              {{ Number(row.abnormalFlag) === 1 ? '异常' : '正常' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" fixed="right" width="220">
          <template #default="{ row }">
            <div class="row-actions">
              <el-button text type="primary" @click="goDetail(row.studentId)">详情</el-button>
              <el-button text type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button text :type="Number(row.status) === 1 ? 'danger' : 'success'" @click="toggleStatus(row)">
                {{ Number(row.status) === 1 ? '禁用' : '启用' }}
              </el-button>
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
          @change="applyQuery"
        />
      </div>
    </DataSection>

    <el-dialog v-model="dialogVisible" title="编辑学生" width="980px">
      <el-form :model="form" label-width="96px" class="student-form">
        <div class="form-block">
          <div class="block-title">基础信息</div>
          <div class="form-grid">
            <el-form-item label="录取编号"><el-input v-model="form.admissionNo" readonly class="readonly-input" /></el-form-item>
            <el-form-item label="学号">
              <div class="readonly-field">
                <el-input v-model="form.studentNo" readonly class="readonly-input" />
                <span class="field-hint">系统生成，不可编辑</span>
              </div>
            </el-form-item>
            <el-form-item label="姓名"><el-input v-model="form.name" readonly class="readonly-input" /></el-form-item>
            <el-form-item label="性别"><el-input v-model="form.gender" readonly class="readonly-input" /></el-form-item>
            <el-form-item label="身份证"><el-input v-model="form.idCard" readonly class="readonly-input" /></el-form-item>
            <el-form-item label="出生日期"><el-input :model-value="form.birthDate || '--'" readonly class="readonly-input" /></el-form-item>
            <el-form-item label="入学年份"><el-input :model-value="form.enrollmentYear || '--'" readonly class="readonly-input" /></el-form-item>
            <el-form-item label="录取类型"><el-input v-model="form.admissionType" readonly class="readonly-input" /></el-form-item>
          </div>
        </div>

        <div class="form-block">
          <div class="block-title">分配状态</div>
          <div class="form-grid">
            <el-form-item label="学院"><el-input v-model="form.collegeName" readonly class="readonly-input" /></el-form-item>
            <el-form-item label="专业"><el-input v-model="form.majorName" readonly class="readonly-input" /></el-form-item>
            <el-form-item label="班级"><el-input v-model="form.className" readonly class="readonly-input" /></el-form-item>
            <el-form-item label="宿舍"><el-input :model-value="form.dormInfo || '--'" readonly class="readonly-input" /></el-form-item>
            <el-form-item label="学籍状态">
              <el-select v-model="form.studentStatus">
                <el-option v-for="item in STUDENT_STATUS_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </div>
        </div>

        <div class="form-block">
          <div class="block-title">补充信息</div>
          <div class="form-note">导入基础字段和分配字段均只读展示，管理员仅维护补充信息与学籍状态。</div>
          <div class="form-grid">
            <el-form-item label="手机号"><el-input v-model="form.phone" /></el-form-item>
            <el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item>
            <el-form-item label="民族"><el-select v-model="form.nation" filterable allow-create default-first-option><el-option v-for="item in NATION_OPTIONS" :key="item" :label="item" :value="item" /></el-select></el-form-item>
            <el-form-item label="政治面貌"><el-select v-model="form.politicalStatus"><el-option v-for="item in POLITICAL_STATUS_OPTIONS" :key="item" :label="item" :value="item" /></el-select></el-form-item>
            <el-form-item label="籍贯"><el-input v-model="form.nativePlace" /></el-form-item>
            <el-form-item label="现住址"><ExpandableTextareaInput v-model="form.currentAddress" maxlength="255" show-word-limit placeholder="点击展开填写现住址" /></el-form-item>
            <el-form-item label="家庭地址"><ExpandableTextareaInput v-model="form.familyAddress" maxlength="255" show-word-limit placeholder="点击展开填写家庭地址" /></el-form-item>
            <el-form-item label="联系人"><el-input v-model="form.emergencyContactName" /></el-form-item>
            <el-form-item label="联系人关系"><ExpandableTextareaInput v-model="form.emergencyContactRelation" maxlength="50" show-word-limit placeholder="点击展开填写联系人关系" :min-rows="3" :max-rows="4" /></el-form-item>
            <el-form-item label="联系人电话"><el-input v-model="form.emergencyContactPhone" /></el-form-item>
            <el-form-item label="到校时间"><el-date-picker v-model="form.arrivalTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" /></el-form-item>
            <el-form-item label="到站"><ExpandableTextareaInput v-model="form.arrivalStation" maxlength="100" show-word-limit placeholder="点击展开填写到站信息" :min-rows="3" :max-rows="4" /></el-form-item>
            <el-form-item label="交通方式"><el-select v-model="form.transportType"><el-option v-for="item in TRANSPORT_OPTIONS" :key="item" :label="item" :value="item" /></el-select></el-form-item>
            <el-form-item label="接站"><el-radio-group v-model="form.needPickup"><el-radio-button v-for="item in PICKUP_OPTIONS" :key="item.value" :label="item.value">{{ item.label }}</el-radio-button></el-radio-group></el-form-item>
            <el-form-item label="健康备注"><ExpandableTextareaInput v-model="form.healthNote" maxlength="255" show-word-limit placeholder="点击展开填写健康备注" /></el-form-item>
          </div>
          <el-form-item label="备注"><ExpandableTextareaInput v-model="form.remark" maxlength="255" show-word-limit placeholder="点击展开填写备注" /></el-form-item>
        </div>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </AppLayout>
</template>

<style scoped>
.filter-form,
.form-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 4px 14px;
}

.filter-actions {
  align-items: flex-end;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
}

.row-actions {
  display: flex;
  align-items: center;
  gap: 4px;
}

:deep(.student-table .student-row-abnormal > td.el-table__cell) {
  background: rgba(254, 226, 226, 0.72) !important;
}

.student-form {
  display: grid;
  gap: 18px;
}

.form-block {
  border: 1px solid rgba(148, 163, 184, 0.16);
  border-radius: 16px;
  padding: 18px;
  background: rgba(248, 250, 252, 0.68);
}

.block-title {
  margin-bottom: 14px;
  color: var(--color-text);
  font-weight: 700;
}

.form-note {
  margin-bottom: 14px;
  border-radius: 14px;
  padding: 12px 14px;
  color: var(--color-text-soft);
  font-size: 13px;
  line-height: 1.7;
  background: rgba(238, 242, 255, 0.82);
}

.readonly-field {
  display: grid;
  gap: 6px;
  width: 100%;
}

.field-hint {
  color: var(--color-text-soft);
  font-size: 12px;
}

.readonly-input :deep(.el-input__wrapper) {
  background: rgba(241, 245, 249, 0.92);
  box-shadow: 0 0 0 1px rgba(203, 213, 225, 0.8) inset;
}

@media (max-width: 1100px) {
  .filter-form,
  .form-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 680px) {
  .filter-form,
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
