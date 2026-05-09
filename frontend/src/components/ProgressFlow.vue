/**
 * 水平流程进度组件。展示报到流程各步骤的状态(done/active/todo)，最多支持6个步骤。
 */
<script setup>
import { computed } from 'vue';

const props = defineProps({
  steps: {
    type: Array,
    default: () => [],
  },
});

const normalizedSteps = computed(() =>
  props.steps.map((step, index) => ({
    ...step,
    index: index + 1,
  })),
);
</script>

<template>
  <div class="progress-flow panel-card">
    <div class="flow-header">
      <h3>报到流程进度</h3>
      <span>共 {{ normalizedSteps.length }} 个节点</span>
    </div>

    <div class="flow-body">
      <div
        v-for="(step, index) in normalizedSteps"
        :key="step.key"
        class="flow-step"
        :class="step.state"
      >
        <div v-if="index > 0" class="flow-line" />
        <div class="flow-dot">{{ step.state === 'done' ? '✓' : step.index }}</div>
        <strong>{{ step.label }}</strong>
        <span>{{ step.hint }}</span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.progress-flow {
  padding: 24px 26px;
}

.flow-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 22px;
}

.flow-header h3 {
  margin: 0;
  color: var(--color-text);
  font-size: 24px;
}

.flow-header span {
  color: var(--color-text-soft);
  font-size: 13px;
}

.flow-body {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 14px;
}

.flow-step {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  text-align: center;
}

.flow-line {
  position: absolute;
  top: 27px;
  right: calc(50% + 26px);
  width: calc(100% - 20px);
  border-top: 2px dashed rgba(99, 102, 241, 0.28);
}

.flow-dot {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 52px;
  height: 52px;
  border: 2px solid rgba(99, 102, 241, 0.2);
  border-radius: 50%;
  color: var(--color-text-soft);
  background: rgba(255, 255, 255, 0.95);
  font-weight: 700;
}

.flow-step strong {
  color: var(--color-text);
  font-size: 15px;
}

.flow-step span {
  color: var(--color-text-soft);
  font-size: 13px;
}

.flow-step.done .flow-dot {
  border-color: rgba(16, 185, 129, 0.24);
  color: #fff;
  background: linear-gradient(135deg, #34d399, #10b981);
}

.flow-step.active .flow-dot {
  border-color: rgba(59, 130, 246, 0.28);
  color: #fff;
  background: linear-gradient(135deg, #60a5fa, #4f46e5);
  box-shadow: 0 16px 24px rgba(79, 70, 229, 0.22);
}

@media (max-width: 1100px) {
  .flow-body {
    grid-template-columns: repeat(3, minmax(0, 1fr));
    row-gap: 24px;
  }

  .flow-line {
    display: none;
  }
}

@media (max-width: 680px) {
  .flow-body {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
