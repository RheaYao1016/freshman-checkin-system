<script setup>
defineProps({
  title: {
    type: String,
    required: true,
  },
  subtitle: {
    type: String,
    default: '',
  },
});
</script>

<template>
  <section class="data-section panel-card">
    <div class="data-section__header">
      <div>
        <h2>{{ title }}</h2>
        <p v-if="subtitle">{{ subtitle }}</p>
      </div>
      <slot name="actions" />
    </div>
    <slot />
  </section>
</template>

<style scoped>
.data-section {
  padding: 22px 24px;
}

.data-section__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}

.data-section__header h2 {
  margin: 0;
  color: var(--color-text);
  font-size: 22px;
}

.data-section__header p {
  margin: 8px 0 0;
  color: var(--color-text-soft);
  font-size: 13px;
}
</style>
