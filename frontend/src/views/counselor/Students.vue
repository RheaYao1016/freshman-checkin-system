/**
 * 本班学生管理页(辅导员端)。
 * 只能查看自己负责班级的学生列表，支持筛选、排序、导出。
 * 注意：辅导员只能查看本班学生，权限小于管理员(管理员可看全校)。
 * 主要接口：getStudents(带班级范围参数)
 */
<script setup>
import { onMounted, reactive, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import AppLayout from '../../components/AppLayout.vue';
import DataSection from '../../components/DataSection.vue';
import StatusTag from '../../components/StatusTag.vue';
import { exportStudents, getClasses, getStudents } from '../../api/counselor';
import { getStudentStatusMeta } from '../../utils/status';

const route = useRoute();
const router = useRouter();
const loading = ref(false);
const classesLoading = ref(false);
const records = ref([]);
const classes = ref([]);
const total = ref(0);
const STUDENT_STATUS_OPTIONS = [
  { label: '未报到', value: 'ADMITTED' },
  { label: '已报到在读', value: 'CHECKED_IN' },
  { label: '休学', value: 'SUSPENDED' },
  { label: '退学', value: 'LEFT' },
];

const query = reactive({
  keyword: '',
  classId: '',
  studentStatus: '',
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
      .map(([key, value]) => ([key, ['pageNum', 'pageSize'].includes(key) ? Number(value) : value])),
  );
}

async function loadClasses() {
  classesLoading.value = true;
  try {
    const data = await getClasses();
    classes.value = Array.isArray(data) ? data : [];
  } finally {
    classesLoading.value = false;
  }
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

function applyQuery() {
  router.push({ path: '/counselor/students', query: buildParams() });
}

function handleSearch() {
  query.pageNum = 1;
  applyQuery();
}

function resetFilters() {
    Object.assign(query, {
      keyword: '',
      classId: '',
      studentStatus: '',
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

async function handleExport() {
  await exportStudents(buildParams());
}

function goDetail(id) {
  router.push(`/counselor/students/${id}`);
}

function studentStatusText(value) {
  return getStudentStatusMeta(value).text;
}

function studentStatusTagType(value) {
  return getStudentStatusMeta(value).type;
}

watch(
  () => route.query,
  () => {
    normalizeQuery();
    loadData();
  },
  { deep: true },
);

onMounted(() => {
  normalizeQuery();
  loadClasses();
  loadData();
});
</script>

<template>
  <AppLayout role="COUNSELOR" role-label="辅导员端">
    <template #hero>
      <h1 class="section-title">本班学生</h1>
      <p class="section-subtitle">按班级、学籍状态和报到节点筛选本人负责学生，列表默认按班级、学号、录取编号排序。</p>
    </template>

    <DataSection title="学生筛选" subtitle="班级选项来自 `/api/counselor/classes`">
      <el-form :model="query" label-width="88px" class="filter-form">
        <el-form-item label="关键字">
          <el-input v-model="query.keyword" clearable placeholder="姓名 / 录取编号 / 学号" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="班级">
          <el-select v-model="query.classId" clearable filterable :loading="classesLoading" placeholder="全部班级">
            <el-option v-for="item in classes" :key="item.classId" :label="item.className" :value="String(item.classId)" />
          </el-select>
        </el-form-item>
        <el-form-item label="学籍状态">
          <el-select v-model="query.studentStatus" clearable placeholder="全部">
            <el-option v-for="item in STUDENT_STATUS_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="材料"><el-select v-model="query.materialCompleted" clearable placeholder="全部"><el-option label="已完成" value="1" /><el-option label="未完成" value="0" /></el-select></el-form-item>
        <el-form-item label="缴费"><el-select v-model="query.paid" clearable placeholder="全部"><el-option label="已缴费" value="1" /><el-option label="未缴费" value="0" /></el-select></el-form-item>
        <el-form-item label="注册"><el-select v-model="query.registered" clearable placeholder="全部"><el-option label="已注册" value="1" /><el-option label="未注册" value="0" /></el-select></el-form-item>
        <el-form-item label="发放事项"><el-select v-model="query.itemsIssued" clearable placeholder="全部"><el-option label="已完成" value="1" /><el-option label="未完成" value="0" /></el-select></el-form-item>
        <el-form-item label="最终报到"><el-select v-model="query.finalChecked" clearable placeholder="全部"><el-option label="已报到" value="1" /><el-option label="未报到" value="0" /></el-select></el-form-item>
        <el-form-item label="异常"><el-select v-model="query.abnormalFlag" clearable placeholder="全部"><el-option label="异常" value="1" /><el-option label="正常" value="0" /></el-select></el-form-item>
        <el-form-item class="filter-actions">
          <el-button @click="handleExport">导出当前筛选</el-button>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="resetFilters">重置</el-button>
        </el-form-item>
      </el-form>
    </DataSection>

    <DataSection v-loading="loading" title="学生列表" subtitle="数据来自 `/api/counselor/students`">
      <el-table :data="records" stripe empty-text="暂无学生数据" @sort-change="handleSortChange">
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
        <el-table-column prop="gender" label="性别" width="80" />
        <el-table-column prop="collegeName" label="学院" min-width="120" />
        <el-table-column prop="majorName" label="专业" min-width="130" />
        <el-table-column prop="className" label="班级" min-width="130" />
        <el-table-column prop="dormInfo" label="宿舍" min-width="120" />
        <el-table-column label="材料" width="90"><template #default="{ row }"><StatusTag :value="row.materialCompleted" /></template></el-table-column>
        <el-table-column label="缴费" width="90"><template #default="{ row }"><StatusTag :value="row.paid" /></template></el-table-column>
        <el-table-column label="注册" width="90"><template #default="{ row }"><StatusTag :value="row.registered" /></template></el-table-column>
        <el-table-column label="发放" width="90"><template #default="{ row }"><StatusTag :value="row.itemsIssued" /></template></el-table-column>
        <el-table-column prop="finalChecked" label="最终" width="90" sortable="custom"><template #default="{ row }"><StatusTag :value="row.finalChecked" /></template></el-table-column>
        <el-table-column prop="currentStep" label="当前步骤" min-width="130" sortable="custom"><template #default="{ row }"><StatusTag :value="row.currentStep" category="step" /></template></el-table-column>
        <el-table-column prop="abnormalFlag" label="异常" width="90" sortable="custom"><template #default="{ row }"><StatusTag :value="row.abnormalFlag" /></template></el-table-column>
        <el-table-column label="操作" fixed="right" width="110">
          <template #default="{ row }">
            <el-button text type="primary" @click="goDetail(row.studentId)">查看详情</el-button>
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
  </AppLayout>
</template>

<style scoped>
.filter-form {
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

@media (max-width: 1100px) {
  .filter-form {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 680px) {
  .filter-form {
    grid-template-columns: 1fr;
  }
}
</style>
