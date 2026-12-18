<template>
  <el-container class="layout">
    <el-aside width="220px" class="aside">
      <div class="brand">Student Evaluation</div>
      <el-menu
        :default-active="activeMenu"
        router
        background-color="#1f3a5f"
        text-color="#cfd8e3"
        active-text-color="#ffffff"
      >
        <el-menu-item index="/dashboard">
          <el-icon><Odometer /></el-icon>
          <span>Dashboard</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <span class="page-title">{{ pageTitle }}</span>
        <el-dropdown @command="onCommand">
          <span class="user-chip">
            <el-avatar :size="28" class="avatar">{{ initials }}</el-avatar>
            <span class="user-name">{{ authState.user?.fullName }}</span>
            <el-icon><ArrowDown /></el-icon>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="logout">Sign out</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>

      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { logout } from '../api/auth'
import { authState } from '../stores/auth'

const router = useRouter()
const route = useRoute()

const activeMenu = computed(() => route.path)
const pageTitle = computed(() => route.meta.title || 'Dashboard')
const initials = computed(() => {
  const name = authState.user?.fullName || '?'
  return name
    .split(' ')
    .map((w) => w[0])
    .slice(0, 2)
    .join('')
    .toUpperCase()
})

async function onCommand(command) {
  if (command === 'logout') {
    try {
      await logout()
    } finally {
      authState.user = null
      authState.initialized = true
      router.push({ name: 'login' })
    }
  }
}
</script>

<style scoped>
.layout {
  height: 100vh;
}
.aside {
  background-color: #1f3a5f;
  display: flex;
  flex-direction: column;
}
.brand {
  color: #fff;
  font-weight: 700;
  font-size: 16px;
  padding: 20px 16px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}
.aside :deep(.el-menu) {
  border-right: none;
}
.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid #e4e7ed;
  background: #fff;
}
.page-title {
  font-size: 16px;
  font-weight: 600;
}
.user-chip {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: #333;
}
.avatar {
  background-color: #2c5f8a;
  color: #fff;
}
.main {
  background: #f5f7fa;
}
</style>
