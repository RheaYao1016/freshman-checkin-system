/**
 * 学生端工作台首页。
 * 展示报到进度环、分班信息、材料进度条、发放事项卡片，及下一步操作提示。
 * 主要接口：getProfile、getAssignment、getCheckin、getMaterials、getIssuedItems
 */
<script setup>
import { computed, onMounted, ref } from 'vue';
import { ElMessage } from 'element-plus';
import AppLayout from '../../components/AppLayout.vue';
import ProgressFlow from '../../components/ProgressFlow.vue';
import ProgressRing from '../../components/ProgressRing.vue';
import StatCard from '../../components/StatCard.vue';
import { getAssignment, getCheckin, getIssuedItems, getMaterials, getProfile } from '../../api/student';
import { getRealName } from '../../utils/auth';
import { getMaterialDisplayMeta } from '../../utils/status';

const loading = ref(false);
const profile = ref({});
const assignment = ref({});
const checkin = ref({});
const materials = ref([]);
const issuedItems = ref([]);

const progressPercent = computed(() => Math.max(0, Math.min(Number(checkin.value.progressPercent || 0), 100)));
const requiredMaterials = computed(() => materials.value.filter((item) => item.requiredFlag === 1));
const approvedRequiredMaterials = computed(() => requiredMaterials.value.filter((item) => Number(item.progressValid) === 1).length);
const materialPercent = computed(() =>
  requiredMaterials.value.length ? Math.round((approvedRequiredMaterials.value / requiredMaterials.value.length) * 100) : 0,
);

const statusCards = computed(() => {
  const registerState =
    checkin.value.paid && checkin.value.registered
      ? '已完成'
      : checkin.value.paid
        ? '待注册'
        : checkin.value.paymentSubmitted
          ? '待确认缴费'
          : '待提交凭证';

  return [
    {
      title: '信息填报',
      value: checkin.value.infoCompleted ? '已完成' : '待完善',
      subtitle: checkin.value.infoCompletedTime || '请先完善个人信息',
      accent: 'blue',
    },
    {
      title: '材料核验',
      value: `${approvedRequiredMaterials.value}/${requiredMaterials.value.length || 0}`,
      subtitle: requiredMaterials.value.length ? '必交材料审核进度' : '暂无必交材料',
      accent: 'purple',
    },
    {
      title: '缴费注册',
      value: registerState,
      subtitle: checkin.value.registered
        ? '缴费与注册已完成'
        : checkin.value.paymentSubmitted
          ? '学生已提交凭证，等待管理员确认'
          : '需先在学生端上传缴费凭证',
      accent: 'orange',
    },
    {
      title: '最终报到',
      value: checkin.value.finalChecked ? '已完成' : '未完成',
      subtitle: checkin.value.abnormalFlag ? `异常：${checkin.value.abnormalReason || '待处理'}` : '需完成全部前置节点',
      accent: checkin.value.finalChecked ? 'green' : 'red',
    },
  ];
});

const progressSteps = computed(() => {
  const steps = [
    { key: 'info', label: '信息填报', done: checkin.value.infoCompleted === 1 },
    { key: 'materials', label: '材料核验', done: checkin.value.materialCompleted === 1 },
    { key: 'pay', label: '缴费确认', done: checkin.value.paid === 1 },
    { key: 'register', label: '注册确认', done: checkin.value.registered === 1 },
    { key: 'items', label: '领取事项', done: checkin.value.itemsIssued === 1 },
    { key: 'finish', label: '最终报到', done: checkin.value.finalChecked === 1 },
  ];

  const firstPendingIndex = steps.findIndex((item) => !item.done);

  return steps.map((item, index) => ({
    key: item.key,
    label: item.label,
    state: item.done ? 'done' : firstPendingIndex === index ? 'active' : 'todo',
    hint: item.done ? '已完成' : firstPendingIndex === index ? '进行中' : '待完成',
  }));
});

const assignmentRows = computed(() => [
  { label: '学院', value: assignment.value.collegeName || '--' },
  { label: '专业', value: assignment.value.majorName || '--' },
  { label: '班级', value: assignment.value.className || '--' },
  { label: '宿舍', value: [assignment.value.buildingName, assignment.value.roomNo].filter(Boolean).join(' ') || '--' },
  { label: '校区', value: assignment.value.campus || '--' },
  {
    label: '辅导员',
    value:
      assignment.value.counselorList?.length
        ? assignment.value.counselorList.map((item) => `${item.counselorName} ${item.phone || ''}`.trim()).join(' / ')
        : '--',
  },
]);

