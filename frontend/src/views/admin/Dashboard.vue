/**
 * 管理员工作台首页。
 * 展示全局统计概览(指标卡 + 比率指标)、学院报到率柱状图、
 * 材料统计堆叠图、发放环形图、报到漏斗图、异常学生列表、最新操作日志。
 * 主要接口：getAdminOverview、getCollegeStatistics、getMaterialStatistics、
 * getIssuedItemStatistics、getAbnormalStudents
 */
<script setup>
import { computed, onMounted, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { useRouter } from 'vue-router';
import AppLayout from '../../components/AppLayout.vue';
import ChartCard from '../../components/ChartCard.vue';
import StatCard from '../../components/StatCard.vue';
import { getStudents } from '../../api/admin';
import {
  getAbnormalStudents,
  getAdminOverview,
  getCollegeStatistics,
  getIssuedItemStatistics,
  getMaterialStatistics,
} from '../../api/statistics';
import { getUsername } from '../../utils/auth';
import {
  buildCollegeCompositionOption,
  buildCollegeRateOption,
  buildFlowFunnelOption,
  buildFlowRows,
  buildIssueDonutOption,
  buildMaterialStackOption,
  hasPositiveValues,
  toNumber,
} from '../../utils/chartOptions';

const loading = ref(false);
const router = useRouter();
const overview = ref({});
const collegeStatistics = ref([]);
const materialStatistics = ref([]);
const issuedItemStatistics = ref([]);
const abnormalStudents = ref([]);
const studentPage = ref({ records: [], total: 0 });

const pendingMaterials = computed(() =>
  materialStatistics.value.reduce((sum, item) => sum + Number(item.pendingCount || 0), 0),
);

const flowRows = computed(() => buildFlowRows(overview.value));
const collegeChartEmpty = computed(() => !collegeStatistics.value.length);
const materialChartEmpty = computed(
  () =>
    !materialStatistics.value.length ||
    !hasPositiveValues(materialStatistics.value.flatMap((item) => [item.approvedCount, item.pendingCount, item.rejectedCount])),
);
const issueChartEmpty = computed(
  () => !issuedItemStatistics.value.length || !hasPositiveValues(issuedItemStatistics.value.flatMap((item) => [item.issuedCount, item.pendingCount])),
);
const flowChartEmpty = computed(() => !hasPositiveValues(flowRows.value.map((item) => item.value)));

const topCards = computed(() => [
  { title: '新生总人数', value: `${overview.value.totalStudents ?? 0} 人`, subtitle: '全校迎新总规模', accent: 'blue', to: '/admin/students' },
  { title: '已报到人数', value: `${overview.value.finalCheckedCount ?? 0} 人`, subtitle: `最终报到率 ${overview.value.finalRate ?? 0}%`, accent: 'purple', to: '/admin/students?finalChecked=1' },
  { title: '材料待核验项', value: `${pendingMaterials.value} 项`, subtitle: '根据材料统计接口聚合', accent: 'orange', to: '/admin/materials' },
  { title: '异常学生数', value: `${overview.value.abnormalCount ?? 0} 人`, subtitle: '优先处理异常链路', accent: 'red', to: '/admin/students?abnormalFlag=1' },
]);

const indicatorCards = computed(() => {
  const total = overview.value.totalStudents || 0;
  const safeRate = (count) => (total ? `${(((count || 0) / total) * 100).toFixed(2)}%` : '--');
  const issueRate = (code) => {
    const item = issuedItemStatistics.value.find((entry) => entry.itemCode === code);
    return item && total ? `${((toNumber(item.issuedCount) / total) * 100).toFixed(2)}%` : '--';
  };

  return [
    { title: '信息填报率', value: safeRate(overview.value.infoCompletedCount) },
    { title: '材料完成率', value: safeRate(overview.value.materialCompletedCount) },
    { title: '校园卡发放率', value: issueRate('CAMPUS_CARD') },
    { title: '宿舍钥匙发放率', value: issueRate('DORM_KEY') },
  ];
});

const collegeOption = computed(() => buildCollegeRateOption(collegeStatistics.value));
const collegeCompositionOption = computed(() => buildCollegeCompositionOption(collegeStatistics.value));
const materialsOption = computed(() => buildMaterialStackOption(materialStatistics.value));
const issueOption = computed(() => buildIssueDonutOption(issuedItemStatistics.value));
const flowOption = computed(() => buildFlowFunnelOption(flowRows.value));
const sidebarLinks = [
  { label: '批量导入新生', to: '/admin/import-export' },
  { label: '数据导出', to: '/admin/import-export' },
  { label: '报到处理', to: '/admin/checkin' },
  { label: '通知公告', to: '/admin/logs' },
  { label: '新生管理', to: '/admin/students' },
  { label: '材料核验', to: '/admin/materials' },
  { label: '发放事项', to: '/admin/issued-items' },
  { label: '统计分析', to: '/admin/statistics' },
];

const quickItems = computed(() => [
  { label: '材料待核验', value: `${pendingMaterials.value} 项` },
  { label: '校园卡待发放', value: `${issuedItemStatistics.value.find((item) => item.itemCode === 'CAMPUS_CARD')?.pendingCount ?? '--'} 张` },
  { label: '宿舍钥匙待发放', value: `${issuedItemStatistics.value.find((item) => item.itemCode === 'DORM_KEY')?.pendingCount ?? '--'} 把` },
  { label: '异常学生处理', value: `${overview.value.abnormalCount ?? 0} 人` },
]);

function stepText(step) {
  return (
    {
      NOT_STARTED: '未开始',
      INFO_COMPLETED: '待核验材料',
      MATERIAL_COMPLETED: '待缴费',
      PAID: '待注册',
      REGISTERED: '待发放事项',
      ITEMS_ISSUED: '待最终报到',
      ABNORMAL: '异常',
      FINISHED: '已报到',
    }[step] || step || '--'
  );
}

async function loadData() {
  loading.value = true;

  try {
    const [overviewRes, collegeRes, materialsRes, issuesRes, abnormalRes, pageRes] = await Promise.all([
      getAdminOverview(),
      getCollegeStatistics(),
      getMaterialStatistics(),
      getIssuedItemStatistics(),
      getAbnormalStudents(),
      getStudents({ pageNum: 1, pageSize: 10 }),
    ]);

    overview.value = overviewRes || {};
    collegeStatistics.value = Array.isArray(collegeRes) ? collegeRes : [];
    materialStatistics.value = Array.isArray(materialsRes) ? materialsRes : [];
    issuedItemStatistics.value = Array.isArray(issuesRes) ? issuesRes : [];
    abnormalStudents.value = Array.isArray(abnormalRes) ? abnormalRes : [];
    studentPage.value = pageRes || { records: [], total: 0 };
  } catch (error) {
    ElMessage.error(error.message || '管理员首页加载失败');
  } finally {
    loading.value = false;
  }
}

onMounted(loadData);
</script>

<template>
  <AppLayout role="ADMIN" role-label="管理员端">
    <template #hero>
      <h1 class="section-title">欢迎回来，{{ getUsername() || 'admin' }}！</h1>
      <p class="section-subtitle">全校迎新总览、异常名单与学生概览已接入真实统计接口，可直接用于课堂展示。</p>
    </template>

    <template #sidebar>
      <div class="sidebar-card">
        <h4>快速入口</h4>
        <div class="sidebar-links">
          <button
            v-for="item in sidebarLinks"
            :key="item.label"
            type="button"
            class="sidebar-link"
            @click="router.push(item.to)"
          >
            {{ item.label }}
          </button>
        </div>
      </div>
    </template>

    <section v-loading="loading" class="dashboard-grid">
      <div class="stats-grid">
        <StatCard
          v-for="card in topCards"
          :key="card.title"
          :title="card.title"
          :value="card.value"
          :subtitle="card.subtitle"
          :accent="card.accent"
          clickable
          @click="router.push(card.to)"
        />
      </div>

      <div class="indicator-grid">
        <article v-for="item in indicatorCards" :key="item.title" class="indicator-card panel-card">
          <span>{{ item.title }}</span>
          <strong>{{ item.value }}</strong>
        </article>
      </div>

      <div class="chart-grid">
        <ChartCard
          title="学院报到率"
          subtitle="横向对比各学院最终报到率"
          :option="collegeOption"
          :loading="loading"
          :empty="collegeChartEmpty"
          height="320px"
        />
        <section class="panel-card quick-card">
          <div class="card-head">
            <div>
              <h3>今日待办</h3>
              <p>基于真实统计聚合，不伪造日志数据</p>
            </div>
          </div>
          <div class="quick-list">
            <article v-for="item in quickItems" :key="item.label" class="quick-item">
              <span>{{ item.label }}</span>
              <strong>{{ item.value }}</strong>
            </article>
          </div>
        </section>
      </div>

      <div class="chart-grid two-col">
        <ChartCard
          title="材料统计"
          subtitle="按材料类型展示通过、待处理、驳回数量"
          :option="materialsOption"
          :loading="loading"
          :empty="materialChartEmpty"
          height="320px"
        />
        <ChartCard
          title="发放事项统计"
          subtitle="汇总所有事项的已发放与待发放占比"
          :option="issueOption"
          :loading="loading"
          :empty="issueChartEmpty"
          height="320px"
        />
        <ChartCard
          title="报到流程漏斗"
          subtitle="按流程节点展示全校完成进度"
          :option="flowOption"
          :loading="loading"
          :empty="flowChartEmpty"
          height="320px"
        />
        <ChartCard
          title="学院学生构成"
          subtitle="按学院统计在校新生人数分布"
          :option="collegeCompositionOption"
          :loading="loading"
          :empty="collegeChartEmpty"
          height="320px"
        />
      </div>

      <div class="table-grid">
        <section class="panel-card table-card">
          <div class="card-head">
            <div>
              <h3>异常学生</h3>
              <p>直接来自 `/api/admin/statistics/abnormal`</p>
            </div>
            <div class="badge-soft status-danger">共 {{ abnormalStudents.length }} 人</div>
          </div>

          <div v-if="abnormalStudents.length" class="table-list">
            <article v-for="item in abnormalStudents" :key="item.studentId" class="table-row">
              <div>
                <strong>{{ item.name }}</strong>
                <span>{{ item.studentNo || item.admissionNo || '--' }}</span>
              </div>
              <div>
                <strong>{{ item.className || '--' }}</strong>
                <span>{{ stepText(item.currentStep) }}</span>
              </div>
              <div class="reason-cell">
                <strong>异常原因</strong>
                <span>{{ item.abnormalReason || '--' }}</span>
              </div>
            </article>
          </div>
          <div v-else class="empty-state">当前没有异常学生</div>
        </section>

        <section class="panel-card table-card">
          <div class="card-head">
            <div>
              <h3>学生概览</h3>
              <p>优先展示最新分页结果，保留真实状态字段</p>
            </div>
            <div class="badge-soft status-info">共 {{ studentPage.total || 0 }} 人</div>
          </div>

          <div v-if="studentPage.records?.length" class="table-list">
            <article v-for="record in studentPage.records" :key="record.studentId" class="table-row">
              <div>
                <strong>{{ record.name }}</strong>
                <span>{{ record.studentNo || record.admissionNo || '--' }}</span>
              </div>
              <div>
                <strong>{{ record.collegeName || '--' }}</strong>
                <span>{{ record.className || '--' }}</span>
              </div>
              <div>
                <strong>{{ stepText(record.currentStep) }}</strong>
                <span>{{ record.dormInfo || '宿舍待分配' }}</span>
              </div>
              <div :class="['badge-soft', record.abnormalFlag === 1 ? 'status-danger' : 'status-info']">
                {{ record.abnormalFlag === 1 ? '异常' : '正常' }}
              </div>
            </article>
          </div>
          <div v-else class="empty-state">暂无学生概览数据</div>
        </section>
      </div>
    </section>
  </AppLayout>
</template>

<style scoped>
.dashboard-grid {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 18px;
}

.indicator-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.indicator-card {
  display: grid;
  gap: 10px;
  padding: 22px;
}

.indicator-card span {
  color: var(--color-text-soft);
  font-size: 14px;
}

.indicator-card strong {
  color: var(--color-text);
  font-family: 'Poppins', 'Noto Sans SC', sans-serif;
  font-size: 34px;
}

.chart-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 340px;
  gap: 18px;
}

