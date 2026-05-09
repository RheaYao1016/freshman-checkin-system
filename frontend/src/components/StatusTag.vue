/**
 * 状态标签组件。根据 value 和 category 自动显示对应颜色和文字的 el-tag。
 * category 支持：boolean、material、issue、step、student。
 */
<script setup>
import { computed } from 'vue';
import { getStatusMeta } from '../utils/status';

const props = defineProps({
  value: {
    type: [String, Number, Boolean],
    default: '',
  },
  category: {
    type: String,
    default: 'boolean',
  },
});

const meta = computed(() => getStatusMeta(props.value, props.category));
</script>

<template>
  <el-tag round effect="light" :type="meta.type">
    {{ meta.text }}
  </el-tag>
</template>
