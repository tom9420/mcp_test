<script setup lang="ts">
import { useAppStore } from '@/stores/app'

const appStore = useAppStore()
</script>

<template>
  <main class="home-view">
    <van-nav-bar title="H5" />
    <section class="home-view__body">
      <p class="home-view__status">{{ appStore.ready ? '就绪' : '未就绪' }}</p>
    </section>
  </main>
</template>

<style scoped>
.home-view {
  min-height: 100vh;
  background: var(--color-bg-page);
  color: var(--color-text-primary);
}

.home-view__body {
  padding: var(--space-4);
}

.home-view__status {
  margin: 0;
  font-size: var(--font-size-md);
  line-height: 1.5;
}
</style>
