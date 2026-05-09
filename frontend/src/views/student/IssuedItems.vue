/**
 * 学生发放事项页。
 * 卡片形式展示已发放和待发放的物品清单。
 * 主要接口：getIssuedItems
 */
<script setup>
import { onMounted, ref } from 'vue';
import AppLayout from '../../components/AppLayout.vue';
import DataSection from '../../components/DataSection.vue';
import StatusTag from '../../components/StatusTag.vue';
import { getIssuedItems } from '../../api/student';
import { formatDateTime } from '../../utils/status';

const loading = ref(false);
const items = ref([]);

async function loadData() {
  loading.value = true;
  try {
    const data = await getIssuedItems();
    items.value = Array.isArray(data) ? data : [];
  } finally {
    loading.value = false;
  }
}

onMounted(loadData);
</script>

<template>
  <AppLayout role="STUDENT" role-label="学生端">
    <template #hero>
      <h1 class="section-title">发放事项</h1>
      <p class="section-subtitle">查看校园卡、宿舍钥匙、报到单和学生手册等发放状态。</p>
    </template>

    <DataSection v-loading="loading" title="我的发放事项" subtitle="数据来自 `/api/student/issued-items`">
      <div v-if="items.length" class="item-grid">
        <article v-for="item in items" :key="item.issueRecordId" class="issue-item">
          <div class="item-head">
            <strong>{{ item.itemName }}</strong>
            <StatusTag :value="item.issueStatus" category="issue" />
          </div>
          <div class="item-meta">
            <span>编码：{{ item.itemCode }}</span>
            <span>编号：{{ item.itemIdentifier || '待生成' }}</span>
            <span>发放时间：{{ formatDateTime(item.issueTime) }}</span>
            <span>领取确认：{{ formatDateTime(item.receiveConfirmTime) }}</span>
          </div>
        </article>
      </div>
      <div v-else class="empty-state">暂无发放事项数据</div>
    </DataSection>
  </AppLayout>
</template>

<style scoped>
.item-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.issue-item {
  display: grid;
  gap: 14px;
  border: 1px solid rgba(148, 163, 184, 0.18);
  border-radius: 18px;
  padding: 18px;
  background: rgba(248, 250, 252, 0.9);
}

.item-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.item-head strong {
  color: var(--color-text);
  font-size: 18px;
}

.item-meta {
  display: grid;
  gap: 8px;
  color: var(--color-text-soft);
  font-size: 14px;
}

@media (max-width: 1100px) {
  .item-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 680px) {
  .item-grid {
    grid-template-columns: 1fr;
  }
}
</style>
