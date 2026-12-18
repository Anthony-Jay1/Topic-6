<template>
  <el-card>
    <div class="toolbar">
      <h3>Class Representatives</h3>
      <el-button type="primary" @click="openCreate">Assign Representative</el-button>
    </div>
    <el-table :data="rows" v-loading="loading" border>
      <el-table-column prop="username" label="Username" width="160" />
      <el-table-column prop="fullName" label="Name" />
      <el-table-column prop="classCode" label="Class Code" width="140" />
      <el-table-column prop="className" label="Class" />
      <el-table-column label="Actions" width="120">
        <template #default="{ row }">
          <el-button size="small" type="danger" @click="remove(row)">Remove</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialog" title="Assign Representative" width="460px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="User">
          <el-select v-model="form.userId" placeholder="Select user" filterable style="width: 100%">
            <el-option v-for="u in users" :key="u.id" :label="`${u.username} (${u.fullName})`" :value="u.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="Class">
          <el-select v-model="form.classId" placeholder="Select class" style="width: 100%">
            <el-option v-for="c in classes" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">Cancel</el-button>
        <el-button type="primary" @click="save">Assign</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listRepresentatives, assignRepresentative, removeRepresentative, listClasses } from '../../api/org'
import { listUsers } from '../../api/users'
import { showError } from '../../utils/error'

const rows = ref([])
const users = ref([])
const classes = ref([])
const loading = ref(false)
const dialog = ref(false)
const form = ref({ userId: null, classId: null })

async function load() {
  loading.value = true
  try {
    rows.value = await listRepresentatives()
  } catch (e) {
    showError(e)
  } finally {
    loading.value = false
  }
}
function openCreate() {
  form.value = { userId: null, classId: classes.value[0]?.id ?? null }
  dialog.value = true
}
async function save() {
  try {
    await assignRepresentative(form.value)
    ElMessage.success('Assigned')
    dialog.value = false
    load()
  } catch (e) {
    showError(e)
  }
}
async function remove(row) {
  try {
    await ElMessageBox.confirm(`Remove "${row.fullName}" as class representative?`, 'Confirm', { type: 'warning' })
    await removeRepresentative(row.userId)
    ElMessage.success('Removed')
    load()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') showError(e)
  }
}
onMounted(async () => {
  load()
  try {
    ;[users.value, classes.value] = await Promise.all([listUsers(), listClasses()])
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
</style>
