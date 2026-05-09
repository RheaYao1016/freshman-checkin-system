/**
 * 统计分析页(管理员端)。
 * 展示全局统计卡片、学院报到率图表、报到漏斗图、
 * 材料审核堆叠图、发放环形图、异常学生列表。
 * 主要接口：getAdminOverview、getCollegeStatistics、getMaterialStatistics、
 * getIssuedItemStatistics、getAbnormalStudents
 */
<script setup>
import { computed, onMounted, ref } from 'vue';
import AppLayout from '../../components/AppLayout.vue';
import ChartCard from '../../components/ChartCard.vue';
import DataSection from '../../components/DataSection.vue';
import StatCard from '../../components/StatCard.vue';
import StatusTag from '../../components/StatusTag.vue';
import {
  getAbnormalStudents,
  getAdminOverview,
  getCollegeStatistics,
  getIssuedItemStatistics,
  getMaterialStatistics,
} from '../../api/statistics';
import {
  buildCollegeRateOption,
  buildFlowFunnelOption,
  buildFlowRows,
  buildIssueDonutOption,
  buildMaterialStackOption,
  hasPositiveValues,
} from '../../utils/chartOptions';

const loading = ref(false);
const overview = ref({});
const colleges = ref([]);
const materials = ref([]);
const issues = ref([]);
const abnormalStudents = ref([]);
const flowRows = computed(() => buildFlowRows(overview.value));

const cards = computed(() => [
  { title: '新生总数', value: `${overview.value.totalStudents ?? 0} 人`, subtitle: '全校导入新生', accent: 'blue' },
  { title: '信息填报', value: `${overview.value.infoCompletedCount ?? 0} 人`, subtitle: '已完成填报', accent: 'purple' },
  { title: '最终报到', value: `${overview.value.finalCheckedCount ?? 0} 人`, subtitle: `报到率 ${overview.value.finalRate ?? 0}%`, accent: 'green' },
  { title: '异常学生', value: `${overview.value.abnormalCount ?? 0} 人`, subtitle: '需人工处理', accent: 'red' },
]);

const collegeOption = computed(() => buildCollegeRateOption(colleges.value));
const materialOption = computed(() => buildMaterialStackOption(materials.value));
const issueOption = computed(() => buildIssueDonutOption(issues.value));
const flowOption = computed(() => buildFlowFunnelOption(flowRows.value));

const collegeChartEmpty = computed(() => !colleges.value.length);
const materialChartEmpty = computed(
  () => !materials.value.length || !hasPositiveValues(materials.value.flatMap((item) => [item.approvedCount, item.pendingCount, item.rejectedCount])),
);
const issueChartEmpty = computed(
  () => !issues.value.length || !hasPositiveValues(issues.value.flatMap((item) => [item.issuedCount, item.pendingCount])),
);
const flowChartEmpty = computed(() => !hasPositiveValues(flowRows.value.map((item) => item.value)));

async function loadData() {
  loading.value = true;
  try {
    const [overviewRes, collegeRes, materialRes, issueRes, abnormalRes] = await Promise.all([
      getAdminOverview(),
      getCollegeStatistics(),
      getMaterialStatistics(),
      getIssuedItemStatistics(),
      getAbnormalStudents(),
    ]);
    overview.value = overviewRes || {};
    colleges.value = Array.isArray(collegeRes) ? collegeRes : [];
    materials.value = Array.isArray(materialRes) ? materialRes : [];
    issues.value = Array.isArray(issueRes) ? issueRes : [];
    abnormalStudents.value = Array.isArray(abnormalRes) ? abnormalRes : [];
  } finally {
    loading.value = false;
  }
}

onMounted(loadData);
</script>

<template>
  <AppLayout role="ADMIN" role-label="管理员端">
    <template #hero>
      <h1 class="section-title">统计分析</h1>
      <p class="section-subtitle">使用真实统计接口展示学院报到率、材料状态、发放事项和异常学生。</p>
    </template>

    <section v-loading="loading" class="statistics-page">
      <div class="stats-grid">
        <StatCard v-for="card in cards" :key="card.title" v-bind="card" />
      </div>

      <div class="chart-grid">
        <ChartCard title="学院报到率" subtitle="横向对比各学院最终报到率" :option="collegeOption" :loading="loading" :empty="collegeChartEmpty" />
        <ChartCard title="报到流程漏斗" subtitle="全校报到流程节点完成人数" :option="flowOption" :loading="loading" :empty="flowChartEmpty" />
        <ChartCard title="材料状态统计" subtitle="按材料类型展示通过、待处理和驳回数量" :option="materialOption" :loading="loading" :empty="materialChartEmpty" />
        <ChartCard title="发放事项统计" subtitle="汇总所有事项的已发放与待发放占比" :option="issueOption" :loading="loading" :empty="issueChartEmpty" />
      </div>

      <DataSection title="异常学生列表" subtitle="数据来自 `/api/admin/statistics/abnormal`">
        <el-table :data="abnormalStudents" stripe empty-text="暂无异常学生">
          <el-table-column prop="admissionNo" label="录取编号" min-width="140" />
          <el-table-column prop="studentNo" label="学号" min-width="120" />
          <el-table-column prop="name" label="姓名" width="110" />
          <el-table-column prop="className" label="班级" min-width="130" />
          <el-table-column label="当前步骤" min-width="130"><template #default="{ row }"><StatusTag :value="row.currentStep" category="step" /></template></el-table-column>
          <el-table-column prop="abnormalReason" label="异常原因" min-width="180" show-overflow-tooltip />
        </el-table>
      </DataSection>
    </section>
  </AppLayout>
</template>

<style scoped>
.statistics-page {
  display: grid;
  gap: 18px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 18px;
}

.chart-grid {
  display: grid;
  grid-template-columns: 1fr;
  gap: 18px;
}

@media (max-width: 980px) {
  .stats-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
