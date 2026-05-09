/**
 * 学生报到状态页。
 * 以进度环和流程步骤图展示报到进度，显示当前步骤和下一步待办事项。
 * 主要接口：getCheckin
 */
<script setup>
import { computed, onMounted, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import AppLayout from '../../components/AppLayout.vue';
import CheckinStepCard from '../../components/CheckinStepCard.vue';
import DataSection from '../../components/DataSection.vue';
import ProgressRing from '../../components/ProgressRing.vue';
import StatusTag from '../../components/StatusTag.vue';
import { downloadMyFile, getCheckin, submitPayment, withdrawPayment } from '../../api/student';
import { CHECKIN_FLOW, buildCheckinSteps, formatDateTime, getStatusMeta } from '../../utils/status';

const MAX_FILE_SIZE = 20 * 1024 * 1024;
const ALLOWED_MIME_TYPES = ['application/pdf', 'image/jpeg', 'image/png'];
const ALLOWED_EXTENSIONS = ['pdf', 'jpg', 'jpeg', 'png'];

const loading = ref(false);
const paymentSubmitting = ref(false);
const paymentWithdrawing = ref(false);
const paymentNote = ref('');
const checkin = ref({});
const progressPercent = computed(() => Math.max(0, Math.min(Number(checkin.value.progressPercent || 0), 100)));
const steps = computed(() => buildCheckinSteps(checkin.value));
const activeStep = computed(() => steps.value.find((item) => item.state === 'active') || steps.value[steps.value.length - 1]);
const currentStepText = computed(() => getStatusMeta(checkin.value.currentStep || 'NOT_STARTED', 'step').text);
const paymentStatusText = computed(() => {
  if (Number(checkin.value.paid) === 1) {
    return '已确认缴费';
  }
  if (Number(checkin.value.paymentSubmitted) === 1) {
    return '已提交凭证，待确认';
  }
  return '未提交凭证';
});
const canSubmitPayment = computed(() => Number(checkin.value.paid) !== 1);
const canWithdrawPayment = computed(() => Number(checkin.value.paid) !== 1 && Number(checkin.value.paymentSubmitted) === 1);

async function loadData() {
  loading.value = true;
  try {
    checkin.value = (await getCheckin()) || {};
    paymentNote.value = checkin.value.paymentProofNote || '';
  } finally {
    loading.value = false;
  }
}

function validateUploadFile(file) {
  if (file.size > MAX_FILE_SIZE) {
    ElMessage.error('上传文件不能超过 20MB。');
    return false;
  }
  const extension = String(file.name || '').split('.').pop()?.toLowerCase() || '';
  const mimeOk = ALLOWED_MIME_TYPES.includes(file.type);
  const extOk = ALLOWED_EXTENSIONS.includes(extension);
  if (!mimeOk || !extOk) {
    ElMessage.error('请上传 PDF、JPG 或 PNG 格式文件。');
    return false;
  }
  return true;
}

async function handleSubmitPayment(uploadFile) {
  const rawFile = uploadFile?.raw || uploadFile;
  if (!rawFile || !canSubmitPayment.value) {
    return;
  }
  if (!validateUploadFile(rawFile)) {
    return;
  }
  paymentSubmitting.value = true;
  try {
    await submitPayment(rawFile, paymentNote.value);
    ElMessage.success('缴费凭证已提交');
    await loadData();
  } finally {
    paymentSubmitting.value = false;
  }
}

async function handleWithdrawPayment() {
  await ElMessageBox.confirm('确认撤回当前缴费凭证？撤回后管理员将无法继续确认缴费。', '撤回缴费凭证', {
    type: 'warning',
  });
  paymentWithdrawing.value = true;
  try {
    await withdrawPayment();
    ElMessage.success('缴费凭证已撤回');
    await loadData();
  } finally {
    paymentWithdrawing.value = false;
  }
}

async function handleDownloadPaymentProof() {
  if (!checkin.value.paymentProofFileId) {
    return;
  }
  await downloadMyFile(checkin.value.paymentProofFileId);
}

onMounted(loadData);
</script>

<template>
  <AppLayout role="STUDENT" role-label="学生端">
    <template #hero>
      <h1 class="section-title">报到状态</h1>
      <p class="section-subtitle">查看本人报到流程、进度百分比、当前步骤和异常提醒。</p>
    </template>

    <section v-loading="loading" class="checkin-page">
      <div class="status-overview">
        <ProgressRing
          :percentage="progressPercent"
          title="报到进度"
          :subtitle="checkin.finalChecked ? '最终报到已完成' : `当前：${activeStep?.label || '--'}`"
        />

        <section class="panel-card status-summary">
          <div class="status-summary__head">
            <div>
              <h3>当前状态</h3>
              <p>根据 `checkin_status.current_step` 和各节点完成字段展示</p>
            </div>
            <StatusTag :value="checkin.currentStep" category="step" />
          </div>

          <div class="status-summary__grid">
            <article>
              <span>当前步骤</span>
              <strong>{{ currentStepText }}</strong>
            </article>
            <article>
              <span>下一步</span>
              <strong>{{ activeStep?.done ? '流程完成' : activeStep?.label || '--' }}</strong>
            </article>
            <article :class="checkin.abnormalFlag === 1 ? 'is-danger' : 'is-clear'">
              <span>异常状态</span>
              <strong>{{ checkin.abnormalFlag === 1 ? '需处理' : '正常' }}</strong>
            </article>
          </div>

          <div v-if="checkin.abnormalFlag === 1" class="abnormal-alert">
            {{ checkin.abnormalReason || '请联系辅导员或管理员处理' }}
          </div>
        </section>
      </div>

      <DataSection title="流程总览" subtitle="状态来自 checkin_status 表">
        <CheckinStepCard :checkin="checkin" />
      </DataSection>

      <DataSection title="缴费凭证" subtitle="学生先提交凭证，管理员或辅导员后确认缴费">
        <div class="payment-panel">
          <div class="payment-panel__summary">
            <article>
              <span>当前状态</span>
              <strong>{{ paymentStatusText }}</strong>
            </article>
            <article>
              <span>提交时间</span>
              <strong>{{ formatDateTime(checkin.paymentSubmittedTime) }}</strong>
            </article>
            <article>
              <span>确认时间</span>
              <strong>{{ formatDateTime(checkin.paidTime) }}</strong>
            </article>
          </div>

          <el-input
            v-model="paymentNote"
            type="textarea"
            :rows="3"
            maxlength="255"
            show-word-limit
            :disabled="!canSubmitPayment"
            placeholder="可选填写缴费渠道、凭证号或备注说明"
          />

          <div class="payment-panel__actions">
            <el-upload
              v-if="canSubmitPayment"
              :show-file-list="false"
              :auto-upload="false"
              :on-change="handleSubmitPayment"
              :disabled="paymentSubmitting"
            >
              <el-button type="primary" :loading="paymentSubmitting">
                {{ checkin.paymentSubmitted === 1 ? '重新上传凭证' : '上传并提交凭证' }}
              </el-button>
            </el-upload>
            <el-button v-if="checkin.paymentProofFileId" text type="primary" @click="handleDownloadPaymentProof">下载当前凭证</el-button>
            <el-button
              v-if="canWithdrawPayment"
              type="warning"
              plain
              :loading="paymentWithdrawing"
              @click="handleWithdrawPayment"
            >
              撤回凭证
            </el-button>
          </div>

          <p class="payment-panel__hint">
            {{
              checkin.paid === 1
                ? '管理员已确认缴费，当前凭证仅供查看。'
                : checkin.paymentSubmitted === 1
                  ? '凭证已提交，请等待管理员或辅导员确认缴费。'
                  : '请上传 PDF、JPG 或 PNG 格式的缴费凭证，提交后管理员才能确认缴费。'
            }}
          </p>
        </div>
      </DataSection>

      <DataSection title="节点明细" subtitle="每个节点的完成状态和时间">
        <el-table :data="CHECKIN_FLOW" empty-text="暂无报到节点">
          <el-table-column prop="label" label="节点" min-width="140" />
          <el-table-column label="状态" width="140">
            <template #default="{ row }">
              <StatusTag :value="checkin[row.key]" category="boolean" />
            </template>
          </el-table-column>
          <el-table-column label="完成时间" min-width="180">
            <template #default="{ row }">{{ formatDateTime(checkin[row.timeKey]) }}</template>
          </el-table-column>
        </el-table>
      </DataSection>
    </section>
  </AppLayout>
</template>

<style scoped>
.checkin-page {
  display: grid;
  gap: 18px;
}

.status-overview {
  display: grid;
  grid-template-columns: 280px minmax(0, 1fr);
  gap: 18px;
}

.status-summary {
  display: grid;
  gap: 18px;
  padding: 24px;
}

.status-summary__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.status-summary__head h3 {
  margin: 0;
  color: var(--color-text);
  font-size: 24px;
}

.status-summary__head p {
  margin: 8px 0 0;
  color: var(--color-text-soft);
  font-size: 13px;
}

.status-summary__grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}

