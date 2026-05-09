/**
 * 辅导员工作台首页。
 * 展示所带班级数/学生数/报到率等统计卡片、班级报到率图表、待办事项、本班学生列表。
 * 主要接口：getClasses、getStatistics
 */
<script setup>
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import AppLayout from '../../components/AppLayout.vue';
import ChartCard from '../../components/ChartCard.vue';
import StatCard from '../../components/StatCard.vue';
import { getClasses, getStatistics, getStudents } from '../../api/counselor';
import { getRealName } from '../../utils/auth';
import { buildFinalRateDonutOption, buildFlowBarOption, buildFlowRows, hasPositiveValues } from '../../utils/chartOptions';

const loading = ref(false);
const router = useRouter();
const classes = ref([]);
const statistics = ref({});
const studentPage = ref({ records: [], total: 0, pageNum: 1, pageSize: 10 });
const flowRows = computed(() => buildFlowRows(statistics.value));

const statsCards = computed(() => [
  { title: '负责班级', value: `${statistics.value.classCount ?? 0} 个`, subtitle: '当前辅导员负责班级数', accent: 'blue' },
  { title: '学生总人数', value: `${statistics.value.totalStudents ?? 0} 人`, subtitle: '首页概览统计', accent: 'purple' },
  { title: '已报到人数', value: `${statistics.value.finalCheckedCount ?? 0} 人`, subtitle: `报到率 ${statistics.value.finalRate ?? 0}%`, accent: 'green' },
  { title: '异常学生', value: `${statistics.value.abnormalCount ?? 0} 人`, subtitle: '需优先跟进处理', accent: 'red' },
]);

const ratioItems = computed(() => {
  const total = statistics.value.totalStudents || 0;
  const percent = (count) => (total ? ((count || 0) / total) * 100 : 0).toFixed(2);

  return [
    { label: '信息填报率', value: percent(statistics.value.infoCompletedCount), color: '#3b82f6' },
    { label: '材料完成率', value: percent(statistics.value.materialCompletedCount), color: '#8b5cf6' },
    { label: '缴费率', value: percent(statistics.value.paidCount), color: '#f59e0b' },
    { label: '注册率', value: percent(statistics.value.registeredCount), color: '#10b981' },
    { label: '最终报到率', value: Number(statistics.value.finalRate || 0).toFixed(2), color: '#ef4444' },
  ];
});

const rateOption = computed(() => buildFinalRateDonutOption(statistics.value));
const flowOption = computed(() => buildFlowBarOption(flowRows.value));
const rateChartEmpty = computed(() => Number(statistics.value.totalStudents || 0) === 0);
const flowChartEmpty = computed(() => !hasPositiveValues(flowRows.value.map((item) => item.value)));

const todoItems = computed(() => [
  {
    label: '材料未完成人数',
    value: Math.max((statistics.value.totalStudents || 0) - (statistics.value.materialCompletedCount || 0), 0),
  },
  {
    label: '未缴费人数',
    value: Math.max((statistics.value.totalStudents || 0) - (statistics.value.paidCount || 0), 0),
  },
  {
    label: '未注册人数',
    value: Math.max((statistics.value.totalStudents || 0) - (statistics.value.registeredCount || 0), 0),
  },
  {
    label: '异常学生人数',
    value: statistics.value.abnormalCount || 0,
  },
]);

const classSummary = computed(() =>
  classes.value.length
    ? classes.value.map((item) => `${item.className} · ${item.majorName}`).join(' / ')
    : '当前账号暂无负责班级',
);

const counselorIdentity = computed(() => ({
  colleges: [...new Set(classes.value.map((item) => item.collegeName).filter(Boolean))],
  majors: [...new Set(classes.value.map((item) => item.majorName).filter(Boolean))],
  classes: [...new Set(classes.value.map((item) => item.className).filter(Boolean))],
}));

function stepText(step) {
  return (
    {
      NOT_STARTED: '未开始',
      INFO_COMPLETED: '材料核验',
      MATERIAL_COMPLETED: '待缴费',
      PAID: '待注册',
      REGISTERED: '待发放',
      ITEMS_ISSUED: '待最终报到',
      ABNORMAL: '异常',
      FINISHED: '已报到',
    }[step] || step || '--'
  );
}

