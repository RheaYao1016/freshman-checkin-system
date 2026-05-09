/**
 * 导入导出页(管理员端)。
 * 支持CSV导入新生、导出筛选结果、下载导入模板和示例、
 * 查看导入批次历史及错误详情。
 * 主要接口：importStudents、exportStudents、getImportBatches、getImportErrors
 */
<script setup>
import { computed, onMounted, reactive, ref } from 'vue';
import { ElMessage, genFileId } from 'element-plus';
import AppLayout from '../../components/AppLayout.vue';
import DataSection from '../../components/DataSection.vue';
import {
  downloadStudentSample as downloadStudentSampleApi,
  downloadStudentTemplate,
  exportStudents,
  getImportBatches,
  getImportErrors,
  getStudents,
  importStudents,
  rebuildIdentifiers,
} from '../../api/admin';
import { formatDateTime } from '../../utils/status';

const exporting = ref(false);
const importing = ref(false);
const selectedFile = ref(null);
const uploadRef = ref(null);
const batchLoading = ref(false);
const batches = ref([]);
const total = ref(0);
const errorDialogVisible = ref(false);
const errorRecords = ref([]);
const currentBatch = ref(null);
const rawDataDialogVisible = ref(false);
const currentRawRecord = ref(null);
const previewLoading = ref(false);
const previewRecords = ref([]);
const previewTotal = ref(0);
const previewLoaded = ref(false);
const lastPreviewQuery = ref(null);
const sampleType = ref('dynamic');
const rebuildingIdentifiers = ref(false);

const sampleOptions = [
  { label: '动态示例（优先课堂使用）', value: 'dynamic' },
  { label: '历史单班示例：软件工程2601班', value: 'se2601' },
  { label: '历史单班示例：计算机2601班', value: 'cs2601' },
  { label: '历史单班示例：会计2601班', value: 'acc2601' },
  { label: '历史混合示例', value: 'mixed' },
  { label: '历史重复示例', value: 'duplicate' },
];
const exportExamplePreset = ref('');
const exportExampleOptions = [
  { label: '2026 已最终报到范例', value: 'finalCheckedOnly' },
  { label: '2026 异常学生范例', value: 'abnormalOnly' },
];
const exportExampleQueries = {
  finalCheckedOnly: {
    keyword: '',
    finalChecked: '1',
    abnormalFlag: '',
  },
  abnormalOnly: {
    keyword: '',
    finalChecked: '',
    abnormalFlag: '1',
  },
};

const importFieldLabels = {
  admissionNo: '录取编号',
  studentNo: '学号（旧模板列，系统忽略）',
  name: '姓名',
  gender: '性别',
  idCard: '身份证号',
  birthDate: '出生日期',
  enrollmentYear: '入学年份',
  collegeCode: '学院编码',
  majorCode: '专业编码',
  classCode: '班级编码',
  dormRoomId: '宿舍房间',
  admissionType: '录取类型',
  studentStatus: '学籍状态',
  phone: '手机号',
  email: '邮箱',
  username: '登录账号',
  row: '整行数据',
};

const exportQuery = reactive({
  keyword: '',
  finalChecked: '',
  abnormalFlag: '',
  pageNum: 1,
  pageSize: 10,
});

const batchQuery = reactive({
  keyword: '',
  status: '',
  sortBy: '',
  sortOrder: '',
  pageNum: 1,
  pageSize: 10,
});

const batchSummary = computed(() => {
  const successCount = batches.value.reduce((sum, item) => sum + Number(item.successCount || 0), 0);
  const failCount = batches.value.reduce((sum, item) => sum + Number(item.failCount || 0), 0);
  const latestBatch = [...batches.value]
    .sort((a, b) => new Date(b.importTime || 0).getTime() - new Date(a.importTime || 0).getTime())[0];

  return [
    { label: '当前页批次数', value: `${batches.value.length} 个` },
    { label: '成功导入行数', value: `${successCount} 行` },
    { label: '失败行数', value: `${failCount} 行` },
    { label: '最近导入时间', value: latestBatch?.importTime ? formatDateTime(latestBatch.importTime) : '暂无记录' },
  ];
});

const exportParams = computed(() => ({
  keyword: exportQuery.keyword || undefined,
  finalChecked: exportQuery.finalChecked === '' ? undefined : Number(exportQuery.finalChecked),
  abnormalFlag: exportQuery.abnormalFlag === '' ? undefined : Number(exportQuery.abnormalFlag),
}));