.status-summary__grid article {
  display: grid;
  gap: 8px;
  border-radius: 18px;
  padding: 18px;
  background: rgba(238, 242, 255, 0.62);
}

.status-summary__grid article.is-danger {
  background: rgba(239, 68, 68, 0.12);
}

.status-summary__grid article.is-clear {
  background: rgba(16, 185, 129, 0.12);
}

.status-summary__grid span {
  color: var(--color-text-soft);
  font-size: 13px;
}

.status-summary__grid strong {
  color: var(--color-text);
  font-size: 18px;
}

.payment-panel {
  display: grid;
  gap: 16px;
}

.payment-panel__summary {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}

.payment-panel__summary article {
  display: grid;
  gap: 8px;
  border-radius: 18px;
  padding: 18px;
  background: rgba(250, 245, 255, 0.75);
}

.payment-panel__summary span,
.payment-panel__hint {
  color: var(--color-text-soft);
  font-size: 13px;
}

.payment-panel__summary strong {
  color: var(--color-text);
  font-size: 17px;
}

.payment-panel__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.abnormal-alert {
  border-radius: 16px;
  padding: 14px 16px;
  color: #991b1b;
  background: rgba(239, 68, 68, 0.12);
  font-weight: 600;
}

@media (max-width: 900px) {
  .status-overview,
  .status-summary__grid,
  .payment-panel__summary {
    grid-template-columns: 1fr;
  }
}
</style>