function statusClass(record) {
  if (record.abnormalFlag === 1 || record.currentStep === 'ABNORMAL') {
    return 'status-danger';
  }
  if (record.finalChecked === 1) {
    return 'status-success';
  }
  if (record.currentStep === 'REGISTERED' || record.currentStep === 'ITEMS_ISSUED') {
    return 'status-warning';
  }
  return 'status-info';
}

async function loadData() {
  loading.value = true;

  try {
    const [classRes, statisticsRes, pageRes] = await Promise.all([
      getClasses(),
      getStatistics(),
      getStudents({ pageNum: 1, pageSize: 10 }),
    ]);

    classes.value = Array.isArray(classRes) ? classRes : [];
    statistics.value = statisticsRes || {};
    studentPage.value = pageRes || { records: [], total: 0, pageNum: 1, pageSize: 10 };
  } catch (error) {
    ElMessage.error(error.message || '辅导员首页加载失败');
  } finally {
    loading.value = false;
  }
}

onMounted(loadData);
</script>

<template>
  <AppLayout role="COUNSELOR" role-label="辅导员端">
    <template #hero>
      <h1 class="section-title">欢迎回来，{{ getRealName() || '老师' }}！</h1>
      <p class="section-subtitle">请及时关注本班新生报到进度，首页已汇总班级统计、待办事项与学生状态。</p>
    </template>

    <section v-loading="loading" class="dashboard-grid">
      <div class="stats-grid">
        <StatCard
          v-for="card in statsCards"
          :key="card.title"
          :title="card.title"
          :value="card.value"
          :subtitle="card.subtitle"
          :accent="card.accent"
        />
      </div>

      <section class="identity-card panel-card">
        <div class="card-head">
          <div>
            <h3>{{ getRealName() || '辅导员' }} <span class="badge-soft status-info">COUNSELOR</span></h3>
            <p>负责范围根据当前辅导员与班级关联自动汇总。</p>
          </div>
          <div class="badge-soft status-info">负责班级 {{ statistics.classCount ?? 0 }} 个</div>
        </div>

        <div class="identity-grid">
          <article>
            <span>负责学院</span>
            <div class="tag-list">
              <el-tag v-for="item in counselorIdentity.colleges" :key="item" round effect="light" type="primary">{{ item }}</el-tag>
              <span v-if="!counselorIdentity.colleges.length">暂无</span>
            </div>
          </article>
          <article>
            <span>负责专业</span>
            <div class="tag-list">
              <el-tag v-for="item in counselorIdentity.majors" :key="item" round effect="light" type="success">{{ item }}</el-tag>
              <span v-if="!counselorIdentity.majors.length">暂无</span>
            </div>
          </article>
          <article>
            <span>负责班级</span>
            <div class="tag-list">
              <el-tag v-for="item in counselorIdentity.classes" :key="item" round effect="light">{{ item }}</el-tag>
              <span v-if="!counselorIdentity.classes.length">暂无</span>
            </div>
          </article>
        </div>
      </section>

      <div class="main-grid">
        <div class="chart-pair">
          <ChartCard title="最终报到率" subtitle="已最终报到与未最终报到占比" :option="rateOption" :loading="loading" :empty="rateChartEmpty" height="320px">
            <template #action>
              <div class="class-pill">{{ classSummary }}</div>
            </template>
          </ChartCard>
          <ChartCard title="流程完成情况" subtitle="本班各报到节点完成人数" :option="flowOption" :loading="loading" :empty="flowChartEmpty" height="320px" />
        </div>

        <section class="panel-card todo-card">
          <div class="card-head">
            <div>
              <h3>今日待处理</h3>
              <p>基于真实统计接口推导</p>
            </div>
          </div>
          <div class="todo-list">
            <article v-for="item in todoItems" :key="item.label" class="todo-item">
              <span>{{ item.label }}</span>
              <strong>{{ item.value }}</strong>
            </article>
          </div>
        </section>
      </div>

      <div class="ratio-panel panel-card">
        <article v-for="item in ratioItems" :key="item.label" class="ratio-item">
          <div class="ratio-head">
            <span>{{ item.label }}</span>
            <strong>{{ item.value }}%</strong>
          </div>
          <div class="ratio-track">
            <div class="ratio-fill" :style="{ width: `${Math.min(Number(item.value), 100)}%`, background: item.color }" />
          </div>
        </article>
      </div>

      <section class="panel-card student-card">
        <div class="card-head">
          <div>
            <h3>本班学生列表</h3>
            <p>数据来自 `/api/counselor/students?pageNum=1&pageSize=10`</p>
          </div>
          <div class="badge-soft status-info">共 {{ studentPage.total || 0 }} 人</div>
        </div>

        <div v-if="studentPage.records?.length" class="student-table">
          <article v-for="record in studentPage.records" :key="record.studentId" class="student-row">
            <div>
              <strong>{{ record.name }}</strong>
              <span>{{ record.studentNo || record.admissionNo || '--' }}</span>
            </div>
            <div>
              <strong>{{ record.className || '--' }}</strong>
              <span>{{ record.collegeName || '--' }}</span>
            </div>
            <div>
              <strong>{{ record.phone || '未填写电话' }}</strong>
              <span>{{ record.dormInfo || '宿舍待分配' }}</span>
            </div>
            <div :class="['badge-soft', statusClass(record)]">{{ stepText(record.currentStep) }}</div>
            <el-button text type="primary" @click="router.push(`/counselor/students/${record.studentId}`)">查看详情</el-button>
          </article>
        </div>
        <div v-else class="empty-state">当前暂无学生数据</div>
      </section>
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