.chart-grid.two-col {
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.quick-card,
.table-card {
  padding: 24px;
}

.card-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}

.card-head h3 {
  margin: 0;
  color: var(--color-text);
  font-size: 24px;
}

.card-head p {
  margin: 8px 0 0;
  color: var(--color-text-soft);
  font-size: 13px;
}

.quick-list,
.table-list {
  display: grid;
  gap: 12px;
}

.quick-item,
.table-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  border-radius: 18px;
  padding: 16px 18px;
  background: rgba(248, 250, 252, 0.9);
}

.quick-item span,
.table-row strong {
  color: var(--color-text);
}

.quick-item strong {
  color: #2563eb;
  font-family: 'Poppins', 'Noto Sans SC', sans-serif;
  font-size: 24px;
}

.table-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px;
}

.table-row {
  align-items: flex-start;
}

.table-row div {
  display: grid;
  gap: 6px;
}

.table-row span {
  color: var(--color-text-soft);
  font-size: 13px;
}

.reason-cell {
  flex: 1;
}

.sidebar-card {
  border-radius: 22px;
  padding: 18px;
  background: rgba(238, 242, 255, 0.64);
}

.sidebar-card h4 {
  margin: 0 0 12px;
  color: var(--color-text);
  font-size: 16px;
}

.sidebar-links {
  display: grid;
  gap: 10px;
}

.sidebar-link {
  width: 100%;
  border: 0;
  border-radius: 14px;
  padding: 12px 14px;
  color: var(--color-text);
  background: rgba(255, 255, 255, 0.8);
  text-align: left;
  cursor: pointer;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.sidebar-link:hover {
  transform: translateY(-1px);
  box-shadow: 0 12px 24px rgba(99, 102, 241, 0.12);
}

@media (max-width: 1200px) {
  .stats-grid,
  .indicator-grid,
  .chart-grid,
  .chart-grid.two-col,
  .table-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .stats-grid,
  .indicator-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