const nextStepText = computed(() => {
  const firstPending = progressSteps.value.find((item) => item.state === 'active' || item.state === 'todo');
  const materialPending = materials.value.find((item) => item.requiredFlag === 1 && Number(item.progressValid) !== 1);
  const issuedPending = issuedItems.value.find((item) => item.defaultRequired === 1 && item.issueStatus !== 'ISSUED');

  const map = {
    info: '请先完善学生档案与紧急联系人信息，提交后才会进入材料核验。',
    materials: materialPending
      ? `请优先处理材料「${materialPending.materialName}」，当前状态为 ${getMaterialDisplayMeta(materialPending).text || '待提交'}。`
      : '请等待辅导员或管理员完成材料核验。',
    pay: checkin.value.paymentSubmitted
      ? '凭证已提交，请等待管理员或辅导员确认缴费。'
      : '材料核验完成后，请先进入报到状态页上传缴费凭证。',
    register: '缴费完成后，请继续办理注册确认。',
    items: issuedPending ? `请领取「${issuedPending.itemName}」并确认发放。` : '请完成待领取事项。',
    finish: '当前前置节点已基本完成，请前往现场完成最终报到。',
  };

  return map[firstPending?.key] || '全部流程已完成，欢迎开启大学生活。';
});

const topMaterials = computed(() => materials.value.slice(0, 5));
const topItems = computed(() => issuedItems.value.slice(0, 4));

function materialTagClass(status) {
  return {
    APPROVED: 'status-success',
    REJECTED: 'status-danger',
    SUBMITTED: 'status-info',
    PENDING: 'status-warning',
  }[status] || 'status-info';
}

function materialStatusText(status) {
  return {
    APPROVED: '已通过',
    REJECTED: '已驳回',
    SUBMITTED: '已提交/待审核',
    PENDING: '待提交',
  }[status] || status || '--';
}

function issueStatusText(status) {
  return {
    ISSUED: '已发放',
    PENDING: '待领取',
  }[status] || status || '--';
}

function issueTagClass(status) {
  return status === 'ISSUED' ? 'status-success' : 'status-warning';
}

async function loadData() {
  loading.value = true;

  try {
    const [profileRes, assignmentRes, checkinRes, materialsRes, issuedItemsRes] = await Promise.all([
      getProfile(),
      getAssignment(),
      getCheckin(),
      getMaterials(),
      getIssuedItems(),
    ]);

    profile.value = profileRes || {};
    assignment.value = assignmentRes || {};
    checkin.value = checkinRes || {};
    materials.value = Array.isArray(materialsRes) ? materialsRes : [];
    issuedItems.value = Array.isArray(issuedItemsRes) ? issuedItemsRes : [];
  } catch (error) {
    ElMessage.error(error.message || '学生首页加载失败');
  } finally {
    loading.value = false;
  }
}

onMounted(loadData);
</script>

<template>
  <AppLayout role="STUDENT" role-label="学生端">
    <template #hero>
      <h1 class="section-title">欢迎回来，{{ profile.name || getRealName() || '同学' }}！</h1>
      <p class="section-subtitle">请按照报到流程完成所有步骤，系统已自动汇总你的分班、分宿与材料状态。</p>
    </template>

    <section v-loading="loading" class="dashboard-grid">
      <div class="stats-grid">
        <StatCard
          v-for="card in statusCards"
          :key="card.title"
          :title="card.title"
          :value="card.value"
          :subtitle="card.subtitle"
          :accent="card.accent"
        />
      </div>

      <div class="main-grid">
        <div class="content-stack">
          <ProgressFlow :steps="progressSteps" />

          <section class="panel-card info-card">
            <div class="block-header">
              <div>
                <h3>分配信息</h3>
                <p>以下信息全部来自后端分班分宿接口</p>
              </div>
              <div class="badge-soft status-info">总进度 {{ checkin.progressPercent ?? '--' }}%</div>
            </div>
            <div class="info-grid">
              <div v-for="row in assignmentRows" :key="row.label" class="info-row">
                <span>{{ row.label }}</span>
                <strong>{{ row.value }}</strong>
              </div>
            </div>
          </section>

          <div class="dual-grid">
            <section class="panel-card list-card">
              <div class="block-header">
                <div>
                  <h3>材料清单</h3>
                  <p>优先展示前 5 项重点材料</p>
                </div>
              </div>

              <div class="material-progress">
                <div class="material-progress__head">
                  <span>必交材料完成</span>
                  <strong>{{ approvedRequiredMaterials }}/{{ requiredMaterials.length }}</strong>
                </div>
                <div class="material-progress__track">
                  <div class="material-progress__fill" :style="{ width: `${materialPercent}%` }" />
                </div>
              </div>

              <div v-if="topMaterials.length" class="list-stack">
                <article v-for="item in topMaterials" :key="item.studentMaterialId" class="list-row">
                  <div>
                    <strong>{{ item.materialName }}</strong>
                    <span>{{ item.submitMode || '--' }} · {{ item.requiredFlag === 1 ? '必交' : '选交' }}</span>
                  </div>
                  <div :class="['badge-soft', materialTagClass(item.materialStatus)]">
                    {{ materialStatusText(item.materialStatus) }}
                  </div>
                </article>
              </div>
              <div v-else class="empty-state">暂无材料数据</div>
            </section>

            <section class="panel-card list-card">
              <div class="block-header">
                <div>
                  <h3>领取事项</h3>
                  <p>校园卡、钥匙等领取状态总览</p>
                </div>
              </div>

              <div v-if="topItems.length" class="issue-grid">
                <article v-for="item in topItems" :key="item.issueRecordId" class="issue-card">
                  <span class="issue-name">{{ item.itemName }}</span>
                  <strong>{{ issueStatusText(item.issueStatus) }}</strong>
                  <small>{{ item.itemIdentifier || '编号待生成' }}</small>
                  <div :class="['badge-soft', issueTagClass(item.issueStatus)]">
                    {{ issueStatusText(item.issueStatus) }}
                  </div>
                </article>
              </div>
              <div v-else class="empty-state">暂无发放事项数据</div>
            </section>
          </div>
        </div>

        <aside class="side-stack">
          <ProgressRing
            :percentage="progressPercent"
            title="整体进度"
            :subtitle="checkin.finalChecked ? '全部流程已完成' : '按当前报到节点自动计算'"
          />

          <section class="panel-card helper-card">
            <div class="helper-head">
              <h3>下一步提醒</h3>
              <span class="helper-badge">迎新小助手</span>
            </div>
            <p>{{ nextStepText }}</p>
            <div class="helper-meta">
              <div class="helper-meta__item">
                <span>当前步骤</span>
                <strong>{{ checkin.currentStep || 'NOT_STARTED' }}</strong>
              </div>
              <div class="helper-meta__item">
                <span>异常状态</span>
                <strong>{{ checkin.abnormalFlag ? '需处理' : '正常' }}</strong>
              </div>
            </div>
          </section>
        </aside>
      </div>
    </section>
  </AppLayout>
