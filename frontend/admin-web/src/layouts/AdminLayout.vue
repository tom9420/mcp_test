<script setup lang="ts">
import { RouterView } from 'vue-router'
</script>

<template>
  <el-container class="admin-layout">
    <el-aside class="admin-layout__aside" width="200px">
      <div class="admin-layout__brand">管理台</div>
    </el-aside>
    <el-container>
      <el-header class="admin-layout__header">工作台</el-header>
      <el-main class="admin-layout__main">
        <RouterView />
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.admin-layout {
  min-height: 100vh;
  background: var(--color-bg-page);
}

.admin-layout__aside {
  background: var(--color-bg-surface);
  border-right: 1px solid var(--color-border-subtle);
}

.admin-layout__brand {
  padding: var(--space-4);
  font-size: var(--font-size-md);
  font-weight: 600;
  color: var(--color-text-primary);
}

.admin-layout__header {
  display: flex;
  align-items: center;
  background: var(--color-bg-surface);
  border-bottom: 1px solid var(--color-border-subtle);
  color: var(--color-text-primary);
  font-size: var(--font-size-md);
}

.admin-layout__main {
  background: var(--color-bg-page);
}
</style>
