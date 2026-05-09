/**
 * 操作日志页(管理员端)。
 * 按操作人、角色、模块、类型、结果等多条件筛选和查看，支持排序和导出。
 * 主要接口：getOperationLogs、exportOperationLogs
 */
<script setup>
import { onMounted, reactive, ref } from 'vue';
import AppLayout from '../../components/AppLayout.vue';
import DataSection from '../../components/DataSection.vue';
import { exportOperationLogs, getOperationLogs } from '../../api/admin';
import {
  formatDateTime,
  getOperationModuleMeta,
  getOperationResultMeta,
  getOperationTypeMeta,
  getOperatorRoleMeta,
} from '../../utils/status';

const roleOptions = [
  { label: '全部', value: '' },
  { label: '管理员', value: 'ADMIN' },
  { label: '辅导员', value: 'COUNSELOR' },
  { label: '学生', value: 'STUDENT' },
];

const moduleOptions = [
  { label: '全部模块', value: '' },
  { label: '新生管理', value: 'STUDENT' },
  { label: '学生资料', value: 'STUDENT_PROFILE' },
  { label: '辅导员学生', value: 'COUNSELOR_STUDENT' },
  { label: '材料核验', value: 'MATERIAL_REVIEW' },
  { label: '材料文件', value: 'MATERIAL_FILE' },
  { label: '发放事项', value: 'ITEM_ISSUE' },
  { label: '报到处理', value: 'CHECKIN' },
  { label: '导入导出', value: 'IMPORT' },
];

const resultOptions = [
  { label: '全部', value: '' },
  { label: '成功', value: 'SUCCESS' },
  { label: '失败', value: 'FAIL' },
];

const operationTypeOptions = [
  { label: '全部动作', value: '' },
  { label: '新增学生', value: 'CREATE_STUDENT' },
  { label: '编辑学生', value: 'UPDATE_STUDENT' },
  { label: '启用学生', value: 'ENABLE_STUDENT' },
  { label: '禁用学生', value: 'DISABLE_STUDENT' },
  { label: '导入学生', value: 'IMPORT_STUDENT' },
  { label: '材料通过', value: 'REVIEW_APPROVED' },
  { label: '材料驳回', value: 'REVIEW_REJECT' },
  { label: '恢复待核验', value: 'RESTORE_MATERIAL' },
  { label: '发放事项', value: 'ISSUE_ITEM' },
  { label: '确认缴费', value: 'CONFIRM_PAY' },
  { label: '确认注册', value: 'CONFIRM_REGISTER' },
  { label: '最终报到', value: 'FINAL_CHECKIN' },
  { label: '学生更新资料', value: 'UPDATE_PROFILE' },
  { label: '辅导员编辑学生资料', value: 'UPDATE_STUDENT_PROFILE' },
  { label: '上传材料文件', value: 'UPLOAD_FILE' },
];

const loading = ref(false);
const records = ref([]);
const total = ref(0);
const query = reactive({
  operatorName: '',
  operatorRole: '',
  module: '',
  operationType: '',
  result: '',
  keyword: '',
  sortBy: '',
  sortOrder: '',
  pageNum: 1,
  pageSize: 10,
});

async function loadData() {
  loading.value = true;
  try {
    const data = await getOperationLogs(query);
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
    operatorName: '',
    operatorRole: '',
    module: '',
    operationType: '',
    result: '',
    keyword: '',
    sortBy: '',
    sortOrder: '',
    pageNum: 1,
    pageSize: 10,
  });
  loadData();
}

function handleSortChange({ prop, order }) {
  query.sortBy = order ? prop : '';
  query.sortOrder = order || '';
  query.pageNum = 1;
  loadData();
}

async function handleExport() {
  await exportOperationLogs(query);
}

onMounted(loadData);
</script>

