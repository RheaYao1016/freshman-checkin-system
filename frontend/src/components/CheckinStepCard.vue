<script setup>
import { computed } from 'vue';
import { buildCheckinSteps, formatDateTime } from '../utils/status';
import StatusTag from './StatusTag.vue';

const props = defineProps({
  checkin: {
    type: Object,
    default: () => ({}),
  },
});

const steps = computed(() => buildCheckinSteps(props.checkin));
</script>

<template>
  <div class="checkin-card">
    <div class="checkin-head">
      <div>
        <h3>报到流程</h3>
        <p>当前步骤：<StatusTag :value="checkin.currentStep" category="step" /></p>
      </div>
      <el-progress type="dashboard" :percentage="Number(checkin.progressPercent || 0)" />
    </div>

    <div v-if="checkin.abnormalFlag === 1" class="abnormal-box">
      异常提醒：{{ checkin.abnormalReason || '请联系辅导员或管理员处理' }}
    </div>

    <el-steps class="step-list" :active="steps.filter((item) => item.done).length" finish-status="success" align-center>
      <el-step
        v-for="step in steps"
        :key="step.key"
        :title="step.label"
        :description="step.done ? formatDateTime(checkin[step.timeKey]) : step.hint"
      />
    </el-steps>
  </div>
</template>

<style scoped>
.checkin-card {
  display: grid;
  gap: 18px;
  width: 100%;
  min-width: 0;
}

.checkin-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
}

.checkin-head h3 {
  margin: 0 0 10px;
  color: var(--color-text);
  font-size: 22px;
}

.checkin-head p {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0;
  color: var(--color-text-soft);
}

.abnormal-box {
  border-radius: 16px;
  padding: 14px 16px;
  color: #991b1b;
  background: rgba(239, 68, 68, 0.12);
  font-weight: 600;
}

.step-list {
  width: 100%;
  min-width: 0;
  overflow-x: auto;
  padding: 4px 0 8px;
}

@media (max-width: 760px) {
  .checkin-head {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
