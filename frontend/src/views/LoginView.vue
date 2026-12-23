<template>
  <div class="login-page">
    <!-- Decorative cosmic background (kept behind the card, never intercepts the form). -->
    <div class="cosmos" aria-hidden="true">
      <div class="nebula nebula-a"></div>
      <div class="nebula nebula-b"></div>
      <span v-for="s in stars" :key="s.id" class="star" :style="starStyle(s)"></span>
      <div class="planet planet-main"></div>
      <div class="planet planet-moon"></div>
    </div>

    <div class="login-card">
      <div class="login-head">
        <div class="badge-mark">
          <el-icon><Star /></el-icon>
        </div>
        <h2>Student Evaluation System</h2>
        <p>Comprehensive Evaluation &amp; Conduct Credit Management</p>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" @submit.prevent="onSubmit">
        <el-form-item prop="username">
          <el-input
            v-model="form.username"
            placeholder="Username"
            size="large"
            :prefix-icon="User"
            @input="selectedAccount = null"
          />
        </el-form-item>

        <el-form-item prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="Password"
            size="large"
            show-password
            :prefix-icon="Lock"
            @input="selectedAccount = null"
          />
        </el-form-item>

        <el-button
          type="primary"
          size="large"
          class="login-btn"
          native-type="submit"
          :loading="loading"
        >
          Sign in
        </el-button>

        <el-alert
          v-if="error"
          :title="error"
          type="error"
          show-icon
          :closable="false"
          class="login-error"
        />
      </el-form>

      <div class="demo-section">
        <div class="demo-title">Demo accounts</div>
        <div class="demo-grid">
          <button
            v-for="acc in demoAccounts"
            :key="acc.username"
            type="button"
            class="demo-card"
            :class="{ active: selectedAccount === acc.username }"
            @click="fillDemo(acc)"
          >
            <span class="demo-icon" :style="{ background: acc.color }">
              <el-icon><component :is="acc.icon" /></el-icon>
            </span>
            <span class="demo-meta">
              <span class="demo-label">{{ acc.label }}</span>
              <span class="demo-user">{{ acc.username }}</span>
            </span>
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock, Key, OfficeBuilding, Star, UserFilled } from '@element-plus/icons-vue'
import { login, fetchCsrf } from '../api/auth'
import { authState } from '../stores/auth'

const router = useRouter()
const route = useRoute()
const formRef = ref()
const loading = ref(false)
const error = ref('')
const selectedAccount = ref(null)

const form = reactive({ username: '', password: '' })

const rules = {
  username: [{ required: true, message: 'Please enter your username', trigger: 'blur' }],
  password: [{ required: true, message: 'Please enter your password', trigger: 'blur' }]
}

// The existing demo accounts seeded on first boot. Clicking a card only fills
// the fields; the user still has to press "Sign in" to actually authenticate.
const demoAccounts = [
  { label: 'Admin', username: 'admin', password: 'Admin@123', icon: Key, color: '#7c5cff' },
  { label: 'Advisor', username: 'advisor', password: 'Advisor@123', icon: OfficeBuilding, color: '#2f9e8f' },
  { label: 'Class Rep', username: 'rep', password: 'Rep@123', icon: Star, color: '#e0a11a' },
  { label: 'Student', username: 'student', password: 'Student@123', icon: UserFilled, color: '#3f8cff' }
]

// Generate the starfield once at setup time.
const stars = Array.from({ length: 110 }, (_, i) => ({
  id: i,
  left: +(Math.random() * 100).toFixed(2),
  top: +(Math.random() * 100).toFixed(2),
  size: +(Math.random() * 2 + 1).toFixed(2),
  delay: +(Math.random() * 4).toFixed(2),
  duration: +(Math.random() * 3 + 2.5).toFixed(2)
}))

