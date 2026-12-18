<template>
  <el-card>
    <div class="toolbar">
      <h3>Class Ranking</h3>
      <el-select v-model="periodId" placeholder="Period" style="width: 220px" @change="load">
        <el-option v-for="p in periods" :key="p.id" :label="p.name" :value="p.id" />
      </el-select>
    </div>
    <el-table :data="rows" v-loading="loading" border :row-class-name="highlight">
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
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ranking } from '../../api/ranking'
import { openPeriods } from '../../api/periods'
import { showError } from '../../utils/error'

const rows = ref([])
const periods = ref([])
const periodId = ref(null)
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    rows.value = await ranking(periodId.value)
  } catch (e) {
    showError(e)
  } finally {
    loading.value = false
  }
}
const highlight = ({ row }) => (row.rank === 1 ? 'top-row' : '')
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
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}
.toolbar h3 {
  margin: 0;
}
:deep(.top-row) {
  background: #f0f9eb;
}
</style>
