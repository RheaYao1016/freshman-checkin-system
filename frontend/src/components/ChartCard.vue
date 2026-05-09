/**
 * 图表卡片组件。封装 ECharts 图表，带标题、加载态和空数据占位。
 */
<script setup>
import * as echarts from 'echarts';
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue';

const props = defineProps({
  title: {
    type: String,
    required: true,
  },
  subtitle: {
    type: String,
    default: '',
  },
  option: {
    type: Object,
    default: () => ({}),
  },
  height: {
    type: String,
    default: '320px',
  },
  loading: {
    type: Boolean,
    default: false,
  },
  empty: {
    type: Boolean,
    default: false,
  },
  emptyText: {
    type: String,
    default: '暂无图表数据',
  },
});

const chartRef = ref(null);
let chartInstance;

const shouldRender = computed(() => !props.loading && !props.empty);

function renderChart() {
  if (!chartRef.value || !shouldRender.value) {
    chartInstance?.dispose();
    chartInstance = undefined;
    return;
  }

  if (!chartInstance) {
    chartInstance = echarts.init(chartRef.value);
  }

  chartInstance.setOption(props.option, true);
}

function handleResize() {
  chartInstance?.resize();
}

watch(
  () => [props.option, props.loading, props.empty],
  () => {
    nextTick(renderChart);
  },
  { deep: true },
);

onMounted(() => {
  nextTick(renderChart);
  window.addEventListener('resize', handleResize);
});

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize);
  chartInstance?.dispose();
});
</script>

<template>
  <section class="chart-card panel-card">
    <div class="chart-card__header">
      <div>
        <h3>{{ title }}</h3>
        <p v-if="subtitle">{{ subtitle }}</p>
      </div>
      <slot name="action" />
    </div>
    <div class="chart-card__body" :style="{ height }">
      <div v-if="loading" class="chart-card__placeholder">图表加载中...</div>
      <div v-else-if="empty" class="chart-card__placeholder">{{ emptyText }}</div>
      <div v-else ref="chartRef" class="chart-card__canvas" />
    </div>
  </section>
</template>

<style scoped>
.chart-card {
  padding: 22px 24px;
}

.chart-card__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.chart-card__header h3 {
  margin: 0;
  color: var(--color-text);
  font-size: 22px;
}

.chart-card__header p {
  margin: 8px 0 0;
  color: var(--color-text-soft);
  font-size: 13px;
}

.chart-card__body {
  position: relative;
  width: 100%;
  min-height: 220px;
}

.chart-card__canvas {
  width: 100%;
  height: 100%;
}

.chart-card__placeholder {
  display: grid;
  height: 100%;
  min-height: inherit;
  place-items: center;
  border-radius: 16px;
  color: var(--color-text-soft);
  background: rgba(248, 250, 252, 0.86);
  font-size: 14px;
}
</style>
