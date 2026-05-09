/**
 * 进度环组件。SVG 实现的圆形进度展示，带百分比文字和标题。
 */
<script setup>
import { computed } from 'vue';

const props = defineProps({
  percentage: {
    type: [Number, String],
    default: 0,
  },
  title: {
    type: String,
    default: '整体进度',
  },
  subtitle: {
    type: String,
    default: '',
  },
  size: {
    type: Number,
    default: 156,
  },
  strokeWidth: {
    type: Number,
    default: 14,
  },
});

const normalized = computed(() => Math.max(0, Math.min(Number(props.percentage || 0), 100)));
const radius = computed(() => (props.size - props.strokeWidth) / 2);
const circumference = computed(() => 2 * Math.PI * radius.value);
const dashOffset = computed(() => circumference.value * (1 - normalized.value / 100));
const center = computed(() => props.size / 2);
</script>

<template>
  <section class="progress-ring panel-card">
    <svg class="progress-ring__svg" :width="size" :height="size" :viewBox="`0 0 ${size} ${size}`" role="img" :aria-label="`${title} ${normalized}%`">
      <circle
        class="progress-ring__track"
        :cx="center"
        :cy="center"
        :r="radius"
        :stroke-width="strokeWidth"
      />
      <circle
        class="progress-ring__value"
        :cx="center"
        :cy="center"
        :r="radius"
        :stroke-width="strokeWidth"
        :stroke-dasharray="circumference"
        :stroke-dashoffset="dashOffset"
      />
    </svg>
    <div class="progress-ring__content">
      <strong>{{ normalized }}%</strong>
      <span>{{ title }}</span>
      <small v-if="subtitle">{{ subtitle }}</small>
    </div>
  </section>
</template>

<style scoped>
.progress-ring {
  position: relative;
  display: grid;
  min-height: 220px;
  place-items: center;
  padding: 24px;
}

.progress-ring__svg {
  transform: rotate(-90deg);
}

.progress-ring__track,
.progress-ring__value {
  fill: none;
  stroke-linecap: round;
}

.progress-ring__track {
  stroke: rgba(226, 232, 240, 0.95);
}

.progress-ring__value {
  stroke: #10b981;
  transition: stroke-dashoffset 0.24s ease;
}

.progress-ring__content {
  position: absolute;
  inset: 0;
  display: grid;
  place-content: center;
  text-align: center;
}

.progress-ring__content strong {
  color: var(--color-text);
  font-family: 'Poppins', 'Noto Sans SC', sans-serif;
  font-size: 34px;
  line-height: 1;
}

.progress-ring__content span {
  margin-top: 8px;
  color: var(--color-text);
  font-weight: 700;
}

.progress-ring__content small {
  display: block;
  max-width: 150px;
  margin-top: 6px;
  color: var(--color-text-soft);
  font-size: 12px;
  line-height: 1.5;
}
</style>
