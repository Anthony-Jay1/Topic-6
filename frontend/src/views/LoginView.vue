<template>
  <div class="login-container">
    <el-card class="login-card">
      <div class="login-title">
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

      <div class="demo-hint">
        <p>Demo accounts (created on first boot):</p>
        <p>admin / Admin@123 · advisor / Advisor@123 · rep / Rep@123 · student / Student@123</p>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { login, fetchCsrf } from '../api/auth'
import { authState } from '../stores/auth'

const router = useRouter()
const route = useRoute()
const formRef = ref()
const loading = ref(false)
const error = ref('')

const form = reactive({ username: '', password: '' })

const rules = {
  username: [{ required: true, message: 'Please enter your username', trigger: 'blur' }],
  password: [{ required: true, message: 'Please enter your password', trigger: 'blur' }]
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
.login-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #1f3a5f 0%, #2c5f8a 100%);
}
.login-card {
  width: 400px;
  padding: 16px 8px;
}
.login-title {
  text-align: center;
  margin-bottom: 24px;
}
.login-title h2 {
  margin: 0;
  color: #1f3a5f;
}
.login-title p {
  margin: 6px 0 0;
  color: #909399;
  font-size: 13px;
}
.login-btn {
  width: 100%;
}
.login-error {
  margin-top: 12px;
}
.demo-hint {
  margin-top: 20px;
  font-size: 12px;
  color: #a8abb2;
  text-align: center;
}
.demo-hint p {
  margin: 2px 0;
}
</style>
