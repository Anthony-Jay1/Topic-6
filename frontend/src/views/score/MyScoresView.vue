<template>
  <div>
    <el-card class="section">
      <div class="toolbar">
        <h3>My Score Summary</h3>
        <el-select v-model="periodId" placeholder="Period" style="width: 220px" @change="load">
          <el-option v-for="p in periods" :key="p.id" :label="p.name" :value="p.id" />
        </el-select>
      </div>
      <el-row v-if="total" :gutter="16">
        <el-col :span="6"><el-statistic title="Base Score" :value="total.baseScore ?? 0" :precision="2" /></el-col>
        <el-col :span="6"><el-statistic title="Bonus (Raw)" :value="total.rawBonusPoints ?? 0" :precision="2" /></el-col>
        <el-col :span="6"><el-statistic title="Bonus (Capped)" :value="total.bonusPoints ?? 0" :precision="2" /></el-col>
        <el-col :span="6"><el-statistic title="Deductions" :value="total.deductionPoints ?? 0" :precision="2" /></el-col>
      </el-row>
      <el-row v-if="total" :gutter="16" style="margin-top: 12px">
        <el-col :span="6"><el-statistic title="Total" :value="total.total ?? 0" :precision="2" /></el-col>
      </el-row>
      <el-alert
        v-if="total && total.rawBonusPoints != null && Number(total.rawBonusPoints) > Number(total.bonusPoints ?? 0)"
        type="warning"
        :closable="false"
        style="margin-top: 12px"
        title="A category cap was applied to your bonus points."
        :description="`Raw bonus ${total.rawBonusPoints} was capped to an effective ${total.bonusPoints}.`"
      />
    </el-card>

    <el-card class="section">
      <h3>My Deductions</h3>
      <el-table :data="deductions" v-loading="loading" border>
        <el-table-column prop="categoryName" label="Category" width="180" />
        <el-table-column prop="reason" label="Reason" show-overflow-tooltip />
        <el-table-column prop="points" label="Points" width="100" />
        <el-table-column label="Status" width="170">
          <template #default="{ row }">
            <el-tag :type="row.status === 'CONFIRMED' ? 'success' : row.status === 'REJECTED' ? 'info' : 'warning'" size="small">
              {{ statusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { myRanking } from '../../api/ranking'
import { myDeductions } from '../../api/deductions'
import { openPeriods } from '../../api/periods'
import { showError, statusLabel } from '../../utils/error'

const periods = ref([])
const periodId = ref(null)
const total = ref(null)
const deductions = ref([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    total.value = await myRanking(periodId.value)
    deductions.value = await myDeductions()
  } catch (e) {
    showError(e)
  } finally {
    loading.value = false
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
.section h3 {
  margin-top: 0;
}
</style>
