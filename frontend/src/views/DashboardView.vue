<template>
  <div>
    <el-card class="welcome">
      <h2>Welcome, {{ authState.user?.fullName }}</h2>
      <p>
        You are signed in as
        <el-tag v-for="role in authState.user?.roles" :key="role" class="role-tag">{{ role }}</el-tag>
      </p>
    </el-card>

    <el-card class="quick">
      <h3>Quick Actions</h3>
      <div class="links">
        <el-button v-for="link in quickLinks" :key="link.path" @click="go(link.path)" class="link-card">
          <el-icon><component :is="link.icon" /></el-icon>
          <span>{{ link.label }}</span>
        </el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { authState } from '../stores/auth'

const router = useRouter()
const hasRole = (role) => authState.user?.roles?.includes(role) || false

const quickLinks = computed(() => {
  const links = []
  if (hasRole('STUDENT') || hasRole('CLASS_REPRESENTATIVE')) {
    links.push({ path: '/applications/mine', label: 'My Applications', icon: 'Document' })
    links.push({ path: '/scores/mine', label: 'My Scores', icon: 'DataLine' })
  }
  if (hasRole('CLASS_REPRESENTATIVE')) {
    links.push({ path: '/reviews/first-tier', label: 'First-tier Review', icon: 'Checked' })
  }
  if (hasRole('ADVISOR')) {
    links.push({ path: '/reviews/second-tier', label: 'Second-tier Review', icon: 'Finished' })
    links.push({ path: '/scores', label: 'Base Scores', icon: 'EditPen' })
    links.push({ path: '/deductions', label: 'Deductions', icon: 'Warning' })
    links.push({ path: '/ranking', label: 'Ranking', icon: 'TrendCharts' })
    links.push({ path: '/statistics', label: 'Statistics', icon: 'PieChart' })
  }
  if (hasRole('ADMINISTRATOR')) {
    links.push({ path: '/admin/users', label: 'User Accounts', icon: 'User' })
    links.push({ path: '/admin/students', label: 'Students', icon: 'UserFilled' })
    links.push({ path: '/admin/classes', label: 'Classes', icon: 'OfficeBuilding' })
    links.push({ path: '/admin/categories', label: 'Categories & Rules', icon: 'Collection' })
    links.push({ path: '/ranking', label: 'Ranking', icon: 'TrendCharts' })
    links.push({ path: '/statistics', label: 'Statistics', icon: 'PieChart' })
  }
  return links
})

function go(path) {
  router.push(path)
}
</script>

<style scoped>
.welcome h2 {
  margin: 0 0 12px;
}
.role-tag {
  margin-right: 8px;
}
.quick {
  margin-top: 16px;
}
.quick h3 {
  margin-top: 0;
}
.links {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}
.link-card {
  height: auto;
  padding: 18px 22px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  font-size: 14px;
}
</style>
