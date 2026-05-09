<script setup>
import { computed } from 'vue';
import { getStudentStatusMeta } from '../utils/status';

const props = defineProps({
  student: {
    type: Object,
    default: () => ({}),
  },
});

const studentStatusMeta = computed(() => getStudentStatusMeta(props.student.studentStatus));
</script>

<template>
  <div class="student-summary">
    <div class="summary-avatar">{{ student.name?.slice(0, 1) || '新' }}</div>
    <div class="summary-main">
      <div class="summary-head">
        <div>
          <h3>{{ student.name || '--' }}</h3>
          <p>{{ student.admissionNo || '--' }} / {{ student.studentNo || '--' }}</p>
        </div>
        <el-tag round effect="light" :type="studentStatusMeta.type">
          {{ studentStatusMeta.text }}
        </el-tag>
      </div>
      <div class="summary-grid">
        <span>性别：{{ student.gender || '--' }}</span>
        <span>学院：{{ student.collegeName || '--' }}</span>
        <span>专业：{{ student.majorName || '--' }}</span>
        <span>班级：{{ student.className || '--' }}</span>
        <span>宿舍：{{ student.dormInfo || '--' }}</span>
        <span>电话：{{ student.phone || '--' }}</span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.student-summary {
  display: grid;
  grid-template-columns: 64px minmax(0, 1fr);
  align-items: start;
  column-gap: 20px;
  row-gap: 16px;
  width: 100%;
  min-width: 0;
}

.summary-avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 64px;
  height: 64px;
  border-radius: 20px;
  color: #fff;
  background: linear-gradient(135deg, #3b82f6, #7c3aed);
  font-size: 26px;
  font-weight: 800;
}

.summary-main {
  display: grid;
  gap: 16px;
  min-width: 0;
}

.summary-main h3 {
  margin: 0;
  color: var(--color-text);
  font-size: 24px;
}

.summary-main p {
  margin: 8px 0 14px;
  color: var(--color-text-soft);
  overflow-wrap: anywhere;
}

.summary-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.summary-head > div,
.summary-grid > span {
  min-width: 0;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px 18px;
  color: var(--color-text-soft);
  font-size: 14px;
}

@media (max-width: 860px) {
  .student-summary {
    grid-template-columns: 1fr;
  }

  .summary-head {
    flex-direction: column;
  }

  .summary-grid {
    grid-template-columns: 1fr;
  }
}
</style>
