/**
 * 发放事项页(管理员端)。
 * 以可展开表格展示未完成发放的学生，展开后可执行发放操作。
 * 主要接口：getStudents(itemsIssued=0)、getStudentIssuedItems、issueItem
 */
<script setup>
import { onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import AppLayout from '../../components/AppLayout.vue';
import DataSection from '../../components/DataSection.vue';
import StatusTag from '../../components/StatusTag.vue';
import { exportIssuedItems, getStudentIssuedItems, getStudents } from '../../api/admin';
import { formatDateTime } from '../../utils/status';

const router = useRouter();
const loading = ref(false);
const records = ref([]);
const total = ref(0);
const issueMap = ref({});
const detailSortBy = ref('');
const detailSortOrder = ref('descending');

const query = reactive({
  keyword: '',
  itemsIssued: 0,
  sortBy: '',
  sortOrder: '',
  pageNum: 1,
  pageSize: 10,
});

async function loadData() {
  loading.value = true;
  try {
    const data = await getStudents({ ...query });
    records.value = data?.records || [];
    total.value = Number(data?.total || 0);
    query.pageNum = Number(data?.pageNum || query.pageNum);
    query.pageSize = Number(data?.pageSize || query.pageSize);
  } finally {
    loading.value = false;
  }
}

async function handleExpand(row, expandedRows) {
  if (!expandedRows.some((item) => item.studentId === row.studentId) || issueMap.value[row.studentId]) {
    return;
  }
  issueMap.value = {
    ...issueMap.value,
    [row.studentId]: await getStudentIssuedItems(row.studentId),
  };
}

function sortedItems(studentId) {
  const items = [...(issueMap.value[studentId] || [])];
  if (!detailSortBy.value) {
    return items;
  }
  const sorters = {
    issueStatus: (a, b) => String(a.issueStatus || '').localeCompare(String(b.issueStatus || '')),
    issueTime: (a, b) => String(a.issueTime || '').localeCompare(String(b.issueTime || '')),
  };
  const sorter = sorters[detailSortBy.value];
  if (!sorter) {
    return items;
  }
  items.sort((a, b) => sorter(a, b));
  if (detailSortOrder.value === 'descending') {
    items.reverse();
  }
  return items;
}

function handleSearch() {
  query.pageNum = 1;
  loadData();
}

function handleStudentSortChange({ prop, order }) {
  query.sortBy = order ? prop : '';
  query.sortOrder = order || '';
  query.pageNum = 1;
  loadData();
}

async function handleExport() {
  await exportIssuedItems({
    ...query,
    detailSortBy: detailSortBy.value || undefined,
    detailSortOrder: detailSortOrder.value || undefined,
  });
}

onMounted(loadData);
</script>

<template>
  <AppLayout role="ADMIN" role-label="管理员端">
    <template #hero>
      <h1 class="section-title">发放事项</h1>
      <p class="section-subtitle">当前无全局待发放事项接口，本页使用发放未完成学生列表并展开查看事项。</p>
    </template>

    <DataSection title="待发放学生" subtitle="数据来自 `/api/admin/students?itemsIssued=0`">
      <template #actions>
        <el-select v-model="detailSortBy" clearable placeholder="事项明细排序字段" style="width: 170px">
          <el-option label="发放状态" value="issueStatus" />
          <el-option label="发放时间" value="issueTime" />
        </el-select>
        <el-select v-model="detailSortOrder" style="width: 140px">
          <el-option label="降序" value="descending" />
          <el-option label="升序" value="ascending" />
        </el-select>
        <el-input v-model="query.keyword" clearable placeholder="搜索姓名 / 录取编号 / 学号" style="width: 260px" @keyup.enter="handleSearch" />
        <el-button @click="handleExport">导出发放明细</el-button>
        <el-button type="primary" @click="handleSearch">查询</el-button>
      </template>

      <el-table v-loading="loading" :data="records" stripe empty-text="暂无待发放学生" @expand-change="handleExpand" @sort-change="handleStudentSortChange">
        <el-table-column type="expand">
          <template #default="{ row }">
            <el-table :data="sortedItems(row.studentId)" size="small" empty-text="暂无发放事项">
              <el-table-column prop="itemName" label="事项" min-width="150" />
              <el-table-column prop="itemCode" label="编码" min-width="130" />
              <el-table-column prop="itemIdentifier" label="编号" min-width="140" />
              <el-table-column prop="issueStatus" label="状态" width="120"><template #default="{ row: item }"><StatusTag :value="item.issueStatus" category="issue" /></template></el-table-column>
              <el-table-column prop="issueTime" label="发放时间" min-width="160"><template #default="{ row: item }">{{ formatDateTime(item.issueTime) }}</template></el-table-column>
            </el-table>
          </template>
        </el-table-column>
        <el-table-column prop="admissionNo" label="录取编号" min-width="140" sortable="custom" />
        <el-table-column prop="name" label="姓名" width="110" sortable="custom" />
        <el-table-column prop="collegeName" label="学院" min-width="120" />
        <el-table-column prop="className" label="班级" min-width="130" />
        <el-table-column prop="itemsIssued" label="发放状态" width="110"><template #default="{ row }"><StatusTag :value="row.itemsIssued" /></template></el-table-column>
        <el-table-column prop="currentStep" label="当前步骤" min-width="130" sortable="custom"><template #default="{ row }"><StatusTag :value="row.currentStep" category="step" /></template></el-table-column>
        <el-table-column label="操作" width="140">
          <template #default="{ row }">
            <el-button text type="primary" @click="router.push(`/admin/students/${row.studentId}`)">进入详情发放</el-button>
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
  </AppLayout>
</template>

<style scoped>
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
}
</style>