function starStyle(s) {
  return {
    left: s.left + '%',
    top: s.top + '%',
    width: s.size + 'px',
    height: s.size + 'px',
    animationDelay: s.delay + 's',
    animationDuration: s.duration + 's'
  }
}

function fillDemo(acc) {
  form.username = acc.username
  form.password = acc.password
  selectedAccount.value = acc.username
  error.value = ''
}

// Obtain the CSRF cookie before the first login attempt, so the login POST can
// send the matching X-XSRF-TOKEN header (Axios does this automatically).
onMounted(async () => {
  try {
    await fetchCsrf()
  } catch {
    /* the login request will still surface any real error */
  }
})

async function onSubmit() {
  error.value = ''
  if (!formRef.value) return

  formRef.value.validate(async (valid) => {
    if (!valid) return

    loading.value = true
    try {
      authState.user = await login(form.username, form.password)
      authState.initialized = true
      ElMessage.success('Welcome, ' + authState.user.fullName)
      router.push(route.query.redirect || '/dashboard')
    } catch (e) {
      error.value = e.response?.data?.message || 'Login failed'
    } finally {
      loading.value = false
    }
  })
}
</script>

<style scoped>
.login-page {
  position: relative;
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px 16px;
  overflow: hidden;
  background:
    radial-gradient(1200px 800px at 70% -10%, #2a1a4a 0%, transparent 55%),
    radial-gradient(1000px 700px at 10% 110%, #12263f 0%, transparent 55%),
    linear-gradient(160deg, #05070f 0%, #0b1224 45%, #140f2b 100%);
  color: #e8ecf4;
}

.cosmos {
  position: absolute;
  inset: 0;
  pointer-events: none;
  overflow: hidden;
  z-index: 0;
}

.star {
  position: absolute;
  border-radius: 50%;
  background: #fff;
  opacity: 0.5;
  animation-name: twinkle;
  animation-timing-function: ease-in-out;
  animation-iteration-count: infinite;
}

@keyframes twinkle {
  0%, 100% { opacity: 0.15; transform: scale(0.8); }
  50% { opacity: 0.9; transform: scale(1.15); }
}

.nebula {
  position: absolute;
  border-radius: 50%;
  filter: blur(80px);
  opacity: 0.5;
}
.nebula-a {
  width: 420px;
  height: 420px;
  left: -120px;
  top: -80px;
  background: radial-gradient(circle, rgba(124, 92, 255, 0.55), transparent 70%);
}
.nebula-b {
  width: 520px;
  height: 520px;
  right: -160px;
  bottom: -140px;
  background: radial-gradient(circle, rgba(63, 140, 255, 0.45), transparent 70%);
}

.planet {
  position: absolute;
  border-radius: 50%;
}
.planet-main {
  width: 220px;
  height: 220px;
  right: 8%;
  top: 12%;
  background: radial-gradient(circle at 32% 30%, #9fd4ff 0%, #4a7dff 28%, #2b3f9e 62%, #171a4a 100%);
  box-shadow: 0 0 60px rgba(90, 140, 255, 0.55), inset -30px -30px 60px rgba(0, 0, 0, 0.5);
  animation: float 12s ease-in-out infinite;
}
.planet-main::after {
  content: '';
  position: absolute;
  left: 50%;
  top: 50%;
  width: 300px;
  height: 90px;
  transform: translate(-50%, -50%) rotate(-24deg);
  border: 2px solid rgba(160, 190, 255, 0.5);
  border-radius: 50%;
}
.planet-moon {
  width: 40px;
  height: 40px;
  left: 12%;
  bottom: 16%;
  background: radial-gradient(circle at 35% 30%, #ffd9a8 0%, #c98a4b 55%, #7a4a2a 100%);
  box-shadow: 0 0 30px rgba(255, 190, 120, 0.5);
  animation: float 9s ease-in-out infinite reverse;
}

@keyframes float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-22px); }
}

.login-card {
  position: relative;
  z-index: 1;
  width: 100%;
  max-width: 420px;
  padding: 32px 28px 24px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.07);
  backdrop-filter: blur(18px);
  -webkit-backdrop-filter: blur(18px);
  border: 1px solid rgba(255, 255, 255, 0.14);
  box-shadow: 0 24px 60px rgba(0, 0, 0, 0.45);
}

.login-head {
  text-align: center;
  margin-bottom: 22px;
}
.badge-mark {
  width: 52px;
  height: 52px;
  margin: 0 auto 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 16px;
  background: linear-gradient(135deg, #7c5cff, #3f8cff);
  box-shadow: 0 8px 24px rgba(124, 92, 255, 0.45);
  font-size: 24px;
  color: #fff;
}
.login-head h2 {
  margin: 0;
  font-size: 22px;
  color: #fff;
  letter-spacing: 0.3px;
}
.login-head p {
  margin: 6px 0 0;
  color: #aab4cc;
  font-size: 13px;
}

.login-card :deep(.el-form-item) {
  margin-bottom: 18px;
}
.login-card :deep(.el-input__wrapper) {
  background: rgba(255, 255, 255, 0.06);
  box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.14) inset;
  border-radius: 10px;
}
.login-card :deep(.el-input__wrapper:hover),
.login-card :deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 1px rgba(124, 148, 255, 0.7) inset;
}
.login-card :deep(.el-input__inner) {
  color: #fff;
}
.login-card :deep(.el-input__inner::placeholder) {
  color: #8b96ad;
}
.login-card :deep(.el-input__prefix) {
  color: #aab4cc;
}

