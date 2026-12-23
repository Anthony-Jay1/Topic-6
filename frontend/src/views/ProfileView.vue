<template>
  <div class="profile-page" v-loading="loading">
    <el-card class="profile-card" shadow="never">
      <div class="profile-hero">
        <el-avatar :size="72" class="hero-avatar">{{ initials }}</el-avatar>
        <div class="hero-text">
          <h2>{{ user?.fullName || '—' }}</h2>
          <div class="hero-sub">
            <el-tag
              v-for="role in roleBadges"
              :key="role.code"
              :type="role.type"
              effect="light"
              round
            >
              {{ role.label }}
            </el-tag>
          </div>
        </div>
      </div>

      <el-divider />

      <div class="info-grid">
        <div class="info-block">
          <h3 class="block-title">Account</h3>
          <dl class="kv">
            <div class="kv-row"><dt>Username</dt><dd>{{ user?.username }}</dd></div>
            <div class="kv-row"><dt>Full name</dt><dd>{{ user?.fullName }}</dd></div>
            <div class="kv-row"><dt>User ID</dt><dd>#{{ user?.id }}</dd></div>
          </dl>
        </div>

        <div class="info-block" v-if="hasStudentData">
          <h3 class="block-title">Academic</h3>
          <dl class="kv">
            <div class="kv-row" v-if="profile"><dt>Student ID</dt><dd>{{ profile.studentNumber }}</dd></div>
            <div class="kv-row" v-if="profile"><dt>Class</dt><dd>{{ profile.classCode }} · {{ profile.className }}</dd></div>
            <div class="kv-row" v-if="ownClass"><dt>Major</dt><dd>{{ ownClass.majorCode }} · {{ ownClass.majorName }}</dd></div>
            <div class="kv-row" v-if="isRep"><dt>Role</dt><dd>Class Representative{{ profile ? ' for ' + profile.className : '' }}</dd></div>
          </dl>
        </div>

        <div class="info-block" v-if="isAdvisor">
          <h3 class="block-title">Advising</h3>
          <p class="muted" v-if="classes.length === 0">No classes assigned.</p>
          <el-tag v-for="c in classes" :key="c.id" class="class-tag" effect="plain">
            {{ c.code }} · {{ c.name }}
          </el-tag>
        </div>

        <div class="info-block" v-if="isAdmin">
          <h3 class="block-title">Access</h3>
          <p class="muted">
            System administrator with full access to organisation, scoring and account management.
          </p>
        </div>
      </div>
    </el-card>

    <div class="profile-actions">
      <el-button size="large" @click="backToDashboard">
        <el-icon><Back /></el-icon>
        <span>Back to Dashboard</span>
      </el-button>
      <el-button
        size="large"
        type="danger"
        plain
        class="logout-btn"
        :loading="loggingOut"
        @click="onLogout"
      >
        <el-icon><SwitchButton /></el-icon>
        <span>Log Out</span>
      </el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authState } from '../stores/auth'
import { logout } from '../api/auth'
import { myProfile, myClasses } from '../api/org'

const router = useRouter()
const loading = ref(false)
const loggingOut = ref(false)
const profile = ref(null)
const classes = ref([])

const user = computed(() => authState.user)
const roles = computed(() => user.value?.roles || [])

const isStudent = computed(() => roles.value.includes('STUDENT'))
const isRep = computed(() => roles.value.includes('CLASS_REPRESENTATIVE'))
const isAdvisor = computed(() => roles.value.includes('ADVISOR'))
const isAdmin = computed(() => roles.value.includes('ADMINISTRATOR'))
const hasStudentData = computed(() => isStudent.value || isRep.value)

const ROLE_META = {
  ADMINISTRATOR: { label: 'Administrator', type: 'danger' },
  ADVISOR: { label: 'Advisor', type: 'warning' },
  CLASS_REPRESENTATIVE: { label: 'Class Representative', type: 'primary' },
  STUDENT: { label: 'Student', type: 'success' }
}

const roleBadges = computed(() =>
  roles.value.map((code) => ROLE_META[code] || { label: code, type: 'info' })
)

const initials = computed(() => {
  const name = user.value?.fullName || '?'
  return name
    .split(' ')
    .map((w) => w[0])
    .slice(0, 2)
    .join('')
    .toUpperCase()
})

// A student / class representative sees exactly one class: their own.
const ownClass = computed(() => classes.value?.[0] || null)

onMounted(async () => {
  loading.value = true
  try {
    if (hasStudentData.value) {
      profile.value = await myProfile()
    }
    if (isAdvisor.value || hasStudentData.value) {
      classes.value = await myClasses()
    }
  } catch {
    // Non-fatal: the account card still renders from the session data.
    ElMessage.warning('Some profile details could not be loaded')
  } finally {
    loading.value = false
  }
})

function backToDashboard() {
  router.push('/dashboard')
}

async function onLogout() {
  loggingOut.value = true
  try {
    await logout()
  } catch {
    // Clear the session locally regardless of the server response.
  } finally {
    authState.user = null
    authState.initialized = true
    router.push({ name: 'login' })
  }
}
</script>

<style scoped>
.profile-page {
  max-width: 720px;
  margin: 0 auto;
  padding: 8px 0 40px;
}
.profile-card {
  border-radius: 14px;
}
.profile-hero {
  display: flex;
  align-items: center;
  gap: 18px;
}
.hero-avatar {
  flex: none;
  background: linear-gradient(135deg, #2c5f8a, #4a7dff);
  color: #fff;
  font-size: 26px;
  font-weight: 600;
}
.hero-text h2 {
  margin: 0 0 8px;
  font-size: 22px;
  color: #1f3a5f;
}
.hero-sub {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}
.info-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
}
.block-title {
  margin: 0 0 12px;
  font-size: 13px;
  color: #909399;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}
.kv {
  margin: 0;
}
.kv-row {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 8px 0;
  border-bottom: 1px dashed #ebeef5;
}
.kv-row:last-child {
  border-bottom: none;
}
.kv-row dt {
  color: #909399;
  flex: none;
}
.kv-row dd {
  margin: 0;
  font-weight: 600;
  color: #303133;
  text-align: right;
}
.muted {
  color: #909399;
  margin: 0;
}
.class-tag {
  margin: 0 6px 6px 0;
}
.profile-actions {
  margin-top: 20px;
  display: flex;
  justify-content: space-between;
  gap: 12px;
}
.logout-btn {
  color: #f56c6c;
}

@media (max-width: 640px) {
  .info-grid {
    grid-template-columns: 1fr;
  }
  .profile-hero {
    flex-direction: column;
    text-align: center;
  }
  .hero-sub {
    justify-content: center;
  }
}
</style>
