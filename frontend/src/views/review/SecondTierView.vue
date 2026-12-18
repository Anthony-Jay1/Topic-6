<template>
  <el-card>
    <div class="toolbar">
      <h3>Second-tier Review Queue</h3>
      <div>
        <el-button type="primary" :disabled="!selection.length" @click="openBatch('CONFIRM')">
          Batch Confirm ({{ selection.length }})
        </el-button>
        <el-button @click="load">Refresh</el-button>
      </div>
    </div>
    <el-empty v-if="!loading && rows.length === 0" description="No applications pending second review" />
    <el-table :data="rows" v-loading="loading" border @selection-change="onSelection">
      <el-table-column type="selection" width="50" />
      <el-table-column prop="studentName" label="Student" width="150" />
      <el-table-column prop="title" label="Title" show-overflow-tooltip />
      <el-table-column prop="ruleName" label="Rule" width="180" show-overflow-tooltip />
      <el-table-column prop="requestedPoints" label="Requested" width="100" />
      <el-table-column label="Actions" width="300">
        <template #default="{ row }">
          <el-button size="small" type="primary" @click="openConfirm(row)">Confirm</el-button>
          <el-button size="small" type="warning" @click="openReview(row, 'RETURN')">Return</el-button>
          <el-button size="small" type="danger" @click="openReview(row, 'REJECT')">Reject</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialog" :title="`${decisionLabel} — ${current?.title || ''}`" width="480px">
      <p class="muted">Student: {{ current?.studentName }} · {{ current?.ruleName }}</p>
      <el-form label-width="140px">
        <el-form-item v-if="decision === 'CONFIRM'" label="Confirmed Points">
          <el-input-number v-model="confirmedPoints" :min="0" :precision="2" />
        </el-form-item>
        <el-form-item label="Comments">
          <el-input v-model="comments" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">Cancel</el-button>
        <el-button :type="confirmType" @click="confirm">Confirm {{ decisionLabel }}</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { secondTierQueue, secondTierReview, batchSecondTierReview } from '../../api/reviews'
import { showError } from '../../utils/error'

const rows = ref([])
const loading = ref(false)
const selection = ref([])
const dialog = ref(false)
const current = ref(null)
const decision = ref('')
const comments = ref('')
const confirmedPoints = ref(0)
const decisionLabel = ref('')
const confirmType = ref('primary')

async function load() {
  loading.value = true
  try {
    rows.value = await secondTierQueue()
    selection.value = []
  } catch (e) {
    showError(e)
  } finally {
    loading.value = false
  }
}
function onSelection(sel) {
  selection.value = sel
}
function openConfirm(row) {
  current.value = row
  decision.value = 'CONFIRM'
  comments.value = ''
  confirmedPoints.value = Number(row.requestedPoints) || 0
  decisionLabel.value = 'Confirm'
  confirmType.value = 'primary'
  dialog.value = true
}
function openReview(row, d) {
  current.value = row
  decision.value = d
  comments.value = ''
  decisionLabel.value = d === 'RETURN' ? 'Return' : 'Reject'
  confirmType.value = d === 'RETURN' ? 'warning' : 'danger'
  dialog.value = true
}
async function confirm() {
  try {
    if (decision.value === 'CONFIRM') {
      await secondTierReview(current.value.id, { decision: decision.value, comments: comments.value, confirmedPoints: confirmedPoints.value })
    } else {
      await secondTierReview(current.value.id, { decision: decision.value, comments: comments.value })
    }
    ElMessage.success(`${decisionLabel.value} recorded`)
    dialog.value = false
    load()
  } catch (e) {
    showError(e)
  }
}
function openBatch() {
  ElMessage.info('Batch confirm uses each application\u2019s requested points.')
  const items = selection.value.map((r) => ({
    applicationId: r.id, decision: 'CONFIRM', comments: '', confirmedPoints: r.requestedPoints
  }))
  confirmBatch(items)
}
async function confirmBatch(items) {
  try {
    await batchSecondTierReview(items)
    ElMessage.success(`Confirmed ${items.length} applications`)
    load()
  } catch (e) {
    showError(e)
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
.muted {
  color: #909399;
  margin: 0 0 12px;
}
</style>
