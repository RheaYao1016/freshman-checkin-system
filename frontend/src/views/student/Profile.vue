/**
 * 学生个人信息页。
 * 展示基础信息(只读)和补充信息(可编辑填报)，首次提交后推进报到流程到信息已填报。
 * 主要接口：getProfile、getCheckin、updateProfile
 */
<script setup>
import { onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import AppLayout from '../../components/AppLayout.vue';
import DataSection from '../../components/DataSection.vue';
import StatusTag from '../../components/StatusTag.vue';
import { getCheckin, getProfile, updateProfile } from '../../api/student';
import {
  CONTACT_RELATION_OPTIONS,
  NATION_OPTIONS,
  PHONE_RULE,
  POLITICAL_STATUS_OPTIONS,
  TRANSPORT_OPTIONS,
} from '../../utils/profileOptions';
import { formatDateTime, getStudentStatusMeta, yesNo } from '../../utils/status';

const loading = ref(false);
const saving = ref(false);
const profile = ref({});
const checkin = ref({});
const formRef = ref(null);

const form = reactive({
  phone: '',
  email: '',
  nation: '',
  politicalStatus: '',
  nativePlace: '',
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
});

const arrivalPickerOptions = {
  disabledDate(date) {
    const year = new Date().getFullYear();
    const start = new Date(year - 1, 6, 1).getTime();
    const end = new Date(year + 1, 9, 31, 23, 59, 59).getTime();
    return date.getTime() < start || date.getTime() > end;
  },
};

const rules = {
  phone: [{ pattern: PHONE_RULE, message: '请输入 11 位手机号', trigger: 'blur' }],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
  emergencyContactPhone: [{ pattern: PHONE_RULE, message: '请输入 11 位手机号', trigger: 'blur' }],
  currentAddress: [{ max: 255, message: '现住址不能超过 255 个字符', trigger: 'blur' }],
  familyAddress: [{ max: 255, message: '家庭地址不能超过 255 个字符', trigger: 'blur' }],
  healthNote: [{ max: 255, message: '健康说明不能超过 255 个字符', trigger: 'blur' }],
  remark: [{ max: 255, message: '备注不能超过 255 个字符', trigger: 'blur' }],
  arrivalStation: [{ max: 100, message: '到站地点不能超过 100 个字符', trigger: 'blur' }],
  nativePlace: [{ max: 100, message: '籍贯不能超过 100 个字符', trigger: 'blur' }],
  emergencyContactName: [{ max: 50, message: '联系人姓名不能超过 50 个字符', trigger: 'blur' }],
  emergencyContactRelation: [{ max: 50, message: '联系人关系不能超过 50 个字符', trigger: 'blur' }],
};

function fillForm(data) {
  Object.keys(form).forEach((key) => {
    form[key] = data?.[key] ?? (key === 'needPickup' ? 0 : '');
  });
}

function studentStatusText(value) {
  return getStudentStatusMeta(value).text;
}

async function loadData() {
  loading.value = true;
  try {
    const [profileRes, checkinRes] = await Promise.all([getProfile(), getCheckin()]);
    profile.value = profileRes || {};
    checkin.value = checkinRes || {};
    fillForm(profile.value);
  } finally {
    loading.value = false;
  }
}

async function handleSave() {
  await formRef.value?.validate();
  await ElMessageBox.confirm('确认保存个人填报信息？保存后系统会刷新报到状态。', '保存确认', {
    type: 'warning',
    confirmButtonText: '确认保存',
    cancelButtonText: '取消',
  });

  saving.value = true;
  try {
    await updateProfile({ ...form });
    ElMessage.success('个人信息已保存');
    await loadData();
  } finally {
    saving.value = false;
  }
}

onMounted(loadData);
</script>

<template>
  <AppLayout role="STUDENT" role-label="学生端">
    <template #hero>
      <h1 class="section-title">个人信息填报</h1>
      <p class="section-subtitle">基础录取信息只读，补充信息可编辑。提交后会更新信息填报状态。</p>
    </template>

    <section v-loading="loading" class="profile-page">
      <DataSection title="基础信息" subtitle="来自录取新生基础表，不允许学生自行修改">
        <el-descriptions :column="3" border>
          <el-descriptions-item label="录取编号">{{ profile.admissionNo || '--' }}</el-descriptions-item>
          <el-descriptions-item label="学号">{{ profile.studentNo || '--' }}</el-descriptions-item>
          <el-descriptions-item label="姓名">{{ profile.name || '--' }}</el-descriptions-item>
          <el-descriptions-item label="性别">{{ profile.gender || '--' }}</el-descriptions-item>
          <el-descriptions-item label="身份证号">{{ profile.idCard || '--' }}</el-descriptions-item>
          <el-descriptions-item label="出生日期">{{ profile.birthDate || '--' }}</el-descriptions-item>
          <el-descriptions-item label="入学年份">{{ profile.enrollmentYear || '--' }}</el-descriptions-item>
          <el-descriptions-item label="录取类型">{{ profile.admissionType || '--' }}</el-descriptions-item>
          <el-descriptions-item label="学生状态">{{ studentStatusText(profile.studentStatus) }}</el-descriptions-item>
          <el-descriptions-item label="是否接站">{{ yesNo(profile.needPickup) }}</el-descriptions-item>
          <el-descriptions-item label="提交时间">{{ formatDateTime(profile.submitTime) }}</el-descriptions-item>
          <el-descriptions-item label="报到状态">
            <StatusTag :value="checkin.currentStep" category="step" />
          </el-descriptions-item>
        </el-descriptions>
      </DataSection>

      <DataSection title="补充信息" subtitle="联系方式、家庭联系人、到校信息和健康备注">
        <template #actions>
          <el-button type="primary" :loading="saving" @click="handleSave">保存信息</el-button>
        </template>

        <el-form ref="formRef" :model="form" :rules="rules" label-width="120px" class="profile-form">
          <h3>联系方式</h3>
          <div class="form-grid">
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="form.phone" maxlength="11" show-word-limit placeholder="请输入 11 位手机号" />
            </el-form-item>
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="form.email" placeholder="请输入邮箱" />
            </el-form-item>
            <el-form-item label="民族">
              <el-select v-model="form.nation" filterable allow-create default-first-option placeholder="请选择民族">
                <el-option v-for="item in NATION_OPTIONS" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
            <el-form-item label="政治面貌">
              <el-select v-model="form.politicalStatus" placeholder="请选择政治面貌">
                <el-option v-for="item in POLITICAL_STATUS_OPTIONS" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </div>

          <h3>家庭与紧急联系人</h3>
          <div class="form-grid">
            <el-form-item label="籍贯" prop="nativePlace">
              <el-input v-model="form.nativePlace" maxlength="100" show-word-limit placeholder="请输入籍贯" />
            </el-form-item>
            <el-form-item label="现住址" prop="currentAddress">
              <el-input v-model="form.currentAddress" maxlength="255" show-word-limit placeholder="请输入现住址" />
            </el-form-item>
            <el-form-item label="家庭地址" prop="familyAddress">
              <el-input v-model="form.familyAddress" maxlength="255" show-word-limit placeholder="请输入家庭地址" />
            </el-form-item>
            <el-form-item label="紧急联系人" prop="emergencyContactName">
              <el-input v-model="form.emergencyContactName" maxlength="50" show-word-limit placeholder="请输入联系人姓名" />
            </el-form-item>
            <el-form-item label="联系人关系" prop="emergencyContactRelation">
              <el-select v-model="form.emergencyContactRelation" placeholder="请选择联系人关系">
                <el-option v-for="item in CONTACT_RELATION_OPTIONS" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
            <el-form-item label="联系人电话" prop="emergencyContactPhone">
              <el-input v-model="form.emergencyContactPhone" maxlength="11" show-word-limit placeholder="请输入 11 位手机号" />
            </el-form-item>
          </div>

          <h3>到校信息</h3>
          <div class="form-grid">
            <el-form-item label="到校时间">
              <el-date-picker
                v-model="form.arrivalTime"
                type="datetime"
                value-format="YYYY-MM-DDTHH:mm:ss"
                :disabled-date="arrivalPickerOptions.disabledDate"
                placeholder="选择到校时间"
              />
            </el-form-item>
            <el-form-item label="到站地点" prop="arrivalStation">
              <el-input v-model="form.arrivalStation" maxlength="100" show-word-limit placeholder="如南京南站" />
            </el-form-item>
            <el-form-item label="交通方式">
              <el-select v-model="form.transportType" placeholder="请选择交通方式">
                <el-option v-for="item in TRANSPORT_OPTIONS" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
            <el-form-item label="是否接站">
              <el-switch v-model="form.needPickup" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </div>

          <h3>健康与备注</h3>
          <el-form-item label="健康说明" prop="healthNote">
            <el-input v-model="form.healthNote" type="textarea" :rows="3" maxlength="255" show-word-limit placeholder="请输入健康说明" />
          </el-form-item>
          <el-form-item label="备注" prop="remark">
            <el-input v-model="form.remark" type="textarea" :rows="3" maxlength="255" show-word-limit placeholder="请输入备注" />
          </el-form-item>
        </el-form>
      </DataSection>
    </section>
  </AppLayout>
</template>

<style scoped>
.profile-page {
  display: grid;
  gap: 18px;
}

.profile-form h3 {
  margin: 22px 0 16px;
  color: var(--color-text);
  font-size: 18px;
}

.profile-form h3:first-child {
  margin-top: 0;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 4px 20px;
}

@media (max-width: 760px) {
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
