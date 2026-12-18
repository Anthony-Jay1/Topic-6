<template>
  <el-card>
    <div class="toolbar">
      <h3>Majors</h3>
      <el-button type="primary" @click="openCreate">Add Major</el-button>
    </div>
    <el-table :data="rows" v-loading="loading" border>
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="code" label="Code" width="160" />
      <el-table-column prop="name" label="Name" />
      <el-table-column label="Actions" width="180">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">Edit</el-button>
          <el-button size="small" type="danger" @click="remove(row)">Delete</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialog" :title="form.id ? 'Edit Major' : 'Add Major'" width="420px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="Code"><el-input v-model="form.code" /></el-form-item>
        <el-form-item label="Name"><el-input v-model="form.name" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">Cancel</el-button>
        <el-button type="primary" @click="save">Save</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listMajors, createMajor, updateMajor, deleteMajor } from '../../api/org'
import { showError } from '../../utils/error'

const rows = ref([])
const loading = ref(false)
const dialog = ref(false)
const form = ref({ id: null, code: '', name: '' })

async function load() {
  loading.value = true
  try {
    rows.value = await listMajors()
  } catch (e) {
    showError(e)
  } finally {
    loading.value = false
  }
}
function openCreate() {
  form.value = { id: null, code: '', name: '' }
  dialog.value = true
}
function openEdit(row) {
  form.value = { ...row }
  dialog.value = true
}
async function save() {
  try {
    if (form.value.id) await updateMajor(form.value.id, form.value)
    else await createMajor(form.value)
    ElMessage.success('Saved')
    dialog.value = false
    load()
  } catch (e) {
    showError(e)
  }
}
async function remove(row) {
  try {
    await ElMessageBox.confirm(`Delete major "${row.name}"?`, 'Confirm', { type: 'warning' })
    await deleteMajor(row.id)
    ElMessage.success('Deleted')
    load()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') showError(e)
  }
}
onMounted(load)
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
