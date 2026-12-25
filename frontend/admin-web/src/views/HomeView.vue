<script setup lang="ts">
import { useAppStore } from '@/stores/app'

const appStore = useAppStore()
</script>

<template>
  <section class="home-view">
    <h1 class="home-view__title">管理台</h1>
    <p class="home-view__status">{{ appStore.ready ? '就绪' : '未就绪' }}</p>
  </section>
</template>

<style scoped>
.home-view {
  padding: var(--space-4);
  color: var(--color-text-primary);
}

.home-view__title {
  margin: 0 0 var(--space-3);
  font-size: var(--font-size-lg);
  font-weight: 600;
}

.home-view__status {
  margin: 0;
  font-size: var(--font-size-md);
}
</style>
