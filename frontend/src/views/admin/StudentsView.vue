<template>
  <el-card>
    <div class="toolbar">
      <h3>Students</h3>
      <el-button type="primary" @click="openCreate">Add Student</el-button>
    </div>
    <el-table :data="rows" v-loading="loading" border>
      <el-table-column prop="userId" label="User ID" width="90" />
      <el-table-column prop="username" label="Username" width="150" />
      <el-table-column prop="fullName" label="Name" />
      <el-table-column prop="studentNumber" label="Student No." width="140" />
      <el-table-column prop="className" label="Class" />
      <el-table-column label="Actions" width="180">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">Edit</el-button>
          <el-button size="small" type="danger" @click="remove(row)">Delete</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialog" :title="form.userId ? 'Edit Student' : 'Add Student'" width="460px">
      <el-form :model="form" label-width="110px">
        <el-form-item label="User">
          <el-select v-model="form.userId" placeholder="Select user" filterable :disabled="!!form.userId" style="width: 100%">
            <el-option v-for="u in users" :key="u.id" :label="`${u.username} (${u.fullName})`" :value="u.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="Student No.">
          <el-input v-model="form.studentNumber" />
        </el-form-item>
        <el-form-item label="Class">
          <el-select v-model="form.classId" placeholder="Select class" style="width: 100%">
            <el-option v-for="c in classes" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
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
import { listStudents, createStudent, updateStudent, deleteStudent, listClasses } from '../../api/org'
import { listUsers } from '../../api/users'
import { showError } from '../../utils/error'

const rows = ref([])
const users = ref([])
const classes = ref([])
const loading = ref(false)
const dialog = ref(false)
const form = ref({ userId: null, studentNumber: '', classId: null })

async function load() {
  loading.value = true
  try {
    rows.value = await listStudents()
  } catch (e) {
    showError(e)
  } finally {
    loading.value = false
  }
}
function openCreate() {
  form.value = { userId: null, studentNumber: '', classId: classes.value[0]?.id ?? null }
  dialog.value = true
}
function openEdit(row) {
  form.value = { userId: row.userId, studentNumber: row.studentNumber, classId: row.classId }
  dialog.value = true
}
async function save() {
  try {
    if (form.value.userId && rows.value.some((r) => r.userId === form.value.userId)) {
      await updateStudent(form.value.userId, form.value)
    } else {
      await createStudent(form.value)
    }
    ElMessage.success('Saved')
    dialog.value = false
    load()
  } catch (e) {
    showError(e)
  }
}
async function remove(row) {
  try {
    await ElMessageBox.confirm(`Remove student profile for "${row.fullName}"?`, 'Confirm', { type: 'warning' })
    await deleteStudent(row.userId)
    ElMessage.success('Deleted')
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
