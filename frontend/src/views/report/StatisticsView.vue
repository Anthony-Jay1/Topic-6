<template>
  <div>
    <el-card class="section">
      <div class="toolbar">
        <h3>Statistics</h3>
        <div class="actions">
          <el-select v-model="periodId" placeholder="Period" style="width: 220px" @change="load">
            <el-option v-for="p in periods" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
          <el-button type="primary" @click="doExport">Export Excel</el-button>
        </div>
      </div>

      <el-row v-if="stats" :gutter="16">
        <el-col :span="4"><el-statistic title="Students" :value="stats.studentCount" /></el-col>
        <el-col :span="4"><el-statistic title="Average" :value="stats.averageTotal" :precision="2" /></el-col>
        <el-col :span="4"><el-statistic title="Highest" :value="stats.highestTotal" :precision="2" /></el-col>
        <el-col :span="4"><el-statistic title="Lowest" :value="stats.lowestTotal" :precision="2" /></el-col>
        <el-col :span="4"><el-statistic title="Bonus Total" :value="stats.totalBonusPoints" :precision="2" /></el-col>
        <el-col :span="4"><el-statistic title="Deduction Total" :value="stats.totalDeductionPoints" :precision="2" /></el-col>
      </el-row>
    </el-card>

    <el-card class="section">
      <h3>By Class</h3>
      <el-table :data="stats?.byClass || []" border>
        <el-table-column prop="classId" label="Class ID" width="100" />
        <el-table-column prop="className" label="Class" />
        <el-table-column prop="studentCount" label="Students" width="120" />
        <el-table-column prop="averageTotal" label="Average Total" width="140" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { statistics, exportScores } from '../../api/report'
import { openPeriods } from '../../api/periods'
import { showError } from '../../utils/error'

const stats = ref(null)
const periods = ref([])
const periodId = ref(null)

async function load() {
  try {
    stats.value = await statistics(periodId.value)
  } catch (e) {
    showError(e)
  }
}
async function doExport() {
  try {
    const blob = await exportScores(periodId.value)
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `scores_period_${periodId.value}.xlsx`
    a.click()
    URL.revokeObjectURL(url)
    ElMessage.success('Export downloaded')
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
  } catch (e) {
    showError(e)
  }
})
</script>

<style scoped>
.section {
  margin-bottom: 16px;
}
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
.section h3 {
  margin-top: 0;
}
</style>
