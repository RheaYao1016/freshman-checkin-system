/**
 * 报到处理页(管理员端)。
 * 分Tab管理：待缴费/待注册/待发放/待最终报到/异常，
 * 每个Tab展示对应状态的学生列表并支持快捷操作。
 * 主要接口：getStudents(按状态筛选)、confirmPay、confirmRegister、finalCheckin
 */
<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import AppLayout from '../../components/AppLayout.vue';
import DataSection from '../../components/DataSection.vue';
import StatusTag from '../../components/StatusTag.vue';
import { confirmPay, confirmRegister, exportCheckin, getStudents } from '../../api/admin';
import { getCheckinActionState } from '../../utils/checkin';

const router = useRouter();
const activeTab = ref('pay');
const loading = ref(false);
const records = ref([]);
const total = ref(0);

const query = reactive({
  keyword: '',
  sortBy: '',
  sortOrder: '',
  pageNum: 1,
  pageSize: 10,
});

const tabFilters = {
  pay: { paid: 0 },
  register: { registered: 0 },
  items: { itemsIssued: 0 },
  final: { finalChecked: 0 },
  abnormal: { abnormalFlag: 1 },
};

const tabTitle = computed(() => ({
  pay: '待缴费',
  register: '待注册',
  items: '待发放',
  final: '待最终报到',
  abnormal: '异常学生',
}[activeTab.value]));

async function loadData() {
  loading.value = true;
  try {
    const data = await getStudents({ ...query, ...tabFilters[activeTab.value] });
    records.value = data?.records || [];
    total.value = Number(data?.total || 0);
    query.pageNum = Number(data?.pageNum || query.pageNum);
    query.pageSize = Number(data?.pageSize || query.pageSize);
  } finally {
    loading.value = false;
  }
}

function handleSearch() {
  query.pageNum = 1;
  loadData();
}

function handleSortChange({ prop, order }) {
  query.sortBy = order ? prop : '';
  query.sortOrder = order || '';
  query.pageNum = 1;
  loadData();
}

async function handlePay(row) {
  await ElMessageBox.confirm(`确认学生「${row.name}」已缴费？`, '缴费确认', { type: 'warning' });
  await confirmPay(row.studentId);
  ElMessage.success('缴费已确认');
  await loadData();
}

async function handleRegister(row) {
  await ElMessageBox.confirm(`确认学生「${row.name}」已注册？`, '注册确认', { type: 'warning' });
  await confirmRegister(row.studentId);
  ElMessage.success('注册已确认');
  await loadData();
}

async function handleExport() {
  await exportCheckin({ ...query, ...tabFilters[activeTab.value] });
}

function actionState(row) {
  return getCheckinActionState(row);
}

watch(activeTab, () => {
  query.pageNum = 1;
  loadData();
});

onMounted(loadData);
</script>

<template>
  <AppLayout role="ADMIN" role-label="管理员端">
    <template #hero>
      <h1 class="section-title">报到处理</h1>
      <p class="section-subtitle">按流程节点筛选待处理学生，缴费和注册可在列表确认，最终报到进入详情处理。</p>
    </template>

    <DataSection :title="tabTitle" subtitle="列表数据来自 `/api/admin/students` 的不同筛选条件">
      <template #actions>
        <el-input v-model="query.keyword" clearable placeholder="搜索姓名 / 录取编号 / 学号" style="width: 260px" @keyup.enter="handleSearch" />
        <el-button @click="handleExport">导出当前筛选</el-button>
        <el-button type="primary" @click="handleSearch">查询</el-button>
      </template>

      <el-tabs v-model="activeTab">
        <el-tab-pane label="待缴费" name="pay" />
        <el-tab-pane label="待注册" name="register" />
        <el-tab-pane label="待发放" name="items" />
        <el-tab-pane label="待最终报到" name="final" />
        <el-tab-pane label="异常学生" name="abnormal" />
      </el-tabs>

      <el-table v-loading="loading" :data="records" stripe empty-text="暂无待处理学生" @sort-change="handleSortChange">
        <el-table-column prop="admissionNo" label="录取编号" min-width="140" sortable="custom" />
        <el-table-column prop="studentNo" label="学号" min-width="120" sortable="custom" />
        <el-table-column prop="name" label="姓名" width="110" sortable="custom" />
        <el-table-column prop="collegeName" label="学院" min-width="120" />
        <el-table-column prop="className" label="班级" min-width="130" />
        <el-table-column label="凭证" width="110">
          <template #default="{ row }">
            <el-tag round effect="light" :type="row.paymentSubmitted === 1 ? 'primary' : 'info'">
              {{ row.paymentSubmitted === 1 ? '已提交' : '未提交' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="paid" label="缴费" width="90" sortable="custom"><template #default="{ row }"><StatusTag :value="row.paid" /></template></el-table-column>
        <el-table-column prop="registered" label="注册" width="90" sortable="custom"><template #default="{ row }"><StatusTag :value="row.registered" /></template></el-table-column>
        <el-table-column label="发放" width="90"><template #default="{ row }"><StatusTag :value="row.itemsIssued" /></template></el-table-column>
        <el-table-column prop="finalChecked" label="最终" width="90" sortable="custom"><template #default="{ row }"><StatusTag :value="row.finalChecked" /></template></el-table-column>
        <el-table-column prop="abnormalFlag" label="异常" width="90" sortable="custom"><template #default="{ row }"><el-tag round effect="light" :type="Number(row.abnormalFlag) === 1 ? 'danger' : 'info'">{{ Number(row.abnormalFlag) === 1 ? '异常' : '正常' }}</el-tag></template></el-table-column>
        <el-table-column prop="abnormalReason" label="异常原因" min-width="220" show-overflow-tooltip />
        <el-table-column prop="currentStep" label="当前步骤" min-width="130" sortable="custom"><template #default="{ row }"><StatusTag :value="row.currentStep" category="step" /></template></el-table-column>
        <el-table-column label="操作" fixed="right" width="180">
          <template #default="{ row }">
            <div class="table-action-group table-action-group--stack">
              <el-tooltip v-if="row.paid === 0" :disabled="actionState(row).confirmPay.enabled" :content="actionState(row).confirmPay.reason" placement="left">
                <span>
                  <el-button text type="warning" :disabled="!actionState(row).confirmPay.enabled" @click="handlePay(row)">确认缴费</el-button>
                </span>
              </el-tooltip>
              <el-tooltip v-if="row.registered === 0" :disabled="actionState(row).confirmRegister.enabled" :content="actionState(row).confirmRegister.reason" placement="left">
                <span>
                  <el-button text type="primary" :disabled="!actionState(row).confirmRegister.enabled" @click="handleRegister(row)">确认注册</el-button>
                </span>
              </el-tooltip>
              <el-button text type="success" @click="router.push(`/admin/students/${row.studentId}`)">详情处理</el-button>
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
  </AppLayout>
</template>

<style scoped>
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
}
</style>
