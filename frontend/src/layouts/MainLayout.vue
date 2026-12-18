<template>
  <el-container class="layout">
    <el-aside width="240px" class="aside">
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

        <el-menu-item index="/org/mine">
          <el-icon><OfficeBuilding /></el-icon>
          <span>My Organization</span>
        </el-menu-item>

        <el-menu-item index="/categories">
          <el-icon><Collection /></el-icon>
          <span>Categories & Rules</span>
        </el-menu-item>

        <template v-if="isStudent">
          <el-menu-item index="/applications/mine">
            <el-icon><Document /></el-icon>
            <span>My Applications</span>
          </el-menu-item>
          <el-menu-item index="/scores/mine">
            <el-icon><DataLine /></el-icon>
            <span>My Scores</span>
          </el-menu-item>
        </template>

        <el-menu-item v-if="hasRole('CLASS_REPRESENTATIVE')" index="/reviews/first-tier">
          <el-icon><Checked /></el-icon>
          <span>First-tier Review</span>
        </el-menu-item>

        <el-menu-item v-if="hasRole('ADVISOR')" index="/reviews/second-tier">
          <el-icon><Finished /></el-icon>
          <span>Second-tier Review</span>
        </el-menu-item>

        <el-sub-menu v-if="isAdvisorOrAdmin" index="scores">
          <template #title>
            <el-icon><EditPen /></el-icon>
            <span>Scores</span>
          </template>
          <el-menu-item index="/scores">Base Scores</el-menu-item>
          <el-menu-item index="/deductions">Deductions</el-menu-item>
        </el-sub-menu>

        <el-sub-menu v-if="isAdvisorOrAdmin" index="reports">
          <template #title>
            <el-icon><TrendCharts /></el-icon>
            <span>Ranking & Reports</span>
          </template>
          <el-menu-item index="/ranking">Ranking</el-menu-item>
          <el-menu-item index="/statistics">Statistics & Export</el-menu-item>
        </el-sub-menu>

        <el-sub-menu v-if="hasRole('ADMINISTRATOR')" index="admin">
          <template #title>
            <el-icon><Setting /></el-icon>
            <span>Administration</span>
          </template>
          <el-menu-item index="/admin/majors">Majors</el-menu-item>
          <el-menu-item index="/admin/classes">Classes</el-menu-item>
          <el-menu-item index="/admin/students">Students</el-menu-item>
          <el-menu-item index="/admin/representatives">Class Representatives</el-menu-item>
          <el-menu-item index="/admin/advisors">Advisors</el-menu-item>
          <el-menu-item index="/admin/users">User Accounts</el-menu-item>
          <el-menu-item index="/admin/categories">Categories & Rules</el-menu-item>
        </el-sub-menu>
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

const hasRole = (role) => authState.user?.roles?.includes(role) || false
const isStudent = computed(() => hasRole('STUDENT') || hasRole('CLASS_REPRESENTATIVE'))
const isAdvisorOrAdmin = computed(() => hasRole('ADVISOR') || hasRole('ADMINISTRATOR'))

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
  overflow-y: auto;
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
.aside :deep(.el-sub-menu .el-menu-item) {
  background-color: #1a3150;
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
