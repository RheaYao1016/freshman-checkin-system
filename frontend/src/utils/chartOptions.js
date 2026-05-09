/**
 * ECharts 图表配置生成器。
 * 为管理端首页统计图表生成 ECharts option 配置。
 */
const textColor = '#334155';
const axisColor = '#64748b';
const gridLine = 'rgba(148,163,184,0.18)';

export function toNumber(value) {
  return Number(value || 0);
}

export function hasPositiveValues(values) {
  return values.some((value) => toNumber(value) > 0);
}

export function buildFlowRows(statistics = {}) {
  return [
    { name: '信息填报', value: toNumber(statistics.infoCompletedCount) },
    { name: '材料完成', value: toNumber(statistics.materialCompletedCount) },
    { name: '缴费完成', value: toNumber(statistics.paidCount) },
    { name: '注册完成', value: toNumber(statistics.registeredCount) },
    { name: '事项发放', value: toNumber(statistics.itemsIssuedCount) },
    { name: '最终报到', value: toNumber(statistics.finalCheckedCount) },
  ];
}

export function buildCollegeRateOption(rows = []) {
  const sortedRows = [...rows].sort((a, b) => toNumber(b.finalRate) - toNumber(a.finalRate));

  return {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, formatter: '{b}: {c}%' },
    grid: { left: 92, right: 36, top: 24, bottom: 28 },
    xAxis: {
      type: 'value',
      max: 100,
      axisLabel: { formatter: '{value}%', color: axisColor },
      splitLine: { lineStyle: { color: gridLine } },
    },
    yAxis: {
      type: 'category',
      data: sortedRows.map((item) => item.collegeName),
      axisLabel: { color: axisColor },
      axisLine: { lineStyle: { color: '#cbd5e1' } },
    },
    series: [
      {
        name: '报到率',
        type: 'bar',
        barWidth: 18,
        data: sortedRows.map((item) => toNumber(item.finalRate)),
        label: { show: true, position: 'right', formatter: '{c}%', color: textColor },
        itemStyle: { color: '#3b82f6', borderRadius: [0, 10, 10, 0] },
      },
    ],
  };
}

export function buildCollegeCompositionOption(rows = []) {
  return {
    tooltip: { trigger: 'item', formatter: '{b}: {c}人 ({d}%)' },
    legend: { bottom: 0, textStyle: { color: '#475569' } },
    series: [
      {
        name: '学院学生构成',
        type: 'pie',
        radius: ['50%', '74%'],
        center: ['50%', '46%'],
        avoidLabelOverlap: true,
        label: { formatter: '{b}\n{d}%', color: textColor },
        data: rows.map((item, index) => ({
          name: item.collegeName,
          value: toNumber(item.totalStudents),
          itemStyle: {
            color: ['#3b82f6', '#6366f1', '#8b5cf6', '#14b8a6', '#10b981', '#f59e0b'][index % 6],
          },
        })),
      },
    ],
  };
}

export function buildMaterialStackOption(rows = []) {
  return {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    legend: { top: 0, textStyle: { color: '#475569' } },
    grid: { left: 44, right: 20, top: 46, bottom: 56 },
    xAxis: {
      type: 'category',
      data: rows.map((item) => item.materialName),
      axisLabel: { color: axisColor, interval: 0, rotate: 18 },
    },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: gridLine } } },
    series: [
      { name: '已通过', type: 'bar', stack: 'material', data: rows.map((item) => toNumber(item.approvedCount)), itemStyle: { color: '#10b981' } },
      { name: '待处理', type: 'bar', stack: 'material', data: rows.map((item) => toNumber(item.pendingCount)), itemStyle: { color: '#f59e0b' } },
      { name: '已驳回', type: 'bar', stack: 'material', data: rows.map((item) => toNumber(item.rejectedCount)), itemStyle: { color: '#ef4444' } },
    ],
  };
}

export function buildIssueDonutOption(rows = []) {
  const issued = rows.reduce((sum, item) => sum + toNumber(item.issuedCount), 0);
  const pending = rows.reduce((sum, item) => sum + toNumber(item.pendingCount), 0);

  return {
    tooltip: { trigger: 'item', formatter: '{b}: {c}项 ({d}%)' },
    legend: { bottom: 0, textStyle: { color: '#475569' } },
    series: [
      {
        name: '发放事项',
        type: 'pie',
        radius: ['54%', '76%'],
        center: ['50%', '47%'],
        avoidLabelOverlap: true,
        label: { formatter: '{b}\n{d}%', color: textColor },
        data: [
          { name: '已发放', value: issued, itemStyle: { color: '#10b981' } },
          { name: '待发放', value: pending, itemStyle: { color: '#f59e0b' } },
        ],
      },
    ],
  };
}

export function buildFlowFunnelOption(rows = []) {
  const maxValue = Math.max(...rows.map((item) => toNumber(item.value)), 1);

  return {
    tooltip: { trigger: 'item', formatter: '{b}: {c}人' },
    series: [
      {
        name: '报到流程',
        type: 'funnel',
        left: '8%',
        top: 18,
        bottom: 18,
        width: '84%',
        min: 0,
        max: maxValue,
        sort: 'none',
        gap: 3,
        label: { show: true, position: 'inside', formatter: '{b}  {c}人', color: '#fff', fontWeight: 700 },
        labelLine: { show: false },
        itemStyle: { borderColor: '#fff', borderWidth: 1 },
        data: rows.map((item, index) => ({
          ...item,
          itemStyle: { color: ['#3b82f6', '#6366f1', '#8b5cf6', '#f59e0b', '#10b981', '#14b8a6'][index] },
        })),
      },
    ],
  };
}

export function buildFlowBarOption(rows = []) {
  return {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 44, right: 20, top: 28, bottom: 44 },
    xAxis: { type: 'category', data: rows.map((item) => item.name), axisLabel: { color: axisColor } },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: gridLine } } },
    series: [
      {
        name: '完成人数',
        type: 'bar',
        data: rows.map((item) => toNumber(item.value)),
        itemStyle: { color: '#6366f1', borderRadius: [10, 10, 0, 0] },
        barWidth: 34,
      },
    ],
  };
}

export function buildFinalRateDonutOption(statistics = {}) {
  const total = toNumber(statistics.totalStudents);
  const finalChecked = toNumber(statistics.finalCheckedCount);

  return {
    tooltip: { trigger: 'item', formatter: '{b}: {c}人 ({d}%)' },
    series: [
      {
        type: 'pie',
        radius: ['58%', '78%'],
        center: ['50%', '52%'],
        label: { formatter: '{b}\n{d}%', color: textColor },
        data: [
          { name: '已报到', value: finalChecked, itemStyle: { color: '#10b981' } },
          { name: '未报到', value: Math.max(total - finalChecked, 0), itemStyle: { color: '#dbeafe' } },
        ],
      },
    ],
  };
}