const previewDirty = computed(() => {
  if (!lastPreviewQuery.value) {
    return false;
  }
  return JSON.stringify(exportParams.value) !== JSON.stringify(lastPreviewQuery.value);
});

function batchStatusType(status) {
  return {
    SUCCESS: 'success',
    PARTIAL_SUCCESS: 'warning',
    FAILED: 'danger',
  }[status] || 'info';
}

function batchStatusText(status) {
  return {
    SUCCESS: '成功',
    PARTIAL_SUCCESS: '部分成功',
    FAILED: '失败',
  }[status] || status || '--';
}

async function loadBatches() {
  batchLoading.value = true;
  try {
    const data = await getImportBatches(batchQuery);
    batches.value = data?.records || [];
    total.value = Number(data?.total || 0);
  } finally {
    batchLoading.value = false;
  }
}

function handleSelectFile(file) {
  selectedFile.value = file.raw || file || null;
}

function clearSelectedUpload() {
  selectedFile.value = null;
  uploadRef.value?.clearFiles();
}

function handleFileExceed(files) {
  const nextFile = files?.[0];
  if (!nextFile || !uploadRef.value) {
    return;
  }
  uploadRef.value.clearFiles();
  nextFile.uid = genFileId();
  uploadRef.value.handleStart(nextFile);
  selectedFile.value = nextFile;
}

async function handleSampleDownload() {
  await downloadStudentSampleApi(sampleType.value);
}

function applyExportExampleQuery(presetValue) {
  const preset = exportExampleQueries[presetValue];
  if (!preset) {
    return false;
  }
  exportQuery.keyword = preset.keyword;
  exportQuery.finalChecked = preset.finalChecked;
  exportQuery.abnormalFlag = preset.abnormalFlag;
  exportQuery.pageNum = 1;
  return true;
}

async function handleExportExampleChange(value) {
  const applied = applyExportExampleQuery(value);
  if (!applied) {
    return;
  }
  await loadPreview();
}

async function handleImport() {
  if (!selectedFile.value) {
    ElMessage.warning('请先选择 CSV 文件');
    return;
  }
  importing.value = true;
  try {
    const result = await importStudents(selectedFile.value);
    if (Number(result?.failCount || 0) > 0) {
      ElMessage.warning(`导入完成：成功 ${result.successCount || 0} 行，失败 ${result.failCount || 0} 行`);
    } else {
      ElMessage.success(`导入成功，共 ${result?.successCount || 0} 行`);
    }
    await loadBatches();
    if (Number(result?.failCount || 0) > 0 && result?.batchId) {
      await viewErrors({
        id: result.batchId,
        batchNo: result.batchNo,
      });
    }
  } finally {
    clearSelectedUpload();
    importing.value = false;
  }
}

async function handleRebuildIdentifiers() {
  rebuildingIdentifiers.value = true;
  try {
    const updatedCount = await rebuildIdentifiers();
    ElMessage.success(`编号重建完成，共更新 ${updatedCount || 0} 条学生编号记录`);
    if (previewLoaded.value) {
      await loadPreview();
    }
  } finally {
    rebuildingIdentifiers.value = false;
  }
}

async function loadPreview() {
  previewLoading.value = true;
  try {
    const data = await getStudents({
      ...exportParams.value,
      pageNum: exportQuery.pageNum,
      pageSize: exportQuery.pageSize,
    });
    previewRecords.value = data?.records || [];
    previewTotal.value = Number(data?.total || 0);
    previewLoaded.value = true;
    lastPreviewQuery.value = { ...exportParams.value };
  } finally {
    previewLoading.value = false;
  }
}

function handlePreview() {
  exportQuery.pageNum = 1;
  loadPreview();
}

function handlePreviewPageChange() {
  if (previewLoaded.value) {
    loadPreview();
  }
}

async function handleExport() {
  if (!previewLoaded.value || !lastPreviewQuery.value || previewDirty.value) {
    ElMessage.warning('请先按当前筛选条件执行查询 / 预览，再导出 CSV');
    return;
  }
  exporting.value = true;
  try {
    await exportStudents(lastPreviewQuery.value);
  } finally {
    exporting.value = false;
  }
}

