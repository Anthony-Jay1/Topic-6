<template>
  <el-card>
    <div class="toolbar">
      <h3>Base Scores</h3>
      <div class="actions">
        <el-select v-model="periodId" placeholder="Period" style="width: 220px" @change="load">
          <el-option v-for="p in periods" :key="p.id" :label="p.name" :value="p.id" />
        </el-select>
        <el-button type="primary" @click="openDialog">Enter / Update Score</el-button>
      </div>
    </div>
    <el-table :data="rows" v-loading="loading" border>
      <el-table-column prop="studentNumber" label="Student No." width="130" />
      <el-table-column prop="studentName" label="Student" />
      <el-table-column prop="className" label="Class" />
      <el-table-column prop="score" label="Score" width="120" />
      <el-table-column prop="enteredByName" label="Entered By" width="160" />
    </el-table>

    <el-dialog v-model="dialog" title="Enter / Update Base Score" width="440px">
      <el-form label-width="100px">
        <el-form-item label="Student">
          <el-select v-model="form.studentId" placeholder="Select student" filterable style="width: 100%">
            <el-option v-for="s in students" :key="s.userId" :label="`${s.studentNumber} — ${s.fullName}`" :value="s.userId" />
          </el-select>
        </el-form-item>
        <el-form-item label="Score">
          <el-input-number v-model="form.score" :min="0" :max="100" :precision="2" />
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
import { ElMessage } from 'element-plus'
import { listScores, upsertScore } from '../../api/scores'
import { openPeriods } from '../../api/periods'
import { listScopedStudents } from '../../api/org'
import { showError } from '../../utils/error'

const rows = ref([])
const periods = ref([])
const students = ref([])
const periodId = ref(null)
const loading = ref(false)
const dialog = ref(false)
const form = ref({ studentId: null, score: 0 })

async function load() {
  loading.value = true
  try {
    rows.value = await listScores(periodId.value)
  } catch (e) {
    showError(e)
  } finally {
    loading.value = false
  }
}
function openDialog() {
  form.value = { studentId: students.value[0]?.userId ?? null, score: 0 }
  dialog.value = true
}
async function save() {
  try {
    await upsertScore({ studentId: form.value.studentId, periodId: periodId.value, score: form.value.score })
    ElMessage.success('Saved')
    dialog.value = false
    load()
  } catch (e) {
    showError(e)
  }
}
onMounted(async () => {
  try {
    periods.value = await openPeriods()
    if (periods.value.length) {
      periodId.value = periods.value[0].id
      await load()
    }
    students.value = await listScopedStudents()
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
