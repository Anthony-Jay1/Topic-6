<template>
  <el-card>
    <div class="toolbar">
      <h3>Disciplinary Deductions</h3>
      <div class="actions">
        <el-select v-model="periodId" placeholder="Period" style="width: 200px" clearable @change="load">
          <el-option v-for="p in periods" :key="p.id" :label="p.name" :value="p.id" />
        </el-select>
        <el-select v-model="status" placeholder="Status" style="width: 190px" clearable @change="load">
          <el-option label="Pending Confirmation" value="PENDING_CONFIRMATION" />
          <el-option label="Confirmed" value="CONFIRMED" />
          <el-option label="Rejected" value="REJECTED" />
        </el-select>
        <el-button type="primary" @click="openDialog">Add Deduction</el-button>
      </div>
    </div>
    <el-table :data="rows" v-loading="loading" border>
      <el-table-column prop="studentNumber" label="Student No." width="120" />
      <el-table-column prop="studentName" label="Student" width="150" />
      <el-table-column prop="categoryName" label="Category" width="170" />
      <el-table-column prop="reason" label="Reason" show-overflow-tooltip />
      <el-table-column prop="points" label="Points" width="90" />
      <el-table-column label="Status" width="170">
        <template #default="{ row }">
          <el-tag :type="row.status === 'CONFIRMED' ? 'success' : row.status === 'REJECTED' ? 'info' : 'warning'" size="small">
            {{ statusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="Actions" width="200">
        <template #default="{ row }">
          <template v-if="row.status === 'PENDING_CONFIRMATION'">
            <el-button size="small" type="success" @click="decide(row, 'CONFIRM')">Confirm</el-button>
            <el-button size="small" @click="decide(row, 'REJECT')">Reject</el-button>
          </template>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialog" title="Add Deduction" width="460px">
      <el-form label-width="110px">
        <el-form-item label="Student">
          <el-select v-model="form.studentId" placeholder="Select student" filterable style="width: 100%">
            <el-option v-for="s in students" :key="s.userId" :label="`${s.studentNumber} — ${s.fullName}`" :value="s.userId" />
          </el-select>
        </el-form-item>
        <el-form-item label="Category">
          <el-select v-model="form.categoryId" placeholder="Select category" style="width: 100%">
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="Reason"><el-input v-model="form.reason" /></el-form-item>
        <el-form-item label="Points"><el-input-number v-model="form.points" :min="0.01" :precision="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">Cancel</el-button>
        <el-button type="primary" @click="save">Add</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listDeductions, createDeduction, decideDeduction } from '../../api/deductions'
import { openPeriods } from '../../api/periods'
import { listScopedStudents } from '../../api/org'
import { listActiveCategories } from '../../api/categories'
import { showError, statusLabel } from '../../utils/error'

const rows = ref([])
const periods = ref([])
const students = ref([])
const categories = ref([])
const periodId = ref(null)
const status = ref(null)
const loading = ref(false)
const dialog = ref(false)
const form = ref({ studentId: null, categoryId: null, reason: '', points: 0 })

async function load() {
  loading.value = true
  try {
    rows.value = await listDeductions({ periodId: periodId.value ?? undefined, status: status.value ?? undefined })
  } catch (e) {
    showError(e)
  } finally {
    loading.value = false
  }
}
function openDialog() {
  const d = categories.value.find((c) => c.code === 'DISCIPLINARY')
  form.value = {
    studentId: students.value[0]?.userId ?? null,
    categoryId: d?.id ?? categories.value[0]?.id ?? null,
    reason: '',
    points: 0
  }
  dialog.value = true
}
async function save() {
  try {
    await createDeduction({ ...form.value, periodId: periodId.value })
    ElMessage.success('Added')
    dialog.value = false
    load()
  } catch (e) {
    showError(e)
  }
}
async function decide(row, decision) {
  try {
    const action = decision === 'CONFIRM' ? 'confirm' : 'reject'
    await ElMessageBox.confirm(`${action} deduction for ${row.studentName}?`, 'Confirm', { type: 'warning' })
    await decideDeduction(row.id, decision)
    ElMessage.success(decision === 'CONFIRM' ? 'Confirmed' : 'Rejected')
    load()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') showError(e)
  }
}
onMounted(async () => {
  try {
    periods.value = await openPeriods()
    if (periods.value.length) {
      periodId.value = periods.value[0].id
    }
    students.value = await listScopedStudents()
    categories.value = await listActiveCategories()
    await load()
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
.actions {
  display: flex;
  gap: 12px;
}
</style>