.main-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 330px;
  gap: 18px;
}

.identity-card {
  padding: 24px;
}

.identity-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.identity-grid article {
  display: grid;
  gap: 10px;
  padding: 18px;
  border-radius: 18px;
  background: rgba(248, 250, 252, 0.88);
}

.tag-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.chart-pair {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px;
}

.class-pill {
  max-width: 260px;
  border-radius: 999px;
  padding: 10px 14px;
  color: var(--color-text-soft);
  background: rgba(238, 242, 255, 0.9);
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.todo-card,
.student-card {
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

.todo-list {
  display: grid;
  gap: 12px;
}

.todo-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  border-radius: 18px;
  padding: 16px 18px;
  background: rgba(248, 250, 252, 0.88);
}

.todo-item span {
  color: var(--color-text);
  font-size: 15px;
}

.todo-item strong {
  color: #2563eb;
  font-family: 'Poppins', 'Noto Sans SC', sans-serif;
  font-size: 28px;
}

.ratio-panel {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 16px;
  padding: 20px 22px;
}

.ratio-item {
  display: grid;
  gap: 12px;
}

.ratio-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.ratio-head span {
  color: var(--color-text-soft);
  font-size: 13px;
}

.ratio-head strong {
  color: var(--color-text);
  font-size: 16px;
}

.ratio-track {
  overflow: hidden;
  height: 8px;
  border-radius: 999px;
  background: rgba(226, 232, 240, 0.9);
}

.ratio-fill {
  height: 100%;
  border-radius: inherit;
}

.student-table {
  display: grid;
  gap: 12px;
}

.student-row {
  display: grid;
  grid-template-columns: 1.2fr 1.2fr 1.4fr auto auto;
  align-items: center;
  gap: 12px;
  border-radius: 18px;
  padding: 16px 18px;
  background: rgba(248, 250, 252, 0.88);
}

.student-row strong {
  display: block;
  color: var(--color-text);
  font-size: 15px;
}

.student-row span {
  display: block;
  margin-top: 6px;
  color: var(--color-text-soft);
  font-size: 13px;
}

@media (max-width: 1180px) {
  .stats-grid,
  .identity-grid,
  .main-grid,
  .chart-pair,
  .ratio-panel {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 860px) {
  .student-row {
    grid-template-columns: 1fr;
    align-items: flex-start;
  }
}

@media (max-width: 760px) {
  .stats-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
