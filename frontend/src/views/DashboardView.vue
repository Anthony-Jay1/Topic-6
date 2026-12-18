<template>
  <div>
    <el-card class="welcome">
      <h2>Welcome, {{ authState.user?.fullName }}</h2>
      <p>
        You are signed in as
        <el-tag v-for="role in authState.user?.roles" :key="role" class="role-tag">
          {{ role }}
        </el-tag>
      </p>
      <p class="muted">
        Role-specific dashboards, statistics and workflows will appear here as the
        system is built out.
      </p>
    </el-card>
  </div>
</template>

<script setup>
import { authState } from '../stores/auth'
</script>

<style scoped>
.welcome h2 {
  margin: 0 0 12px;
}
.role-tag {
  margin-right: 8px;
}
.muted {
  color: #909399;
  margin-top: 16px;
}
</style>
