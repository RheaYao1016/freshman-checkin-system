<script setup>
import AppHeader from './AppHeader.vue';
import RoleMenu from './RoleMenu.vue';

defineProps({
  role: {
    type: String,
    required: true,
  },
  roleLabel: {
    type: String,
    default: '',
  },
});
</script>

<template>
  <div class="layout">
    <div class="page-shell">
      <AppHeader :role-label="roleLabel" />

      <div class="layout-top">
        <RoleMenu :role="role" mode="horizontal" />
      </div>

      <section class="hero panel-card">
        <div class="hero-copy">
          <slot name="hero" />
        </div>
        <div class="hero-illustration">
          <div class="line-campus" />
          <div class="light-dot dot-a" />
          <div class="light-dot dot-b" />
          <div class="light-dot dot-c" />
        </div>
      </section>

      <div v-if="role === 'ADMIN'" class="admin-grid">
        <aside class="admin-side panel-card">
          <div class="side-title">工作区导航</div>
          <RoleMenu role="ADMIN" mode="vertical" />
          <div class="quick-entry">
            <slot name="sidebar" />
          </div>
        </aside>
        <main class="layout-main">
          <slot />
        </main>
      </div>

      <main v-else class="layout-main">
        <slot />
      </main>
    </div>
  </div>
</template>

<style scoped>
.layout {
  padding: 18px 0 42px;
}

.page-shell {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.layout-top {
  padding: 0 6px;
}

.hero {
  position: relative;
  overflow: hidden;
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  align-items: center;
  gap: 18px;
  min-height: 180px;
  padding: 28px 32px;
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.92), rgba(238, 242, 255, 0.88)),
    linear-gradient(120deg, rgba(99, 102, 241, 0.08), rgba(59, 130, 246, 0.03));
}

.hero::after {
  position: absolute;
  inset: 0;
  background:
    linear-gradient(transparent 92%, rgba(99, 102, 241, 0.06) 92%),
    linear-gradient(90deg, transparent 96%, rgba(99, 102, 241, 0.04) 96%);
  background-size: 100% 26px, 40px 100%;
  opacity: 0.26;
  pointer-events: none;
  content: '';
}

.hero-copy {
  position: relative;
  z-index: 1;
}

.hero-illustration {
  position: relative;
  min-height: 140px;
}

.line-campus {
  position: absolute;
  inset: auto 0 10px;
  height: 100px;
  border: 2px solid rgba(99, 102, 241, 0.14);
  border-bottom-width: 3px;
  border-top-left-radius: 90px;
  border-top-right-radius: 90px;
  clip-path: polygon(0 68%, 16% 68%, 16% 18%, 24% 18%, 24% 68%, 40% 68%, 40% 10%, 50% 10%, 50% 68%, 64% 68%, 64% 24%, 72% 24%, 72% 68%, 100% 68%, 100% 100%, 0 100%);
}

.light-dot {
  position: absolute;
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background: rgba(99, 102, 241, 0.22);
  box-shadow: 0 0 0 10px rgba(99, 102, 241, 0.05);
}

.dot-a {
  top: 18px;
  left: 24px;
}

.dot-b {
  top: 34px;
  right: 72px;
}

.dot-c {
  bottom: 38px;
  right: 26px;
}

.admin-grid {
  display: grid;
  grid-template-columns: 270px minmax(0, 1fr);
  gap: 18px;
}

.admin-side {
  position: sticky;
  top: 18px;
  align-self: start;
  padding: 22px 18px;
}

.side-title {
  margin-bottom: 16px;
  color: var(--color-text);
  font-size: 15px;
  font-weight: 700;
}

.quick-entry {
  margin-top: 20px;
}

.layout-main {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

@media (max-width: 1180px) {
  .hero,
  .admin-grid {
    grid-template-columns: 1fr;
  }

  .admin-side {
    position: static;
  }
}

@media (max-width: 640px) {
  .layout {
    padding-top: 12px;
  }

  .hero {
    padding: 22px 20px;
  }
}
</style>
