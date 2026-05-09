/**
 * 本班统计页(辅导员端)。
 * 展示辅导员所带班级的报到统计：指标卡片、流程图、最终报到率环形图、
 * 异常学生告警、详细数据表。
 * 主要接口：getStatistics
 */
<script setup>
import { computed, onMounted, ref } from 'vue';
import AppLayout from '../../components/AppLayout.vue';
import ChartCard from '../../components/ChartCard.vue';
import DataSection from '../../components/DataSection.vue';
import StatCard from '../../components/StatCard.vue';
import { getStatistics } from '../../api/counselor';
import { hasPositiveValues } from '../../utils/chartOptions';

const loading = ref(false);
const statistics = ref({});

const total = computed(() => Number(statistics.value.totalStudents || 0));
const finalRate = computed(() => Number(statistics.value.finalRate || 0));
const rateChartEmpty = computed(() => total.value === 0);

const cards = computed(() => [
  { title: '负责班级', value: `${statistics.value.classCount ?? 0} 个`, subtitle: '当前账号关联班级', accent: 'blue' },
  { title: '学生总数', value: `${statistics.value.totalStudents ?? 0} 人`, subtitle: '本人负责范围', accent: 'purple' },
  { title: '最终报到', value: `${statistics.value.finalCheckedCount ?? 0} 人`, subtitle: `报到率 ${finalRate.value}%`, accent: 'green' },
  { title: '异常学生', value: `${statistics.value.abnormalCount ?? 0} 人`, subtitle: '需重点跟进', accent: 'red' },
]);

const flowRows = computed(() => [
  { name: '信息填报', value: statistics.value.infoCompletedCount || 0 },
  { name: '材料完成', value: statistics.value.materialCompletedCount || 0 },
  { name: '缴费完成', value: statistics.value.paidCount || 0 },
  { name: '注册完成', value: statistics.value.registeredCount || 0 },
  { name: '发放完成', value: statistics.value.itemsIssuedCount || 0 },
  { name: '最终报到', value: statistics.value.finalCheckedCount || 0 },
]);
const flowChartEmpty = computed(() => !hasPositiveValues(flowRows.value.map((item) => item.value)));

const flowOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  grid: { left: 44, right: 20, top: 34, bottom: 44 },
  xAxis: { type: 'category', data: flowRows.value.map((item) => item.name), axisLabel: { color: '#64748b' } },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: 'rgba(148,163,184,0.18)' } } },
  series: [
    {
      name: '完成人数',
      type: 'bar',
      data: flowRows.value.map((item) => item.value),
      itemStyle: { color: '#6366f1', borderRadius: [10, 10, 0, 0] },
      barWidth: 34,
    },
  ],
}));

const rateOption = computed(() => ({
  tooltip: { trigger: 'item', formatter: '{b}: {c}人 ({d}%)' },
  series: [
    {
      type: 'pie',
      radius: ['58%', '78%'],
      center: ['50%', '52%'],
      label: { formatter: '{b}\n{d}%', color: '#334155' },
      data: [
        { name: '已报到', value: statistics.value.finalCheckedCount || 0, itemStyle: { color: '#10b981' } },
        {
          name: '未报到',
          value: Math.max(total.value - Number(statistics.value.finalCheckedCount || 0), 0),
          itemStyle: { color: '#dbeafe' },
        },
      ],
    },
  ],
}));

async function loadData() {
  loading.value = true;
  try {
    statistics.value = (await getStatistics()) || {};
  } finally {
    loading.value = false;
  }
}

onMounted(loadData);
</script>

<template>
  <AppLayout role="COUNSELOR" role-label="辅导员端">
    <template #hero>
      <h1 class="section-title">报到统计</h1>
      <p class="section-subtitle">使用辅导员统计接口展示本班报到流程完成情况和最终报到率。</p>
    </template>

    <section v-loading="loading" class="statistics-page">
      <div class="stats-grid">
        <StatCard v-for="card in cards" :key="card.title" v-bind="card" />
      </div>

      <div class="chart-grid">
        <ChartCard title="流程完成情况" subtitle="各报到节点完成人数" :option="flowOption" :loading="loading" :empty="flowChartEmpty" />
        <ChartCard title="最终报到率" subtitle="已最终报到与未最终报到占比" :option="rateOption" :loading="loading" :empty="rateChartEmpty" />
      </div>

      <section :class="['panel-card', 'abnormal-card', statistics.abnormalCount ? 'is-warning' : 'is-clear']">
        <div>
          <h3>异常学生提示</h3>
          <p>{{ statistics.abnormalCount ? '请在本班学生列表中筛选异常状态并及时跟进。' : '当前负责范围内暂无异常学生。' }}</p>
        </div>
        <strong>{{ statistics.abnormalCount ?? 0 }} 人</strong>
      </section>

      <DataSection title="统计明细" subtitle="数据来自 `/api/counselor/statistics`">
        <el-descriptions :column="3" border>
          <el-descriptions-item label="负责班级数">{{ statistics.classCount ?? 0 }}</el-descriptions-item>
          <el-descriptions-item label="学生总数">{{ statistics.totalStudents ?? 0 }}</el-descriptions-item>
          <el-descriptions-item label="信息填报人数">{{ statistics.infoCompletedCount ?? 0 }}</el-descriptions-item>
          <el-descriptions-item label="材料完成人数">{{ statistics.materialCompletedCount ?? 0 }}</el-descriptions-item>
          <el-descriptions-item label="缴费人数">{{ statistics.paidCount ?? 0 }}</el-descriptions-item>
          <el-descriptions-item label="注册人数">{{ statistics.registeredCount ?? 0 }}</el-descriptions-item>
          <el-descriptions-item label="发放完成人数">{{ statistics.itemsIssuedCount ?? 0 }}</el-descriptions-item>
          <el-descriptions-item label="最终报到人数">{{ statistics.finalCheckedCount ?? 0 }}</el-descriptions-item>
          <el-descriptions-item label="异常人数">{{ statistics.abnormalCount ?? 0 }}</el-descriptions-item>
          <el-descriptions-item label="报到率">{{ finalRate }}%</el-descriptions-item>
        </el-descriptions>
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
  grid-template-columns: minmax(0, 1.25fr) minmax(320px, 0.75fr);
  gap: 18px;
}

.abnormal-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  padding: 22px 24px;
}

.abnormal-card h3 {
  margin: 0;
  color: var(--color-text);
  font-size: 22px;
}

.abnormal-card p {
  margin: 8px 0 0;
  color: var(--color-text-soft);
  font-size: 14px;
}

.abnormal-card strong {
  color: var(--color-text);
  font-family: 'Poppins', 'Noto Sans SC', sans-serif;
  font-size: 34px;
}

.abnormal-card.is-warning {
  border-color: rgba(245, 158, 11, 0.28);
}

.abnormal-card.is-clear {
  border-color: rgba(16, 185, 129, 0.22);
}

@media (max-width: 980px) {
  .stats-grid,
  .chart-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 720px) {
  .stats-grid,
  .chart-grid {
    grid-template-columns: 1fr;
  }

  .abnormal-card {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
