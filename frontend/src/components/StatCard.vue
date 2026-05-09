/**
 * 统计卡片组件。带渐变背景色的信息卡片，展示标题、数值、副标题。
 * 5种主题色：blue/purple/orange/red/green。
 */
<script setup>
const emit = defineEmits(['click']);

const props = defineProps({
  title: {
    type: String,
    required: true,
  },
  value: {
    type: [String, Number],
    required: true,
  },
  subtitle: {
    type: String,
    default: '',
  },
  accent: {
    type: String,
    default: 'blue',
  },
  icon: {
    type: [String, Object, Function],
    default: null,
  },
  clickable: {
    type: Boolean,
    default: false,
  },
});

const accentMap = {
  blue: 'linear-gradient(135deg, #3b82f6 0%, #2563eb 100%)',
  purple: 'linear-gradient(135deg, #7c3aed 0%, #6366f1 100%)',
  orange: 'linear-gradient(135deg, #fb923c 0%, #f97316 100%)',
  red: 'linear-gradient(135deg, #fb7185 0%, #ef4444 100%)',
  green: 'linear-gradient(135deg, #34d399 0%, #10b981 100%)',
};

function handleClick() {
  if (props.clickable) {
    emit('click');
  }
}
</script>

<template>
  <article
    class="stat-card"
    :class="{ 'is-clickable': props.clickable }"
    :style="{ background: accentMap[props.accent] || accentMap.blue }"
    @click="handleClick"
  >
    <div class="stat-copy">
      <div v-if="$slots.icon || props.icon" class="stat-icon" aria-hidden="true">
        <slot name="icon">
          <component :is="props.icon" v-if="typeof props.icon !== 'string'" />
          <span v-else>{{ props.icon }}</span>
        </slot>
      </div>
      <span>{{ props.title }}</span>
      <strong>{{ props.value }}</strong>
      <small>{{ props.subtitle }}</small>
    </div>
    <div class="stat-glow" />
  </article>
</template>

<style scoped>
.stat-card {
  position: relative;
  overflow: hidden;
  min-height: 152px;
  border-radius: var(--radius-xl);
  padding: 24px;
  color: #fff;
  box-shadow: 0 28px 38px rgba(79, 70, 229, 0.18);
}

.stat-card.is-clickable {
  cursor: pointer;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.stat-card.is-clickable:hover {
  transform: translateY(-2px);
  box-shadow: 0 32px 46px rgba(79, 70, 229, 0.24);
}

.stat-copy {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.stat-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.18);
}

.stat-icon :deep(svg) {
  width: 22px;
  height: 22px;
}

.stat-copy span {
  font-size: 15px;
  font-weight: 600;
  opacity: 0.92;
}

.stat-copy strong {
  font-family: 'Poppins', 'Noto Sans SC', sans-serif;
  overflow-wrap: anywhere;
  font-size: 36px;
  line-height: 1.1;
}

.stat-copy small {
  font-size: 14px;
  opacity: 0.88;
}

.stat-glow {
  position: absolute;
  inset: auto -38px -42px auto;
  width: 140px;
  height: 140px;
  border-radius: 40px;
  background: rgba(255, 255, 255, 0.16);
  transform: rotate(18deg);
}
</style>
