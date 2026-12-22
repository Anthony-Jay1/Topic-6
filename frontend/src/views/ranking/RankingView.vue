<template>
  <el-card>
    <el-tabs v-model="tab">
      <el-tab-pane label="Class Ranking" name="class">
        <div class="toolbar">
          <h3>Class Ranking</h3>
          <el-select v-model="periodId" placeholder="Period" style="width: 240px" @change="loadClass">
            <el-option v-for="p in periods" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
        </div>
        <el-table :data="classRows" v-loading="classLoading" border :row-class-name="highlight">
          <el-table-column prop="rank" label="Rank" width="80" />
          <el-table-column prop="studentNumber" label="Student No." width="130" />
          <el-table-column prop="studentName" label="Name" />
          <el-table-column prop="className" label="Class" />
          <el-table-column prop="baseScore" label="Base" width="100">
            <template #default="{ row }">{{ row.baseScore ?? '—' }}</template>
          </el-table-column>
          <el-table-column prop="bonusPoints" label="Bonus" width="100" />
          <el-table-column prop="deductionPoints" label="Deduction" width="110" />
          <el-table-column prop="total" label="Total" width="110" />
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="Major Ranking" name="major">
        <div class="toolbar">
          <el-select v-model="majorId" placeholder="Select major" style="width: 220px" @change="loadMajor">
            <el-option v-for="m in majors" :key="m.id" :label="m.name" :value="m.id" />
          </el-select>
          <el-select v-model="majorPeriodId" placeholder="Period" style="width: 240px" @change="loadMajor">
            <el-option v-for="p in periods" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
        </div>
        <el-table :data="majorRows" v-loading="majorLoading" border :row-class-name="highlight">
          <el-table-column prop="rank" label="Rank" width="80" />
          <el-table-column prop="studentNumber" label="Student No." width="130" />
          <el-table-column prop="studentName" label="Name" />
          <el-table-column prop="className" label="Class" />
          <el-table-column prop="baseScore" label="Base" width="100">
            <template #default="{ row }">{{ row.baseScore ?? '—' }}</template>
          </el-table-column>
          <el-table-column prop="bonusPoints" label="Bonus" width="100" />
          <el-table-column prop="deductionPoints" label="Deduction" width="110" />
          <el-table-column prop="total" label="Total" width="110" />
        </el-table>
      </el-tab-pane>
    </el-tabs>
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ranking, majorRanking } from '../../api/ranking'
import { listAllMajors } from '../../api/org'
import { openPeriods } from '../../api/periods'
import { showError } from '../../utils/error'

const tab = ref('class')
const periods = ref([])
const majors = ref([])

const periodId = ref(null)
const classRows = ref([])
const classLoading = ref(false)

const majorId = ref(null)
const majorPeriodId = ref(null)
const majorRows = ref([])
const majorLoading = ref(false)

async function loadClass() {
  classLoading.value = true
  try {
    classRows.value = await ranking(periodId.value)
  } catch (e) {
    showError(e)
  } finally {
    classLoading.value = false
  }
}
async function loadMajor() {
  if (!majorId.value || !majorPeriodId.value) return
  majorLoading.value = true
  try {
    majorRows.value = await majorRanking(majorId.value, majorPeriodId.value)
  } catch (e) {
    showError(e)
  } finally {
    majorLoading.value = false
  }
}
const highlight = ({ row }) => (row.rank === 1 ? 'top-row' : '')
onMounted(async () => {
  try {
    periods.value = await openPeriods()
    majors.value = await listAllMajors()
    if (periods.value.length) {
      periodId.value = periods.value[0].id
      majorPeriodId.value = periods.value[0].id
      await loadClass()
    }
    if (majors.value.length) majorId.value = majors.value[0].id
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
  gap: 12px;
}
.toolbar h3 {
  margin: 0;
}
:deep(.top-row) {
  background: #f0f9eb;
}
</style>