async function viewErrors(batch) {
  currentBatch.value = batch;
  errorRecords.value = await getImportErrors(batch.id);
  errorDialogVisible.value = true;
}

function displayErrorField(field) {
  return importFieldLabels[field] || field || '--';
}

function displayErrorType(type) {
  return type || '业务校验失败';
}

function errorTypeTag(type) {
  return {
    必填缺失: 'warning',
    格式错误: 'danger',
    基础数据不存在: 'info',
    编码关系不匹配: 'warning',
    唯一性冲突: 'danger',
    年份不一致: 'warning',
    业务校验失败: 'info',
  }[type] || 'info';
}

function openRawData(record) {
  currentRawRecord.value = record;
  rawDataDialogVisible.value = true;
}

function hasOverflowText(value) {
  return String(value || '').length > 28;
}

function handleBatchSortChange({ prop, order }) {
  batchQuery.sortBy = order ? prop : '';
  batchQuery.sortOrder = order || '';
  batchQuery.pageNum = 1;
  loadBatches();
}

onMounted(loadBatches);
</script>

<template>
  <AppLayout role="ADMIN" role-label="管理员端">
    <template #hero>
      <h1 class="section-title">导入导出</h1>
      <p class="section-subtitle">下载学生导入模板、导出当前报到状态，并查看历史导入批次和错误记录。</p>
    </template>

    <DataSection title="导出学生状态" subtitle="先预览筛选结果，再按相同条件导出 CSV">
      <el-form :model="exportQuery" label-width="84px" class="export-form">
        <el-form-item label="关键字"><el-input v-model="exportQuery.keyword" clearable placeholder="姓名 / 录取编号 / 学号" /></el-form-item>
        <el-form-item label="最终报到">
          <el-select v-model="exportQuery.finalChecked" clearable>
            <el-option label="已报到" value="1" />
            <el-option label="未报到" value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="异常">
          <el-select v-model="exportQuery.abnormalFlag" clearable>
            <el-option label="异常" value="1" />
            <el-option label="正常" value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="导出范例">
          <el-select v-model="exportExamplePreset" clearable placeholder="选择后自动预览" @change="handleExportExampleChange">
            <el-option v-for="item in exportExampleOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item class="filter-actions">
          <div class="toolbar-actions">
            <el-button @click="downloadStudentTemplate">下载模板</el-button>
            <div class="sample-download-group">
              <el-select v-model="sampleType" class="sample-select">
                <el-option v-for="item in sampleOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
              <el-button @click="handleSampleDownload">下载示例 CSV</el-button>
            </div>
            <el-button type="primary" @click="handlePreview">查询 / 预览</el-button>
            <el-button type="success" :loading="exporting" :disabled="!previewLoaded || previewDirty" @click="handleExport">
              导出 CSV
            </el-button>
          </div>
        </el-form-item>
      </el-form>
      <div class="guide-block">
        <p>当前导出将按上方筛选条件生成 CSV。请先点击“查询 / 预览”，确认列表无误后再导出。</p>
        <p>“导出范例”会直接套用一组固定筛选条件，并立即刷新下面的“导出预览”。选择哪个范例，预览和最终导出就是哪一组数据。</p>
        <p>课堂导入优先使用“动态示例”，它会基于当前数据库自动避开已占用的录取编号、身份证号和登录账号冲突。</p>
        <p>仓库中的静态成功示例请看 `docs/examples/examples_5/`；静态失败示例请看 `docs/examples/examples_6/`；导出预览与最终导出对照示例请看 `docs/examples/examples_7/`。</p>
        <p>如果 CSV 文件在 Windows 本机，例如 `C:\Users\...`，服务器不能直接读取该路径。正确做法是在浏览器中点击“选择 CSV 文件”，上传文件内容。</p>
        <p>导入文件建议使用 UTF-8 编码，表头必须与系统模板一致。录取编号必须满足“ADM + 入学年份 + 4 位顺序号”，且年份必须与 `enrollmentYear` 一致。</p>
        <p>新模板不再填写 `studentNo`，系统会按“入学年份 + 学院学号段 + 4 位顺序号”自动生成学号。</p>
        <p>旧模板如果仍带 `studentNo` 列，系统会兼容读取但忽略该列内容。历史 `examples_1-4` 主要用于说明格式和旧批次，不再作为“当前可直接成功导入”的主入口。</p>
        <p>`examples_6` 中的失败文件都是“表头正确但业务校验故意失败”的示例，便于课堂演示重复录取编号、录取编号年份不一致、班级与专业不匹配等错误提示。</p>
        <p>导入前请先确认相关学院已经配置 4 位学号段，否则系统会直接拦截导入。</p>
        <p>当前真实可用班级示例仅提供 `SE2601`、`CS2601`、`ACC2601`。`工商管理` 专业存在，但运行库没有对应 `class_info`，因此未提供“工商管理2601班示例”。</p>
        <p>当前导出范例固定基于 `2026` 运行库；`examples_7` 已同步保存“2026 已最终报到范例”和“2026 异常学生范例”的预览版与导出版快照。</p>
      </div>
    </DataSection>

    <DataSection v-if="previewLoaded" v-loading="previewLoading" title="导出预览" subtitle="以下列表就是当前导出筛选范围">
      <div class="preview-head">
        <span class="badge-soft status-info">共 {{ previewTotal }} 人</span>
        <span v-if="previewDirty" class="badge-soft status-warning">筛选条件已变更，请重新预览</span>
      </div>
      <el-table :data="previewRecords" stripe empty-text="当前筛选条件下暂无学生">
        <el-table-column prop="admissionNo" label="录取编号" min-width="140" />
        <el-table-column prop="studentNo" label="学号" min-width="120" />
        <el-table-column prop="name" label="姓名" width="110" />
        <el-table-column prop="collegeName" label="学院" min-width="120" />
        <el-table-column prop="className" label="班级" min-width="130" />
        <el-table-column prop="currentStep" label="当前步骤" min-width="130" />
        <el-table-column prop="finalChecked" label="最终报到" width="100" />
        <el-table-column prop="abnormalFlag" label="异常" width="90" />
      </el-table>
      <div class="pager">
        <el-pagination
          v-model:current-page="exportQuery.pageNum"
          v-model:page-size="exportQuery.pageSize"
          :total="previewTotal"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          @change="handlePreviewPageChange"
        />
      </div>
    </DataSection>

    <DataSection title="导入学生基础数据" subtitle="按模板上传 CSV，支持逐行校验并保留错误记录">
      <div class="import-panel">
        <el-upload
          ref="uploadRef"
          :show-file-list="true"
          :auto-upload="false"
          :limit="1"
          :on-change="handleSelectFile"
          :on-exceed="handleFileExceed"
        >
          <el-button>选择 CSV 文件</el-button>
        </el-upload>
        <el-button type="primary" :loading="importing" @click="handleImport">开始导入</el-button>
        <el-button type="warning" plain :loading="rebuildingIdentifiers" @click="handleRebuildIdentifiers">全量重建编号</el-button>
      </div>
    </DataSection>

    <section class="summary-grid">
      <article v-for="item in batchSummary" :key="item.label" class="summary-card panel-card">
        <span>{{ item.label }}</span>
        <strong>{{ item.value }}</strong>
      </article>
    </section>

    <DataSection v-loading="batchLoading" title="导入批次" subtitle="查看成功、失败统计和错误明细">
      <el-form :model="batchQuery" inline class="inline-form">
        <el-form-item label="关键字"><el-input v-model="batchQuery.keyword" clearable placeholder="批次号 / 文件名" /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="batchQuery.status" clearable>
            <el-option label="成功" value="SUCCESS" />
            <el-option label="部分成功" value="PARTIAL_SUCCESS" />
            <el-option label="失败" value="FAILED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadBatches">查询</el-button>
        </el-form-item>
      </el-form>

        <el-table :data="batches" stripe empty-text="暂无导入批次" @sort-change="handleBatchSortChange">
        <el-table-column prop="batchNo" label="批次号" min-width="180" />
        <el-table-column prop="fileName" label="文件名" min-width="180" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="140">
          <template #default="{ row }">
            <el-tag round effect="light" :type="batchStatusType(row.status)">
              {{ batchStatusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="totalCount" label="总行数" width="100" sortable="custom" />
        <el-table-column prop="successCount" label="成功" width="100" sortable="custom" />
        <el-table-column prop="failCount" label="失败" width="100" sortable="custom" />
        <el-table-column prop="importTime" label="导入时间" min-width="170" sortable="custom">
          <template #default="{ row }">{{ formatDateTime(row.importTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="120">
          <template #default="{ row }">
            <el-button text type="primary" @click="viewErrors(row)">错误明细</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="batchQuery.pageNum"
          v-model:page-size="batchQuery.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          @change="loadBatches"
        />
      </div>
    </DataSection>

    <el-dialog v-model="errorDialogVisible" :title="`错误记录 - ${currentBatch?.batchNo || ''}`" width="980px">
      <el-table :data="errorRecords" stripe empty-text="无错误记录" class="error-table">
        <el-table-column prop="rowNo" label="行号" width="90" />
        <el-table-column label="字段" width="140">
          <template #default="{ row }">
            <span>{{ displayErrorField(row.errorField) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="140">
          <template #default="{ row }">
            <el-tag size="small" effect="light" :type="errorTypeTag(row.errorType)">
              {{ displayErrorType(row.errorType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="错误信息" min-width="280">
          <template #default="{ row }">
            <div class="error-message-cell">{{ row.errorMessage }}</div>
            <div v-if="row.reasonExplanation" class="error-help-text">原因：{{ row.reasonExplanation }}</div>
            <div v-if="row.resolutionSuggestion" class="error-help-text">建议：{{ row.resolutionSuggestion }}</div>
          </template>
        </el-table-column>
        <el-table-column label="原始值或原始摘要" width="300">
          <template #default="{ row }">
            <div class="raw-data-cell">
              <span class="raw-data-preview">{{ row.rawData || '--' }}</span>
              <el-button v-if="hasOverflowText(row.rawData)" text type="primary" @click="openRawData(row)">展开</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <el-dialog v-model="rawDataDialogVisible" title="原始值或原始摘要" width="640px">
      <pre class="raw-data-full">{{ currentRawRecord?.rawData || '--' }}</pre>
    </el-dialog>
  </AppLayout>
</template>

<style scoped>
.summary-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 18px;
  margin-bottom: 18px;
}

.summary-card {
  display: grid;
  gap: 10px;
  padding: 22px;
}

.summary-card span {
  color: var(--color-text-soft);
  font-size: 14px;
}

.summary-card strong {
  color: var(--color-text);
  font-family: 'Poppins', 'Noto Sans SC', sans-serif;
  font-size: 28px;
}

.export-form {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 4px 14px;
}

.filter-actions {
  align-items: flex-end;
}

.toolbar-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  justify-content: flex-end;
  width: 100%;
}

.toolbar-actions :deep(.el-button) {
  min-width: 132px;
  height: 40px;
}

.sample-download-group {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.sample-select {
  width: 240px;
}

.guide-block {
  display: grid;
  gap: 8px;
  margin-top: 6px;
  border-radius: 16px;
  padding: 14px 16px;
  background: rgba(239, 246, 255, 0.82);
  color: var(--color-text-soft);
  line-height: 1.7;
}

.guide-block p {
  margin: 0;
}

.preview-head {
  display: flex;
  align-items: center;
  gap: 12px;
  justify-content: space-between;
  margin-bottom: 14px;
  flex-wrap: wrap;
}

.import-panel {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
  justify-content: space-between;
}

.import-panel :deep(.el-button) {
  min-width: 132px;
  height: 40px;
}

.import-panel :deep(.el-upload) {
  display: inline-flex;
}

.inline-form {
  margin-bottom: 18px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
}

.error-table :deep(.el-table__cell) {
  vertical-align: top;
}

.error-message-cell {
  white-space: pre-line;
  line-height: 1.7;
}

.error-help-text {
  margin-top: 6px;
  color: var(--color-text-soft);
  font-size: 12px;
  line-height: 1.6;
}

.raw-data-cell {
  display: flex;
  align-items: flex-start;
  gap: 8px;
}

.raw-data-preview {
  flex: 1;
  min-width: 0;
  display: -webkit-box;
  overflow: hidden;
  line-clamp: 2;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  word-break: break-all;
  line-height: 1.6;
}

.raw-data-full {
  margin: 0;
  white-space: pre-wrap;
  word-break: break-all;
  line-height: 1.7;
  color: var(--color-text);
}

@media (max-width: 920px) {
  .summary-grid,
  .export-form {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .summary-grid,
  .export-form {
    grid-template-columns: 1fr;
  }

  .toolbar-actions {
    width: 100%;
    flex-direction: column;
    align-items: stretch;
  }

  .sample-download-group,
  .sample-select {
    width: 100%;
  }
}
</style>
