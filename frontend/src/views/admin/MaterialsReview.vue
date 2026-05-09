/**
 * 材料核验页(管理员端)。
 * 以可展开表格展示所有材料待审核的学生，展开后核验具体材料。
 * 主要接口：getStudents(materialCompleted=0)、getStudentMaterials、reviewMaterial
 */
<script setup>
import { onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import AppLayout from '../../components/AppLayout.vue';
import DataSection from '../../components/DataSection.vue';
import StatusTag from '../../components/StatusTag.vue';
import { exportMaterials, getStudentMaterials, getStudents } from '../../api/admin';
import { formatDateTime, getMaterialDisplayMeta, getMaterialFileText, yesNo } from '../../utils/status';

const router = useRouter();
const loading = ref(false);
const records = ref([]);
const total = ref(0);
const materialsMap = ref({});
const detailSortBy = ref('');
const detailSortOrder = ref('descending');

const query = reactive({
  keyword: '',
  materialCompleted: 0,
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
  if (!expandedRows.some((item) => item.studentId === row.studentId) || materialsMap.value[row.studentId]) {
    return;
  }
  materialsMap.value = {
    ...materialsMap.value,
    [row.studentId]: await getStudentMaterials(row.studentId),
  };
}

function sortedMaterials(studentId) {
  const materials = [...(materialsMap.value[studentId] || [])];
  if (!detailSortBy.value) {
    return materials;
  }
  const sorters = {
    materialStatus: (a, b) => String(a.materialStatus || '').localeCompare(String(b.materialStatus || '')),
    submitTime: (a, b) => String(a.submitTime || '').localeCompare(String(b.submitTime || '')),
    reviewTime: (a, b) => String(a.reviewTime || '').localeCompare(String(b.reviewTime || '')),
  };
  const sorter = sorters[detailSortBy.value];
  if (!sorter) {
    return materials;
  }
  materials.sort((a, b) => sorter(a, b));
  if (detailSortOrder.value === 'descending') {
    materials.reverse();
  }
  return materials;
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
  await exportMaterials({
    ...query,
    detailSortBy: detailSortBy.value || undefined,
    detailSortOrder: detailSortOrder.value || undefined,
  });
}

function materialStatusTagType(row) {
  return getMaterialDisplayMeta(row).type;
}

function materialStatusText(row) {
  return getMaterialDisplayMeta(row).text;
}

onMounted(loadData);
</script>

<template>
  <AppLayout role="ADMIN" role-label="管理员端">
    <template #hero>
      <h1 class="section-title">材料核验</h1>
      <p class="section-subtitle">当前无全局待核验材料接口，本页使用材料未完成学生列表并展开查看材料。</p>
    </template>

    <DataSection title="待处理学生" subtitle="数据来自 `/api/admin/students?materialCompleted=0`">
      <template #actions>
        <el-select v-model="detailSortBy" clearable placeholder="材料明细排序字段" style="width: 170px">
          <el-option label="材料状态" value="materialStatus" />
          <el-option label="提交时间" value="submitTime" />
          <el-option label="审核时间" value="reviewTime" />
        </el-select>
        <el-select v-model="detailSortOrder" style="width: 140px">
          <el-option label="降序" value="descending" />
          <el-option label="升序" value="ascending" />
        </el-select>
        <el-input v-model="query.keyword" clearable placeholder="搜索姓名 / 录取编号 / 学号" style="width: 260px" @keyup.enter="handleSearch" />
        <el-button @click="handleExport">导出材料明细</el-button>
        <el-button type="primary" @click="handleSearch">查询</el-button>
      </template>

        <el-table v-loading="loading" :data="records" stripe empty-text="暂无待核验学生" @expand-change="handleExpand" @sort-change="handleStudentSortChange">
        <el-table-column type="expand">
          <template #default="{ row }">
            <el-table :data="sortedMaterials(row.studentId)" size="small" empty-text="暂无材料数据">
              <el-table-column prop="materialName" label="材料名称" min-width="160" />
              <el-table-column prop="submitMode" label="提交方式" width="110" />
              <el-table-column label="必需" width="90"><template #default="{ row: item }">{{ yesNo(item.requiredFlag) }}</template></el-table-column>
              <el-table-column prop="materialStatus" label="状态" width="150">
                <template #default="{ row: item }">
                  <el-tag round effect="light" :type="materialStatusTagType(item)">
                    {{ materialStatusText(item) }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="submitTime" label="提交时间" min-width="160"><template #default="{ row: item }">{{ formatDateTime(item.submitTime) }}</template></el-table-column>
              <el-table-column prop="reviewTime" label="审核时间" min-width="160"><template #default="{ row: item }">{{ formatDateTime(item.reviewTime) }}</template></el-table-column>
              <el-table-column prop="reviewComment" label="核验意见" min-width="180" show-overflow-tooltip />
              <el-table-column label="关联文件" min-width="220"><template #default="{ row: item }">{{ getMaterialFileText(item) }}</template></el-table-column>
            </el-table>
          </template>
        </el-table-column>
        <el-table-column prop="admissionNo" label="录取编号" min-width="140" sortable="custom" />
        <el-table-column prop="name" label="姓名" width="110" sortable="custom" />
        <el-table-column prop="collegeName" label="学院" min-width="120" />
        <el-table-column prop="majorName" label="专业" min-width="130" />
        <el-table-column prop="className" label="班级" min-width="130" />
        <el-table-column prop="materialCompleted" label="材料状态" width="110"><template #default="{ row }"><StatusTag :value="row.materialCompleted" /></template></el-table-column>
        <el-table-column prop="currentStep" label="当前步骤" min-width="130" sortable="custom"><template #default="{ row }"><StatusTag :value="row.currentStep" category="step" /></template></el-table-column>
        <el-table-column label="操作" width="140">
          <template #default="{ row }">
            <el-button text type="primary" @click="router.push(`/admin/students/${row.studentId}`)">进入详情核验</el-button>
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
