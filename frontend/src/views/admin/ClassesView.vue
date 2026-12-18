<template>
  <el-card>
    <div class="toolbar">
      <h3>Classes</h3>
      <el-button type="primary" @click="openCreate">Add Class</el-button>
    </div>
    <el-table :data="rows" v-loading="loading" border>
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="code" label="Code" width="160" />
      <el-table-column prop="name" label="Name" />
      <el-table-column prop="majorName" label="Major" />
      <el-table-column label="Actions" width="180">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">Edit</el-button>
          <el-button size="small" type="danger" @click="remove(row)">Delete</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialog" :title="form.id ? 'Edit Class' : 'Add Class'" width="440px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="Major">
          <el-select v-model="form.majorId" placeholder="Select major" style="width: 100%">
            <el-option v-for="m in majors" :key="m.id" :label="m.name" :value="m.id" />
          </el-select>
        </el-form-item>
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
import { listMajors, listClasses, createClass, updateClass, deleteClass } from '../../api/org'
import { showError } from '../../utils/error'

const rows = ref([])
const majors = ref([])
const loading = ref(false)
const dialog = ref(false)
const form = ref({ id: null, majorId: null, code: '', name: '' })

async function load() {
  loading.value = true
  try {
    rows.value = await listClasses()
  } catch (e) {
    showError(e)
  } finally {
    loading.value = false
  }
}
function openCreate() {
  form.value = { id: null, majorId: majors.value[0]?.id ?? null, code: '', name: '' }
  dialog.value = true
}
function openEdit(row) {
  form.value = { ...row }
  dialog.value = true
}
async function save() {
  try {
    if (form.value.id) await updateClass(form.value.id, form.value)
    else await createClass(form.value)
    ElMessage.success('Saved')
    dialog.value = false
    load()
  } catch (e) {
    showError(e)
  }
}
async function remove(row) {
  try {
    await ElMessageBox.confirm(`Delete class "${row.name}"?`, 'Confirm', { type: 'warning' })
    await deleteClass(row.id)
    ElMessage.success('Deleted')
    load()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') showError(e)
  }
}
onMounted(async () => {
  load()
  try {
    majors.value = await listMajors()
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
