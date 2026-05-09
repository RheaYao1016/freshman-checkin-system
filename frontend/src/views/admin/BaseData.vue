/**
 * 基础数据管理页(管理员端)。
 * 6个Tab分别管理：学院、专业、班级、宿舍、材料类型、发放事项类型的CRUD。
 * 主要接口：各类 get/create/update 接口
 */
<script setup>
import { onMounted, reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import AppLayout from '../../components/AppLayout.vue';
import DataSection from '../../components/DataSection.vue';
import {
  createClass,
  createCollege,
  createDormRoom,
  createIssuedItemType,
  createMajor,
  createMaterialType,
  getBaseOptions,
  getClasses,
  getColleges,
  getDormRooms,
  getIssuedItemTypes,
  getMajors,
  getMaterialTypes,
  updateClass,
  updateCollege,
  updateDormRoom,
  updateIssuedItemType,
  updateMajor,
  updateMaterialType,
} from '../../api/admin';

const activeTab = ref('colleges');
const options = ref({ colleges: [], majors: [], classes: [], dormBuildings: [], dormRooms: [] });
const loading = ref(false);
const records = ref([]);
const total = ref(0);
const dialogVisible = ref(false);
const dialogMode = ref('create');
const currentRow = ref(null);
const majorDegreeOptions = [
  { label: '本科', value: '本科' },
  { label: '硕士', value: '硕士' },
];

const query = reactive({
  keyword: '',
  status: '',
  pageNum: 1,
  pageSize: 10,
});

const form = reactive({});

function resetForm() {
  Object.assign(form, {
    collegeCode: '',
    collegeName: '',
    studentNoPrefix: '',
    description: '',
    status: 1,
    remark: '',
    collegeId: null,
    majorCode: '',
    majorName: '',
    degreeType: '',
    schoolYears: 4,
    classCode: '',
    className: '',
    majorId: null,
    enrollmentYear: new Date().getFullYear(),
    buildingId: null,
    roomNo: '',
    roomType: '',
    capacity: 4,
    genderLimit: 'MIXED',
    materialCode: '',
    materialName: '',
    submitMode: 'BOTH',
    defaultRequired: 1,
    needFile: 0,
    sortOrder: 0,
    itemCode: '',
    itemName: '',
    needIdentifier: 0,
  });
}

async function loadOptions() {
  options.value = await getBaseOptions();
}

async function loadData() {
  loading.value = true;
  try {
    const params = { ...query };
    let data;
    if (activeTab.value === 'colleges') {
      data = await getColleges(params);
    } else if (activeTab.value === 'majors') {
      data = await getMajors(params);
    } else if (activeTab.value === 'classes') {
      data = await getClasses(params);
    } else if (activeTab.value === 'dormRooms') {
      data = await getDormRooms(params);
    } else if (activeTab.value === 'materialTypes') {
      data = await getMaterialTypes(params);
    } else {
      data = await getIssuedItemTypes(params);
    }
    records.value = data?.records || [];
    total.value = Number(data?.total || 0);
  } finally {
    loading.value = false;
  }
}

function handleTabChange() {
  Object.assign(query, { keyword: '', status: '', pageNum: 1, pageSize: 10 });
  loadData();
}

function openCreate() {
  dialogMode.value = 'create';
  currentRow.value = null;
  resetForm();
  dialogVisible.value = true;
}

function openEdit(row) {
  dialogMode.value = 'edit';
  currentRow.value = row;
  resetForm();
  Object.assign(form, row);
  dialogVisible.value = true;
}

async function submitForm() {
  if (activeTab.value === 'colleges') {
    await saveRecord(createCollege, updateCollege);
  } else if (activeTab.value === 'majors') {
    await saveRecord(createMajor, updateMajor);
  } else if (activeTab.value === 'classes') {
    await saveRecord(createClass, updateClass);
  } else if (activeTab.value === 'dormRooms') {
    await saveRecord(createDormRoom, updateDormRoom);
  } else if (activeTab.value === 'materialTypes') {
    await saveRecord(createMaterialType, updateMaterialType);
  } else {
    await saveRecord(createIssuedItemType, updateIssuedItemType);
  }
  ElMessage.success(dialogMode.value === 'create' ? '新增成功' : '更新成功');
  dialogVisible.value = false;
  await Promise.all([loadOptions(), loadData()]);
}

async function saveRecord(createFn, updateFn) {
  if (dialogMode.value === 'create') {
    await createFn(form);
  } else {
    await updateFn(currentRow.value.id, form);
  }
}

onMounted(async () => {
  resetForm();
  await loadOptions();
  await loadData();
});
</script>

<template>
  <AppLayout role="ADMIN" role-label="管理员端">
    <template #hero>
      <h1 class="section-title">基础数据</h1>
      <p class="section-subtitle">维护学院、专业、班级、宿舍房间、材料类型和发放事项类型，供学生管理与报到流程复用。</p>
    </template>

    <DataSection title="数据维护" subtitle="使用页签切换不同主数据">
      <template #actions>
        <el-button type="primary" @click="openCreate">新增当前类型</el-button>
      </template>

      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <el-tab-pane label="学院" name="colleges" />
        <el-tab-pane label="专业" name="majors" />
        <el-tab-pane label="班级" name="classes" />
        <el-tab-pane label="宿舍房间" name="dormRooms" />
        <el-tab-pane label="材料类型" name="materialTypes" />
        <el-tab-pane label="发放事项类型" name="issuedItemTypes" />
      </el-tabs>

      <el-form :model="query" inline class="inline-form">
        <el-form-item label="关键字"><el-input v-model="query.keyword" clearable /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable>
            <el-option label="启用" value="1" />
            <el-option label="禁用" value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">查询</el-button>
        </el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="records" stripe empty-text="暂无数据">
        <el-table-column v-if="activeTab === 'colleges'" prop="collegeCode" label="编码" min-width="140" />
        <el-table-column v-if="activeTab === 'colleges'" prop="collegeName" label="名称" min-width="180" />
        <el-table-column v-if="activeTab === 'colleges'" prop="studentNoPrefix" label="学号段" width="120" />

        <el-table-column v-if="activeTab === 'majors'" prop="majorCode" label="编码" min-width="140" />
        <el-table-column v-if="activeTab === 'majors'" prop="majorName" label="名称" min-width="180" />
        <el-table-column v-if="activeTab === 'majors'" prop="degreeType" label="层次" min-width="140">
          <template #default="{ row }">
            {{ row.degreeType || '--' }}
          </template>
        </el-table-column>
        <el-table-column v-if="activeTab === 'majors'" prop="collegeName" label="学院" min-width="160" />

        <el-table-column v-if="activeTab === 'classes'" prop="classCode" label="编码" min-width="140" />
        <el-table-column v-if="activeTab === 'classes'" prop="className" label="名称" min-width="180" />
        <el-table-column v-if="activeTab === 'classes'" prop="majorName" label="专业" min-width="160" />
        <el-table-column v-if="activeTab === 'classes'" prop="enrollmentYear" label="年级" width="100" />

        <el-table-column v-if="activeTab === 'dormRooms'" prop="buildingName" label="宿舍楼" min-width="160" />
        <el-table-column v-if="activeTab === 'dormRooms'" prop="roomNo" label="房间号" min-width="120" />
        <el-table-column v-if="activeTab === 'dormRooms'" prop="capacity" label="容量" width="100" />
        <el-table-column v-if="activeTab === 'dormRooms'" prop="genderLimit" label="性别限制" min-width="110" />

        <el-table-column v-if="activeTab === 'materialTypes'" prop="materialCode" label="编码" min-width="150" />
        <el-table-column v-if="activeTab === 'materialTypes'" prop="materialName" label="名称" min-width="180" />
        <el-table-column v-if="activeTab === 'materialTypes'" prop="submitMode" label="提交方式" min-width="120" />

        <el-table-column v-if="activeTab === 'issuedItemTypes'" prop="itemCode" label="编码" min-width="150" />
        <el-table-column v-if="activeTab === 'issuedItemTypes'" prop="itemName" label="名称" min-width="180" />
        <el-table-column v-if="activeTab === 'issuedItemTypes'" prop="needIdentifier" label="需编号" width="100" />

        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag round effect="light" :type="Number(row.status) === 1 ? 'success' : 'info'">
              {{ Number(row.status) === 1 ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" @click="openEdit(row)">编辑</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          @change="loadData"
        />
      </div>
    </DataSection>

    <el-dialog v-model="dialogVisible" :title="dialogMode === 'create' ? '新增记录' : '编辑记录'" width="760px">
      <el-form :model="form" label-width="98px" class="dialog-form">
        <template v-if="activeTab === 'colleges'">
          <el-form-item label="学院编码"><el-input v-model="form.collegeCode" /></el-form-item>
          <el-form-item label="学院名称"><el-input v-model="form.collegeName" /></el-form-item>
          <el-form-item label="学号段"><el-input v-model="form.studentNoPrefix" maxlength="4" placeholder="例如 1104" /></el-form-item>
          <el-form-item label="描述"><el-input v-model="form.description" /></el-form-item>
        </template>

        <template v-else-if="activeTab === 'majors'">
          <div class="major-form-tip">
            同名专业允许并存，但必须填写层次用于区分，仅支持“本科”或“硕士”。
          </div>
          <el-form-item label="所属学院">
            <el-select v-model="form.collegeId" filterable>
              <el-option v-for="item in options.colleges" :key="item.id" :label="item.collegeName" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="专业编码"><el-input v-model="form.majorCode" /></el-form-item>
          <el-form-item label="专业名称"><el-input v-model="form.majorName" /></el-form-item>
          <el-form-item label="层次（本科/硕士）">
            <el-select v-model="form.degreeType" clearable placeholder="同名专业时必填">
              <el-option
                v-for="item in majorDegreeOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="学制"><el-input-number v-model="form.schoolYears" :min="2" :max="8" /></el-form-item>
        </template>

        <template v-else-if="activeTab === 'classes'">
          <el-form-item label="所属学院">
            <el-select v-model="form.collegeId" filterable>
              <el-option v-for="item in options.colleges" :key="item.id" :label="item.collegeName" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="所属专业">
            <el-select v-model="form.majorId" filterable>
              <el-option
                v-for="item in options.majors"
                :key="item.id"
                :label="item.degreeType ? `${item.majorName}（${item.degreeType}）` : item.majorName"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="班级编码"><el-input v-model="form.classCode" /></el-form-item>
          <el-form-item label="班级名称"><el-input v-model="form.className" /></el-form-item>
          <el-form-item label="入学年份"><el-input-number v-model="form.enrollmentYear" :min="2020" :max="2035" /></el-form-item>
        </template>

        <template v-else-if="activeTab === 'dormRooms'">
          <el-form-item label="宿舍楼">
            <el-select v-model="form.buildingId" filterable>
              <el-option v-for="item in options.dormBuildings" :key="item.id" :label="item.buildingName" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="房间号"><el-input v-model="form.roomNo" /></el-form-item>
          <el-form-item label="房型"><el-input v-model="form.roomType" /></el-form-item>
          <el-form-item label="容量"><el-input-number v-model="form.capacity" :min="1" :max="12" /></el-form-item>
          <el-form-item label="性别限制"><el-input v-model="form.genderLimit" /></el-form-item>
        </template>

        <template v-else-if="activeTab === 'materialTypes'">
          <el-form-item label="材料编码"><el-input v-model="form.materialCode" /></el-form-item>
          <el-form-item label="材料名称"><el-input v-model="form.materialName" /></el-form-item>
          <el-form-item label="提交方式"><el-input v-model="form.submitMode" /></el-form-item>
          <el-form-item label="默认必需"><el-switch v-model="form.defaultRequired" :active-value="1" :inactive-value="0" /></el-form-item>
          <el-form-item label="需要文件"><el-switch v-model="form.needFile" :active-value="1" :inactive-value="0" /></el-form-item>
          <el-form-item label="排序"><el-input-number v-model="form.sortOrder" :min="0" :max="99" /></el-form-item>
        </template>

        <template v-else>
          <el-form-item label="事项编码"><el-input v-model="form.itemCode" /></el-form-item>
          <el-form-item label="事项名称"><el-input v-model="form.itemName" /></el-form-item>
          <el-form-item label="默认必需"><el-switch v-model="form.defaultRequired" :active-value="1" :inactive-value="0" /></el-form-item>
          <el-form-item label="需要编号"><el-switch v-model="form.needIdentifier" :active-value="1" :inactive-value="0" /></el-form-item>
          <el-form-item label="排序"><el-input-number v-model="form.sortOrder" :min="0" :max="99" /></el-form-item>
        </template>

        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio-button :label="1">启用</el-radio-button>
            <el-radio-button :label="0">禁用</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="描述 / 备注">
          <el-input v-model="form.description" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </AppLayout>
</template>

<style scoped>
.inline-form {
  margin-bottom: 18px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
}

.dialog-form {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 4px 14px;
}

.major-form-tip {
  grid-column: 1 / -1;
  padding: 10px 12px;
  border-radius: 10px;
  background: #f5f7fa;
  color: #606266;
  line-height: 1.5;
  margin-bottom: 4px;
}

@media (max-width: 760px) {
  .dialog-form {
    grid-template-columns: 1fr;
  }
}
</style>
