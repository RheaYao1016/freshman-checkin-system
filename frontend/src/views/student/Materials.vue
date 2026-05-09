/**
 * 学生材料清单页。
 * 展示该学生所有需提交的材料，支持线上上传和线下已提交两种方式。
 * 注意 submitMode：ONLINE=仅线上上传、ONSITE=仅线下提交、BOTH=线上或线下均可。
 * 文件校验：仅PDF/JPG/PNG，≤20MB。
 * 主要接口：getMaterials、uploadMaterial、offlineSubmitMaterial
 */
<script setup>
import { onMounted, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import AppLayout from '../../components/AppLayout.vue';
import DataSection from '../../components/DataSection.vue';
import { downloadMyFile, getMaterials, offlineSubmitMaterial, uploadMaterial, withdrawMaterial } from '../../api/student';
import { formatDateTime, getMaterialDisplayMeta, getMaterialFileText, yesNo } from '../../utils/status';

const MAX_FILE_SIZE = 20 * 1024 * 1024;
const ALLOWED_MIME_TYPES = ['application/pdf', 'image/jpeg', 'image/png'];
const ALLOWED_EXTENSIONS = ['pdf', 'jpg', 'jpeg', 'png'];

const loading = ref(false);
const materials = ref([]);
const uploadingId = ref(null);
const offlineSubmittingId = ref(null);
const withdrawingId = ref(null);

async function loadData() {
  loading.value = true;
  try {
    const data = await getMaterials();
    materials.value = Array.isArray(data) ? data : [];
  } finally {
    loading.value = false;
  }
}

async function handleSelectFile(row, uploadFile) {
  const rawFile = uploadFile?.raw || uploadFile;
  if (!rawFile) {
    return;
  }
  if (!validateUploadFile(rawFile)) {
    return;
  }
  uploadingId.value = row.studentMaterialId;
  try {
    await uploadMaterial(row.studentMaterialId, rawFile);
    ElMessage.success('材料上传成功');
    await loadData();
  } finally {
    uploadingId.value = null;
  }
}

async function handleDownload(fileId) {
  await downloadMyFile(fileId);
}

async function handleOfflineSubmit(row) {
  await ElMessageBox.confirm('确认已线下提交该材料？提交后将等待管理员或辅导员核验。', '线下提交确认', {
    type: 'warning',
  });
  offlineSubmittingId.value = row.studentMaterialId;
  try {
    await offlineSubmitMaterial(row.studentMaterialId);
    ElMessage.success('已提交线下材料，等待核验');
    await loadData();
  } finally {
    offlineSubmittingId.value = null;
  }
}

async function handleWithdraw(row) {
  await ElMessageBox.confirm('确认撤回当前提交？撤回后该材料会回到待提交状态，需要重新上传或重新线下提交。', '撤回提交确认', {
    type: 'warning',
  });
  withdrawingId.value = row.studentMaterialId;
  try {
    await withdrawMaterial(row.studentMaterialId);
    ElMessage.success('材料提交已撤回');
    await loadData();
  } finally {
    withdrawingId.value = null;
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

function hasHistory(row) {
  return Array.isArray(row.reviewHistory) && row.reviewHistory.length > 0;
}

function canUpload(row) {
  return ['ONLINE', 'BOTH'].includes(row.submitMode)
    && (
      ['PENDING', 'REJECTED'].includes(row.materialStatus)
      || (row.materialStatus === 'APPROVED' && Number(row.progressValid) !== 1)
    );
}

function canOfflineSubmit(row) {
  return ['ONSITE', 'BOTH'].includes(row.submitMode) && ['PENDING', 'REJECTED'].includes(row.materialStatus);
}

function materialStatusTagType(row) {
  return getMaterialDisplayMeta(row).type;
}

function materialStatusText(row) {
  return getMaterialDisplayMeta(row).text;
}

onMounted(loadData);
</script>

<template>
  <AppLayout role="STUDENT" role-label="学生端">
    <template #hero>
      <h1 class="section-title">材料清单</h1>
      <p class="section-subtitle">查看本人材料提交、审核结果；线上材料可上传文件，线下材料可标记为已线下提交并等待核验。</p>
    </template>

    <DataSection v-loading="loading" title="我的材料" subtitle="数据来自 `/api/student/materials`">
      <el-table :data="materials" empty-text="暂无材料数据" stripe>
        <el-table-column prop="materialName" label="材料名称" min-width="170" />
        <el-table-column prop="submitMode" label="提交方式" width="120" />
        <el-table-column label="是否必需" width="110">
          <template #default="{ row }">{{ yesNo(row.requiredFlag) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-tag round effect="light" :type="materialStatusTagType(row)">
              {{ materialStatusText(row) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="提交时间" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.submitTime) }}</template>
        </el-table-column>
        <el-table-column label="核验时间" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.reviewTime) }}</template>
        </el-table-column>
        <el-table-column label="核验意见" min-width="220">
          <template #default="{ row }">
            <span :class="{ 'review-danger': row.materialStatus === 'REJECTED' }">{{ row.reviewComment || '--' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="关联文件" min-width="220">
          <template #default="{ row }">
            <div class="file-cell">
              <span class="file-name">{{ getMaterialFileText(row).replace('，无附件', '').replace('无附件', '') }}</span>
              <el-button v-if="row.latestFileId && row.submitMode !== 'ONSITE' && Number(row.fileAvailable) === 1" text type="primary" @click="handleDownload(row.latestFileId)">下载文件</el-button>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="320" fixed="right">
          <template #default="{ row }">
            <div class="actions">
              <el-upload
                v-if="canUpload(row)"
                :show-file-list="false"
                :auto-upload="false"
                :on-change="(file) => handleSelectFile(row, file)"
                :disabled="uploadingId === row.studentMaterialId"
              >
                <el-button type="primary" plain :loading="uploadingId === row.studentMaterialId">
                  {{ ['REJECTED', 'APPROVED'].includes(row.materialStatus) ? '重新上传' : '上传材料' }}
                </el-button>
              </el-upload>
              <el-button
                v-if="canOfflineSubmit(row)"
                type="success"
                plain
                :loading="offlineSubmittingId === row.studentMaterialId"
                @click="handleOfflineSubmit(row)"
              >
                已线下提交
              </el-button>
              <el-button
                v-if="row.materialStatus === 'SUBMITTED'"
                type="warning"
                plain
                :loading="withdrawingId === row.studentMaterialId"
                @click="handleWithdraw(row)"
              >
                撤回提交
              </el-button>
              <el-tag v-if="row.materialStatus === 'SUBMITTED'" type="primary" effect="light">
                {{ row.latestFileId ? '已提交/待审核' : '已线下提交/待审核' }}
              </el-tag>
              <el-tag v-if="row.materialStatus === 'APPROVED'" :type="materialStatusTagType(row)" effect="light">{{ materialStatusText(row) }}</el-tag>
              <el-popover v-if="hasHistory(row)" placement="top-start" trigger="click" width="320">
                <template #reference>
                  <el-button text>查看历史</el-button>
                </template>
                <div class="history-list">
                  <article v-for="(history, index) in row.reviewHistory" :key="`${row.studentMaterialId}-${index}`" class="history-item">
                    <strong>{{ history.reviewStatus }}</strong>
                    <span>{{ formatDateTime(history.reviewTime) }}</span>
                    <p>{{ history.reviewComment || '无核验意见' }}</p>
                  </article>
                </div>
              </el-popover>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </DataSection>
  </AppLayout>
</template>

<style scoped>
.actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  justify-content: flex-start;
}

.file-cell {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.file-name {
  word-break: break-all;
}

.review-danger {
  color: var(--el-color-danger);
  font-weight: 600;
}

.history-list {
  display: grid;
  gap: 10px;
}

.history-item {
  border-radius: 12px;
  padding: 10px 12px;
  background: rgba(248, 250, 252, 0.92);
}

.history-item strong,
.history-item span {
  display: block;
}

.history-item span {
  margin-top: 4px;
  color: var(--color-text-soft);
  font-size: 12px;
}

.history-item p {
  margin: 8px 0 0;
  color: var(--color-text);
  font-size: 13px;
  line-height: 1.6;
}

@media (max-width: 768px) {
  .actions,
  .file-cell {
    align-items: flex-start;
  }
}
</style>