<template>
  <AppLayout role="ADMIN" role-label="管理员端">
    <template #hero>
      <h1 class="section-title">操作日志</h1>
      <p class="section-subtitle">查询系统内的关键业务操作记录，辅助追踪导入、审核、发放和账号管理动作。</p>
    </template>

    <DataSection title="筛选条件" subtitle="按操作者、模块、结果和关键字组合查询">
      <el-form :model="query" label-width="84px" class="filter-form">
        <el-form-item label="操作者">
          <el-input v-model="query.operatorName" clearable placeholder="请输入操作者姓名" />
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="query.operatorRole" placeholder="全部角色">
            <el-option
              v-for="item in roleOptions"
              :key="item.value || 'all-role'"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="模块">
          <el-select v-model="query.module" placeholder="全部模块">
            <el-option
              v-for="item in moduleOptions"
              :key="item.value || 'all-module'"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="结果">
          <el-select v-model="query.result" placeholder="全部结果">
            <el-option
              v-for="item in resultOptions"
              :key="item.value || 'all-result'"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="动作">
          <el-select v-model="query.operationType" placeholder="全部动作">
            <el-option
              v-for="item in operationTypeOptions"
              :key="item.value || 'all-type'"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="关键字">
          <el-input v-model="query.keyword" clearable placeholder="描述 / URI / 错误信息" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item class="filter-actions-row">
          <div class="filter-action-bar">
            <el-button type="primary" @click="handleSearch">查询</el-button>
            <el-button @click="resetQuery">重置</el-button>
            <el-button @click="handleExport">导出当前筛选</el-button>
          </div>
        </el-form-item>
      </el-form>
    </DataSection>

    <DataSection v-loading="loading" title="日志列表" subtitle="数据来自 `/api/admin/logs`">
      <el-table :data="records" stripe empty-text="暂无日志" @sort-change="handleSortChange">
        <el-table-column prop="operationTime" label="时间" min-width="170" sortable="custom">
          <template #default="{ row }">{{ formatDateTime(row.operationTime) }}</template>
        </el-table-column>
        <el-table-column prop="operatorName" label="操作者" width="120" />
        <el-table-column prop="operatorRole" label="角色" width="110" sortable="custom">
          <template #default="{ row }">
            <el-tag round effect="light" :type="getOperatorRoleMeta(row.operatorRole).type">
              {{ getOperatorRoleMeta(row.operatorRole).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="module" label="模块" width="120">
          <template #default="{ row }">
            <el-tag round effect="light" :type="getOperationModuleMeta(row.module).type">
              {{ getOperationModuleMeta(row.module).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="operationType" label="动作" min-width="150" sortable="custom">
          <template #default="{ row }">
            <el-tooltip :content="row.operationType || '--'" placement="top">
              <div class="log-action-cell">
                <el-tag round effect="light" :type="getOperationTypeMeta(row.operationType).type">
                  {{ getOperationTypeMeta(row.operationType).text }}
                </el-tag>
                <span class="log-action-code">{{ row.operationType || '--' }}</span>
              </div>
            </el-tooltip>
          </template>
        </el-table-column>
        <el-table-column prop="operationDesc" label="描述" min-width="220" show-overflow-tooltip />
        <el-table-column prop="requestUri" label="请求 URI" min-width="180" show-overflow-tooltip />
        <el-table-column prop="result" label="结果" width="90" sortable="custom">
          <template #default="{ row }">
            <el-tag round effect="light" :type="getOperationResultMeta(row.result).type">
              {{ getOperationResultMeta(row.result).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="errorMessage" label="错误信息" min-width="180" show-overflow-tooltip />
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
.filter-form {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 4px 14px;
}

.filter-actions-row {
  grid-column: 1 / -1;
  margin-bottom: 0;
}

.filter-action-bar {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  width: 100%;
}

.log-action-cell {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 4px;
}

.log-action-code {
  font-size: 12px;
  line-height: 1.2;
  color: var(--el-text-color-secondary);
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
}

@media (max-width: 960px) {
  .filter-form {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .filter-form {
    grid-template-columns: 1fr;
  }

  .filter-action-bar {
    justify-content: flex-start;
  }
}
</style>