.login-btn {
  width: 100%;
  margin-top: 2px;
  border: none;
  border-radius: 10px;
  height: 44px;
  font-weight: 600;
  background: linear-gradient(135deg, #7c5cff 0%, #3f8cff 100%);
  box-shadow: 0 8px 22px rgba(80, 110, 255, 0.4);
  transition: transform 0.2s ease, box-shadow 0.2s ease, filter 0.2s ease;
}
.login-btn:hover {
  transform: translateY(-1px);
  filter: brightness(1.06);
  box-shadow: 0 12px 26px rgba(80, 110, 255, 0.55);
}
.login-btn:active {
  transform: translateY(0);
}

.login-error {
  margin-top: 14px;
}

.demo-section {
  margin-top: 24px;
}
.demo-title {
  color: #8b96ad;
  font-size: 12px;
  text-transform: uppercase;
  letter-spacing: 1px;
  margin-bottom: 10px;
}
.demo-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}
.demo-card {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.12);
  background: rgba(255, 255, 255, 0.04);
  color: #e8ecf4;
  cursor: pointer;
  text-align: left;
  font: inherit;
  transition: border-color 0.2s ease, background 0.2s ease, transform 0.15s ease;
}
.demo-card:hover {
  border-color: rgba(255, 255, 255, 0.28);
  background: rgba(255, 255, 255, 0.08);
  transform: translateY(-1px);
}
.demo-card.active {
  border-color: rgba(124, 148, 255, 0.9);
  background: rgba(124, 92, 255, 0.16);
  box-shadow: 0 0 0 1px rgba(124, 148, 255, 0.4);
}
.demo-icon {
  width: 34px;
  height: 34px;
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 10px;
  color: #fff;
  font-size: 16px;
}
.demo-meta {
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.demo-label {
  font-size: 13px;
  font-weight: 600;
  color: #eef1f8;
}
.demo-user {
  font-size: 11px;
  color: #9aa5bd;
}

@media (max-width: 480px) {
  .login-card {
    padding: 24px 18px;
  }
  .demo-grid {
    grid-template-columns: 1fr;
  }
}

@media (prefers-reduced-motion: reduce) {
  .star,
  .planet-main,
  .planet-moon {
    animation: none !important;
  }
  .login-btn,
  .demo-card {
    transition: none;
  }
}
</style>