</template>

<style scoped>
.dashboard-grid,
.content-stack,
.side-stack {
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
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: 18px;
}

.block-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}

.block-header h3 {
  margin: 0;
  color: var(--color-text);
  font-size: 24px;
}

.block-header p {
  margin: 8px 0 0;
  color: var(--color-text-soft);
  font-size: 13px;
}

.info-card,
.list-card,
.helper-card {
  padding: 24px;
}

.material-progress {
  display: grid;
  gap: 10px;
  margin-bottom: 16px;
  border-radius: 18px;
  padding: 16px 18px;
  background: rgba(238, 242, 255, 0.62);
}

.material-progress__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.material-progress__head span {
  color: var(--color-text-soft);
  font-size: 13px;
}

.material-progress__head strong {
  color: var(--color-text);
  font-family: 'Poppins', 'Noto Sans SC', sans-serif;
  font-size: 18px;
}

.material-progress__track {
  overflow: hidden;
  height: 10px;
  border-radius: 999px;
  background: rgba(226, 232, 240, 0.95);
}

.material-progress__fill {
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(135deg, #3b82f6, #10b981);
  transition: width 0.24s ease;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.info-row {
  display: grid;
  gap: 8px;
  border-radius: 18px;
  padding: 18px;
  background: rgba(238, 242, 255, 0.62);
}

.info-row span {
  color: var(--color-text-soft);
  font-size: 13px;
}

.info-row strong {
  color: var(--color-text);
  font-size: 18px;
}

.dual-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px;
}

.list-stack {
  display: grid;
  gap: 12px;
}

.list-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  border-radius: 18px;
  padding: 16px 18px;
  background: rgba(248, 250, 252, 0.88);
}

.list-row strong,
.issue-name {
  color: var(--color-text);
  font-size: 16px;
}

.list-row span,
.issue-card small {
  margin-top: 6px;
  color: var(--color-text-soft);
  font-size: 13px;
}

.issue-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.issue-card {
  display: grid;
  gap: 8px;
  border-radius: 20px;
  padding: 18px;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.95), rgba(238, 242, 255, 0.72));
  box-shadow: inset 0 0 0 1px rgba(148, 163, 184, 0.14);
}

.issue-card strong {
  color: #1d4ed8;
  font-size: 24px;
}

.helper-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.helper-head h3 {
  margin: 0;
  color: var(--color-text);
  font-size: 24px;
}

.helper-badge {
  border-radius: 999px;
  padding: 8px 12px;
  color: #fff;
  background: linear-gradient(135deg, #6366f1, #3b82f6);
  font-size: 12px;
  font-weight: 700;
}

.helper-card p {
  margin: 18px 0 0;
  color: var(--color-text);
  font-size: 16px;
  line-height: 1.8;
}

.helper-meta {
  display: grid;
  gap: 12px;
  margin-top: 20px;
}

.helper-meta__item {
  border-radius: 18px;
  padding: 16px 18px;
  background: rgba(238, 242, 255, 0.68);
}

.helper-meta__item span {
  color: var(--color-text-soft);
  font-size: 13px;
}

.helper-meta__item strong {
  display: block;
  margin-top: 8px;
  color: var(--color-text);
  font-size: 18px;
}

@media (max-width: 1180px) {
  .stats-grid,
  .dual-grid,
  .main-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .stats-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .info-grid,
  .issue-grid {
    grid-template-columns: 1fr;
  }
}
</style>
