/**
 * 学生详情页(辅导员端)。
 * 展示本班学生完整信息，支持材料核验、事项发放、缴费确认、注册确认、最终报到。
 * 主要接口：getStudentDetail、reviewMaterial、issueItem、confirmPay、confirmRegister、finalCheckin
 */
<script setup>
import { computed, onMounted, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import AppLayout from '../../components/AppLayout.vue';
import CheckinStepCard from '../../components/CheckinStepCard.vue';
import DataSection from '../../components/DataSection.vue';
import StatusTag from '../../components/StatusTag.vue';
import StudentSummaryCard from '../../components/StudentSummaryCard.vue';
import { confirmPay, confirmRegister, downloadCounselorFile, finalCheckin, getStudentDetail, issueItem, restoreMaterial, reviewMaterial, updateStudentProfile } from '../../api/counselor';
import { ensureActionId } from '../../utils/actionGuard';
import { getCheckinActionState, getIssueActionState } from '../../utils/checkin';
import { PHONE_RULE, PICKUP_OPTIONS, TRANSPORT_OPTIONS } from '../../utils/profileOptions';
import { formatDateTime, getMaterialDisplayMeta, getMaterialFileText, yesNo } from '../../utils/status';

const route = useRoute();
const router = useRouter();
const loading = ref(false);
const detail = ref({ profile: {}, assignment: {}, checkin: {}, materials: [], issuedItems: [] });
const editFormRef = ref(null);
const reviewDialogVisible = ref(false);
const issueDialogVisible = ref(false);
const finalDialogVisible = ref(false);
const finalSyncing = ref(false);
const finalSubmitting = ref(false);
const currentMaterial = ref(null);
const currentIssue = ref(null);
const savingProfile = ref(false);
const reviewForm = reactive({ reviewStatus: 'APPROVED', reviewComment: '' });
const issueForm = reactive({ itemIdentifier: '', remark: '' });
const finalForm = reactive({ remark: '' });
const editForm = reactive(buildEditForm());

const profile = computed(() => detail.value.profile || {});
const assignment = computed(() => detail.value.assignment || {});
const checkin = computed(() => detail.value.checkin || {});
const materials = computed(() => detail.value.materials || []);
const issuedItems = computed(() => detail.value.issuedItems || []);
const actionState = computed(() => getCheckinActionState(checkin.value));
const summary = computed(() => ({
  ...profile.value,
  collegeName: assignment.value.collegeName,
  majorName: assignment.value.majorName,
  className: assignment.value.className,
  dormInfo: [assignment.value.buildingName, assignment.value.roomNo].filter(Boolean).join(' '),
}));

async function loadData() {
  loading.value = true;
  try {
    detail.value = (await getStudentDetail(route.params.id)) || {};
    syncEditForm();
  } finally {
    loading.value = false;
  }
}

function buildEditForm() {
  return {
    phone: '',
    email: '',
    currentAddress: '',
    familyAddress: '',
    emergencyContactName: '',
    emergencyContactRelation: '',
    emergencyContactPhone: '',
    arrivalTime: '',
    arrivalStation: '',
    transportType: '',
    needPickup: 0,
    healthNote: '',
    remark: '',
  };
}

function syncEditForm() {
  Object.assign(editForm, buildEditForm(), {
    phone: profile.value.phone || '',
    email: profile.value.email || '',
    currentAddress: profile.value.currentAddress || '',
    familyAddress: profile.value.familyAddress || '',
    emergencyContactName: profile.value.emergencyContactName || '',
    emergencyContactRelation: profile.value.emergencyContactRelation || '',
    emergencyContactPhone: profile.value.emergencyContactPhone || '',
    arrivalTime: profile.value.arrivalTime || '',
    arrivalStation: profile.value.arrivalStation || '',
    transportType: profile.value.transportType || '',
    needPickup: Number(profile.value.needPickup || 0),
    healthNote: profile.value.healthNote || '',
    remark: profile.value.remark || '',
  });
}

function openReview(row) {
  if (!ensureActionId(row?.studentMaterialId, '核验', '材料记录 ID')) {
    return;
  }
  currentMaterial.value = row;
  reviewForm.reviewStatus = 'APPROVED';
  reviewForm.reviewComment = '';
  reviewDialogVisible.value = true;
}

function openIssue(row) {
  if (!ensureActionId(row?.issueRecordId, '发放', '发放记录 ID')) {
    return;
  }
  currentIssue.value = row;
  issueForm.itemIdentifier = row.itemIdentifier || row.recommendedIdentifier || '';
  issueForm.remark = '';
  issueDialogVisible.value = true;
}

async function submitReview() {
  if (!ensureActionId(currentMaterial.value?.studentMaterialId, '核验', '材料记录 ID')) {
    return;
  }
  await ElMessageBox.confirm(`确认将「${currentMaterial.value.materialName}」审核为 ${reviewForm.reviewStatus}？`, '材料核验确认', {
    type: 'warning',
  });
  await reviewMaterial(currentMaterial.value.studentMaterialId, { ...reviewForm });
  ElMessage.success('材料核验成功');
  reviewDialogVisible.value = false;
  await loadData();
}

async function submitIssue() {
  if (!ensureActionId(currentIssue.value?.issueRecordId, '发放', '发放记录 ID')) {
    return;
  }
  await ElMessageBox.confirm(`确认发放「${currentIssue.value.itemName}」？`, '发放确认', { type: 'warning' });
  await issueItem(currentIssue.value.issueRecordId, { ...issueForm });
  ElMessage.success('发放成功');
  issueDialogVisible.value = false;
  await loadData();
}

async function handleConfirmPay() {
  if (!ensureActionId(profile.value.id, '确认缴费', '学生 ID')) {
    return;
  }
  await ElMessageBox.confirm('确认该学生提交的缴费凭证已核实无误，并完成缴费确认？', '缴费确认', { type: 'warning' });
  await confirmPay(profile.value.id);
  ElMessage.success('缴费已确认');
  await loadData();
}

async function handleConfirmRegister() {
  if (!ensureActionId(profile.value.id, '确认注册', '学生 ID')) {
    return;
  }
  await ElMessageBox.confirm('确认该学生已完成注册？', '注册确认', { type: 'warning' });
  await confirmRegister(profile.value.id);
  ElMessage.success('注册已确认');
  await loadData();
}

function openFinal() {
  return syncFinalCheckinContext(true);
}

async function submitFinal() {
  if (!ensureActionId(profile.value.id, '最终报到', '学生 ID')) {
    return;
  }
  await ElMessageBox.confirm('确认完成最终报到？该操作会写入最终报到状态。', '最终报到确认', { type: 'warning' });
  finalSubmitting.value = true;
  try {
    await syncFinalCheckinContext(false);
    await finalCheckin(profile.value.id, {
      version: checkin.value.version,
      force: false,
      remark: finalForm.remark,
    });
    ElMessage.success('最终报到已完成');
    finalDialogVisible.value = false;
    await loadData();
  } catch (error) {
    if (String(error?.message || '').includes('数据版本已变化')) {
      await loadData();
      ElMessage.warning('页面数据已自动刷新，请再次确认后提交最终报到');
      return;
    }
    throw error;
  } finally {
    finalSubmitting.value = false;
  }
}

async function syncFinalCheckinContext(resetRemark) {
  finalSyncing.value = true;
  try {
    await loadData();
    if (resetRemark) {
      finalForm.remark = '';
    }
    finalDialogVisible.value = true;
  } finally {
    finalSyncing.value = false;
  }
}

async function handleDownload(fileId) {
  if (!ensureActionId(fileId, '下载', '文件 ID')) {
    return;
  }
  await downloadCounselorFile(fileId);
}

async function handleRestoreMaterial(row) {
  if (!ensureActionId(row?.studentMaterialId, '恢复待核验', '材料记录 ID')) {
    return;
  }
  const actionText = row.materialStatus === 'APPROVED' ? '撤回审核' : '恢复待核验';
  const message = row.materialStatus === 'APPROVED'
    ? `确认撤回「${row.materialName}」的通过结果？撤回后材料将回到待核验状态。`
    : `确认将「${row.materialName}」恢复为待核验状态？`;
  await ElMessageBox.confirm(message, actionText, { type: 'warning' });
  await restoreMaterial(row.studentMaterialId);
  ElMessage.success('材料审核已撤回');
  await loadData();
}

function hasHistory(row) {
  return Array.isArray(row.reviewHistory) && row.reviewHistory.length > 0;
}

function materialStatusTagType(row) {
  return getMaterialDisplayMeta(row).type;
}

function materialStatusText(row) {
  return getMaterialDisplayMeta(row).text;
}

function issueAction(row) {
  return getIssueActionState(checkin.value, row);
}

async function handleSaveProfile() {
  if (!ensureActionId(profile.value.id, '保存更新', '学生 ID')) {
    return;
  }
  await editFormRef.value?.validate();
  savingProfile.value = true;
  try {
    await updateStudentProfile(profile.value.id, editForm);
    ElMessage.success('学生补充信息已更新');
    await loadData();
  } finally {
    savingProfile.value = false;
  }
}

const editRules = {
  phone: [{ pattern: PHONE_RULE, message: '请输入 11 位手机号', trigger: 'blur' }],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
  emergencyContactPhone: [{ pattern: PHONE_RULE, message: '请输入 11 位手机号', trigger: 'blur' }],
  currentAddress: [{ max: 255, message: '现住址不能超过 255 个字符', trigger: 'blur' }],
  familyAddress: [{ max: 255, message: '家庭地址不能超过 255 个字符', trigger: 'blur' }],
  emergencyContactName: [{ max: 50, message: '联系人姓名不能超过 50 个字符', trigger: 'blur' }],
  emergencyContactRelation: [{ max: 50, message: '联系人关系不能超过 50 个字符', trigger: 'blur' }],
  arrivalStation: [{ max: 100, message: '到站地点不能超过 100 个字符', trigger: 'blur' }],
  healthNote: [{ max: 255, message: '健康备注不能超过 255 个字符', trigger: 'blur' }],
  remark: [{ max: 255, message: '备注不能超过 255 个字符', trigger: 'blur' }],
};

const arrivalPickerOptions = {
  disabledDate(date) {
    const year = new Date().getFullYear();
    const start = new Date(year - 1, 6, 1).getTime();
    const end = new Date(year + 1, 9, 31, 23, 59, 59).getTime();
    return date.getTime() < start || date.getTime() > end;
  },
};

onMounted(loadData);
</script>

<template>
  <AppLayout role="COUNSELOR" role-label="辅导员端">
    <template #hero>
      <h1 class="section-title">学生详情</h1>
      <p class="section-subtitle">查看本人负责学生的完整报到数据，可处理材料核验、事项发放、缴费确认和注册确认。</p>
    </template>

    <section v-loading="loading" class="detail-page">
      <DataSection title="学生摘要">
        <template #actions>
          <el-button @click="router.back()">返回</el-button>
        </template>
        <div class="detail-content-shell">
          <StudentSummaryCard :student="summary" />
        </div>
      </DataSection>

      <DataSection title="报到状态" subtitle="最终报到需携带当前 version">
        <template #actions>
          <el-tooltip v-if="checkin.paid === 0" :disabled="actionState.confirmPay.enabled" :content="actionState.confirmPay.reason" placement="top">
            <span>
              <el-button type="warning" :disabled="!actionState.confirmPay.enabled" @click="handleConfirmPay">确认缴费</el-button>
            </span>
          </el-tooltip>
          <el-tooltip v-if="checkin.registered === 0" :disabled="actionState.confirmRegister.enabled" :content="actionState.confirmRegister.reason" placement="top">
            <span>
              <el-button type="primary" :disabled="!actionState.confirmRegister.enabled" @click="handleConfirmRegister">确认注册</el-button>
            </span>
          </el-tooltip>
          <el-tooltip v-if="checkin.finalChecked === 0" :disabled="actionState.finalCheckin.enabled" :content="actionState.finalCheckin.reason" placement="top">
            <span>
              <el-button type="success" :disabled="!actionState.finalCheckin.enabled || finalSyncing" :loading="finalSyncing" @click="openFinal">最终报到</el-button>
            </span>
          </el-tooltip>
        </template>
        <div class="detail-content-shell">
          <CheckinStepCard :checkin="checkin" />
          <el-descriptions :column="3" border class="payment-proof-box">
            <el-descriptions-item label="学生缴费提交">
              <el-tag :type="checkin.paymentSubmitted === 1 ? 'primary' : 'info'" effect="light">
                {{ checkin.paymentSubmitted === 1 ? '已提交凭证' : '未提交凭证' }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="提交时间">{{ formatDateTime(checkin.paymentSubmittedTime) }}</el-descriptions-item>
            <el-descriptions-item label="凭证文件">
              <el-button
                v-if="checkin.paymentProofFileId"
                text
                type="primary"
                @click="handleDownload(checkin.paymentProofFileId)"
              >
                {{ checkin.paymentProofFileName || '下载凭证' }}
              </el-button>
              <span v-else>--</span>
            </el-descriptions-item>
            <el-descriptions-item label="凭证备注" :span="3">{{ checkin.paymentProofNote || '--' }}</el-descriptions-item>
          </el-descriptions>
        </div>
      </DataSection>

      <DataSection title="补充信息与分配信息">
        <div class="detail-content-shell">
          <el-descriptions :column="3" border>
            <el-descriptions-item label="手机号">{{ profile.phone || '--' }}</el-descriptions-item>
            <el-descriptions-item label="邮箱">{{ profile.email || '--' }}</el-descriptions-item>
            <el-descriptions-item label="民族">{{ profile.nation || '--' }}</el-descriptions-item>
            <el-descriptions-item label="政治面貌">{{ profile.politicalStatus || '--' }}</el-descriptions-item>
            <el-descriptions-item label="籍贯">{{ profile.nativePlace || '--' }}</el-descriptions-item>
            <el-descriptions-item label="现住址">{{ profile.currentAddress || '--' }}</el-descriptions-item>
            <el-descriptions-item label="家庭地址">{{ profile.familyAddress || '--' }}</el-descriptions-item>
            <el-descriptions-item label="紧急联系人">{{ profile.emergencyContactName || '--' }}</el-descriptions-item>
            <el-descriptions-item label="联系人电话">{{ profile.emergencyContactPhone || '--' }}</el-descriptions-item>
            <el-descriptions-item label="到校时间">{{ formatDateTime(profile.arrivalTime) }}</el-descriptions-item>
            <el-descriptions-item label="到站">{{ profile.arrivalStation || '--' }}</el-descriptions-item>
            <el-descriptions-item label="是否接站">{{ yesNo(profile.needPickup) }}</el-descriptions-item>
            <el-descriptions-item label="校区">{{ assignment.campus || '--' }}</el-descriptions-item>
            <el-descriptions-item label="宿舍">{{ [assignment.buildingName, assignment.roomNo].filter(Boolean).join(' ') || '--' }}</el-descriptions-item>
            <el-descriptions-item label="健康备注">{{ profile.healthNote || '--' }}</el-descriptions-item>
          </el-descriptions>
        </div>
      </DataSection>

      <DataSection title="辅导员可维护信息" subtitle="仅限本班学生的联系方式、到校信息、健康备注与备注维护">
        <div class="detail-content-shell">
          <el-form ref="editFormRef" :model="editForm" :rules="editRules" label-width="100px" class="edit-form-stack">
            <div class="edit-form">
              <el-form-item label="手机号" prop="phone"><el-input v-model="editForm.phone" maxlength="11" show-word-limit /></el-form-item>
              <el-form-item label="邮箱" prop="email"><el-input v-model="editForm.email" /></el-form-item>
              <el-form-item label="现住址" prop="currentAddress"><el-input v-model="editForm.currentAddress" maxlength="255" show-word-limit /></el-form-item>
              <el-form-item label="家庭地址" prop="familyAddress"><el-input v-model="editForm.familyAddress" maxlength="255" show-word-limit /></el-form-item>
              <el-form-item label="紧急联系人" prop="emergencyContactName"><el-input v-model="editForm.emergencyContactName" maxlength="50" show-word-limit /></el-form-item>
              <el-form-item label="联系人关系" prop="emergencyContactRelation"><el-input v-model="editForm.emergencyContactRelation" maxlength="50" show-word-limit /></el-form-item>
              <el-form-item label="联系人电话" prop="emergencyContactPhone"><el-input v-model="editForm.emergencyContactPhone" maxlength="11" show-word-limit /></el-form-item>
              <el-form-item label="到校时间"><el-date-picker v-model="editForm.arrivalTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" :disabled-date="arrivalPickerOptions.disabledDate" /></el-form-item>
              <el-form-item label="到站" prop="arrivalStation"><el-input v-model="editForm.arrivalStation" maxlength="100" show-word-limit /></el-form-item>
              <el-form-item label="交通方式"><el-select v-model="editForm.transportType" placeholder="请选择交通方式"><el-option v-for="item in TRANSPORT_OPTIONS" :key="item" :label="item" :value="item" /></el-select></el-form-item>
              <el-form-item label="接站"><el-radio-group v-model="editForm.needPickup"><el-radio-button v-for="item in PICKUP_OPTIONS" :key="item.value" :label="item.value">{{ item.label }}</el-radio-button></el-radio-group></el-form-item>
              <el-form-item label="健康备注" prop="healthNote"><el-input v-model="editForm.healthNote" maxlength="255" show-word-limit /></el-form-item>
            </div>
            <el-form-item label="辅导员备注" prop="remark" class="edit-form__remark">
              <el-input v-model="editForm.remark" type="textarea" :rows="3" maxlength="255" show-word-limit />
            </el-form-item>
            <div class="edit-actions">
              <el-button @click="syncEditForm">恢复当前值</el-button>
              <el-button type="primary" :loading="savingProfile" @click="handleSaveProfile">保存更新</el-button>
            </div>
          </el-form>
        </div>
      </DataSection>

      <DataSection title="材料清单" subtitle="PENDING 或 SUBMITTED 状态可核验">
        <div class="detail-content-shell detail-table-shell">
          <el-table :data="materials" stripe empty-text="暂无材料数据">
            <el-table-column prop="materialName" label="材料" min-width="160" />
            <el-table-column prop="submitMode" label="提交方式" width="110" />
            <el-table-column label="必需" width="80"><template #default="{ row }">{{ yesNo(row.requiredFlag) }}</template></el-table-column>
            <el-table-column label="状态" width="150">
              <template #default="{ row }">
                <el-tag round effect="light" :type="materialStatusTagType(row)">
                  {{ materialStatusText(row) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="提交时间" min-width="160"><template #default="{ row }">{{ formatDateTime(row.submitTime) }}</template></el-table-column>
            <el-table-column label="核验时间" min-width="160"><template #default="{ row }">{{ formatDateTime(row.reviewTime) }}</template></el-table-column>
            <el-table-column label="核验意见" min-width="220">
              <template #default="{ row }">
                <span :class="{ 'review-danger': row.materialStatus === 'REJECTED' }">{{ row.reviewComment || '--' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="关联文件" min-width="220">
              <template #default="{ row }">{{ getMaterialFileText(row) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="240">
              <template #default="{ row }">
                <div class="material-actions">
                  <el-button v-if="row.latestFileId && row.submitMode !== 'ONSITE' && Number(row.fileAvailable) === 1" text @click="handleDownload(row.latestFileId)">下载</el-button>
                  <el-button
                    v-if="['PENDING', 'SUBMITTED'].includes(row.materialStatus)"
                    text
                    type="primary"
                    @click="openReview(row)"
                  >
                    核验
                  </el-button>
                  <el-button
                    v-if="['APPROVED', 'REJECTED'].includes(row.materialStatus)"
                    text
                    type="warning"
                    @click="handleRestoreMaterial(row)"
                  >
                    {{ row.materialStatus === 'APPROVED' ? '撤回审核' : '恢复待核验' }}
                  </el-button>
                  <el-popover v-if="hasHistory(row)" placement="top-start" trigger="click" width="320">
                    <template #reference>
                      <el-button text>历史</el-button>
                    </template>
                    <div class="history-list">
                      <article v-for="(history, index) in row.reviewHistory" :key="`${row.studentMaterialId}-${index}`" class="history-item">
                        <strong>{{ history.reviewStatus }}</strong>
                        <span>{{ formatDateTime(history.reviewTime) }}</span>
                        <p>{{ history.reviewComment || '无核验意见' }}</p>
                      </article>
                    </div>
                  </el-popover>
                  <span v-if="!row.latestFileId && !['PENDING', 'SUBMITTED', 'REJECTED'].includes(row.materialStatus) && !hasHistory(row)">--</span>
                </div>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </DataSection>

      <DataSection title="发放事项" subtitle="PENDING 状态可直接发放，仅限本人负责班级学生">
        <div class="detail-content-shell detail-table-shell">
          <el-table :data="issuedItems" stripe empty-text="暂无发放事项">
            <el-table-column prop="itemName" label="事项" min-width="140" />
            <el-table-column prop="itemCode" label="编码" min-width="130" />
            <el-table-column label="编号" min-width="180">
              <template #default="{ row }">
                {{ row.itemIdentifier || row.recommendedIdentifier || '--' }}
              </template>
            </el-table-column>
            <el-table-column label="状态" width="120"><template #default="{ row }"><StatusTag :value="row.issueStatus" category="issue" /></template></el-table-column>
            <el-table-column label="发放时间" min-width="160"><template #default="{ row }">{{ formatDateTime(row.issueTime) }}</template></el-table-column>
            <el-table-column label="领取确认" min-width="160"><template #default="{ row }">{{ formatDateTime(row.receiveConfirmTime) }}</template></el-table-column>
            <el-table-column label="操作" width="120">
              <template #default="{ row }">
                <el-tooltip v-if="row.issueStatus === 'PENDING'" :disabled="issueAction(row).enabled" :content="issueAction(row).reason" placement="top">
                  <span>
                    <el-button text type="primary" :disabled="!issueAction(row).enabled" @click="openIssue(row)">发放</el-button>
                  </span>
                </el-tooltip>
                <span v-else>--</span>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </DataSection>
    </section>

    <el-dialog v-model="reviewDialogVisible" title="材料核验" width="460px">
      <el-form :model="reviewForm" label-width="100px">
        <el-form-item label="核验结果">
          <el-radio-group v-model="reviewForm.reviewStatus">
            <el-radio-button label="APPROVED">通过</el-radio-button>
            <el-radio-button label="REJECTED">驳回</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="核验意见">
          <el-input v-model="reviewForm.reviewComment" type="textarea" :rows="4" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitReview">提交核验</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="issueDialogVisible" title="发放事项" width="460px">
      <el-form :model="issueForm" label-width="100px">
        <el-form-item label="发放编号">
          <el-input v-model="issueForm.itemIdentifier" :placeholder="currentIssue?.needIdentifier ? '该事项需要填写编号' : '可选'" />
          <div v-if="currentIssue?.recommendedIdentifier" class="issue-tip">
            推荐编号：{{ currentIssue.recommendedIdentifier }}
          </div>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="issueForm.remark" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="issueDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitIssue">确认发放</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="finalDialogVisible" title="最终报到" width="460px">
      <el-form label-width="80px">
        <el-form-item label="备注">
          <el-input v-model="finalForm.remark" type="textarea" :rows="3" maxlength="255" show-word-limit placeholder="可选，记录最终报到说明" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :disabled="finalSubmitting" @click="finalDialogVisible = false">取消</el-button>
        <el-button type="success" :loading="finalSubmitting" :disabled="finalSyncing" @click="submitFinal">确认最终报到</el-button>
      </template>
    </el-dialog>
  </AppLayout>
</template>

<style scoped>
.detail-page {
  display: grid;
  gap: 18px;
}

.detail-content-shell {
  display: grid;
  grid-template-columns: 84px minmax(0, 1fr);
  width: 100%;
}

.detail-content-shell > * {
  grid-column: 2;
  min-width: 0;
}

.detail-content-shell :deep(.el-descriptions),
.detail-content-shell :deep(.el-form),
.detail-content-shell :deep(.el-table),
.detail-content-shell :deep(.el-date-editor),
.detail-content-shell :deep(.el-select) {
  width: 100%;
  min-width: 0;
}

.detail-content-shell :deep(.el-descriptions__table) {
  table-layout: fixed;
}

.detail-table-shell {
  overflow-x: auto;
}

.payment-proof-box {
  margin-top: 18px;
}

.material-actions {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-wrap: wrap;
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

.issue-tip {
  margin-top: 8px;
  color: var(--color-text-soft);
  font-size: 12px;
  line-height: 1.5;
}

.edit-form {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 4px 14px;
}

.edit-form-stack {
  display: grid;
  gap: 18px;
}

.edit-form__remark {
  margin-bottom: 0;
}

.edit-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

@media (max-width: 860px) {
  .detail-content-shell {
    grid-template-columns: minmax(0, 1fr);
  }

  .detail-content-shell > * {
    grid-column: 1;
  }
}

@media (max-width: 980px) {
  .edit-form {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 680px) {
  .edit-form {
    grid-template-columns: 1fr;
  }

  .edit-actions {
    justify-content: stretch;
    flex-direction: column;
  }
}
</style>
