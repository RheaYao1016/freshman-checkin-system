<script setup>
import { computed, ref, watch } from 'vue';

const props = defineProps({
  modelValue: {
    type: [String, Number],
    default: '',
  },
  placeholder: {
    type: String,
    default: '',
  },
  maxlength: {
    type: Number,
    default: undefined,
  },
  showWordLimit: {
    type: Boolean,
    default: false,
  },
  minRows: {
    type: Number,
    default: 3,
  },
  maxRows: {
    type: Number,
    default: 6,
  },
});

const emit = defineEmits(['update:modelValue', 'focus', 'blur']);
const expanded = ref(false);

const value = computed({
  get: () => props.modelValue,
  set: (nextValue) => emit('update:modelValue', nextValue),
});

watch(
  () => props.modelValue,
  (nextValue) => {
    if (String(nextValue || '').includes('\n')) {
      expanded.value = true;
    }
  },
  { immediate: true },
);

function handleFocus(event) {
  expanded.value = true;
  emit('focus', event);
}

function handleBlur(event) {
  expanded.value = false;
  emit('blur', event);
}
</script>

<template>
  <div class="expandable-textarea-input">
    <el-input
      v-if="!expanded"
      v-model="value"
      :maxlength="maxlength"
      :show-word-limit="showWordLimit"
      :placeholder="placeholder || '点击展开输入'"
      @focus="handleFocus"
    />
    <el-input
      v-else
      v-model="value"
      type="textarea"
      :maxlength="maxlength"
      :show-word-limit="showWordLimit"
      :placeholder="placeholder || '请输入内容'"
      :autosize="{ minRows, maxRows }"
      @blur="handleBlur"
    />
  </div>
</template>

<style scoped>
.expandable-textarea-input {
  width: 100%;
}

.expandable-textarea-input :deep(.el-textarea__inner) {
  resize: none;
}
</style>
