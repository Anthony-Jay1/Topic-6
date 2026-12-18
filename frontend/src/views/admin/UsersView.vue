<template>
  <el-card>
    <div class="toolbar">
      <h3>User Accounts</h3>
      <el-button type="primary" @click="openCreate">Add User</el-button>
    </div>
    <el-table :data="rows" v-loading="loading" border>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="username" label="Username" width="160" />
      <el-table-column prop="fullName" label="Name" />
      <el-table-column label="Roles">
        <template #default="{ row }">
          <el-tag v-for="r in row.roles" :key="r" size="small" class="role-tag">{{ r }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="Enabled" width="90">
        <template #default="{ row }">
          <el-tag :type="row.enabled ? 'success' : 'info'" size="small">{{ row.enabled ? 'Yes' : 'No' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="Actions" width="260">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">Edit</el-button>
          <el-button size="small" @click="openReset(row)">Reset Password</el-button>
          <el-button size="small" type="danger" @click="remove(row)">Delete</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialog" :title="form.id ? 'Edit User' : 'Add User'" width="460px">
      <el-form :model="form" label-width="110px">
        <el-form-item v-if="!form.id" label="Username"><el-input v-model="form.username" /></el-form-item>
        <el-form-item v-if="!form.id" label="Password"><el-input v-model="form.password" type="password" show-password /></el-form-item>
        <el-form-item label="Full Name"><el-input v-model="form.fullName" /></el-form-item>
        <el-form-item label="Roles">
          <el-checkbox-group v-model="form.roles">
            <el-checkbox v-for="r in roles" :key="r.code" :value="r.code">{{ r.name }}</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="Enabled">
          <el-switch v-model="form.enabled" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">Cancel</el-button>
        <el-button type="primary" @click="save">Save</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="resetDialog" title="Reset Password" width="400px">
      <el-form label-width="120px">
        <el-form-item label="New Password">
          <el-input v-model="newPassword" type="password" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="resetDialog = false">Cancel</el-button>
        <el-button type="primary" @click="doReset">Reset</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listUsers, createUser, updateUser, resetPassword, deleteUser, listRoles } from '../../api/users'
import { showError } from '../../utils/error'

const rows = ref([])
const roles = ref([])
const loading = ref(false)
const dialog = ref(false)
const resetDialog = ref(false)
const resetTarget = ref(null)
const newPassword = ref('')
const form = ref({ id: null, username: '', password: '', fullName: '', roles: [], enabled: true })

async function load() {
  loading.value = true
  try {
    rows.value = await listUsers()
  } catch (e) {
    showError(e)
  } finally {
    loading.value = false
  }
}
function openCreate() {
  form.value = { id: null, username: '', password: '', fullName: '', roles: [], enabled: true }
  dialog.value = true
}
function openEdit(row) {
  form.value = { id: row.id, username: row.username, password: '', fullName: row.fullName, roles: [...row.roles], enabled: row.enabled }
  dialog.value = true
}
async function save() {
  try {
    if (form.value.id) {
      await updateUser(form.value.id, { fullName: form.value.fullName, enabled: form.value.enabled, roles: form.value.roles })
    } else {
      await createUser(form.value)
    }
    ElMessage.success('Saved')
    dialog.value = false
    load()
  } catch (e) {
    showError(e)
  }
}
function openReset(row) {
  resetTarget.value = row
  newPassword.value = ''
  resetDialog.value = true
}
async function doReset() {
  try {
    await resetPassword(resetTarget.value.id, newPassword.value)
    ElMessage.success('Password reset')
    resetDialog.value = false
  } catch (e) {
    showError(e)
  }
}
async function remove(row) {
  try {
    await ElMessageBox.confirm(`Delete user "${row.username}"?`, 'Confirm', { type: 'warning' })
    await deleteUser(row.id)
    ElMessage.success('Deleted')
    load()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') showError(e)
  }
}
onMounted(async () => {
  load()
  try {
    roles.value = await listRoles()
  } catch (e) {
    showError(e)
  }
})
</script>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}
.toolbar h3 {
  margin: 0;
}
.role-tag {
  margin-right: 4px;
}
</style>
