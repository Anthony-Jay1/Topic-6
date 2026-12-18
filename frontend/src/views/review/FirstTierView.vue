<template>
  <el-card>
    <div class="toolbar">
      <h3>First-tier Review Queue</h3>
      <el-button @click="load">Refresh</el-button>
    </div>
    <el-empty v-if="!loading && rows.length === 0" description="No applications pending review" />
    <el-table :data="rows" v-loading="loading" border>
      <el-table-column prop="studentName" label="Student" width="160" />
      <el-table-column prop="title" label="Title" show-overflow-tooltip />
      <el-table-column prop="ruleName" label="Rule" width="180" show-overflow-tooltip />
      <el-table-column prop="requestedPoints" label="Points" width="90" />
      <el-table-column label="Actions" width="220">
        <template #default="{ row }">
          <el-button size="small" type="primary" @click="openReview(row, 'APPROVE')">Approve</el-button>
          <el-button size="small" type="warning" @click="openReview(row, 'RETURN')">Return</el-button>
          <el-button size="small" type="danger" @click="openReview(row, 'REJECT')">Reject</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialog" :title="`${decisionLabel} — ${current?.title || ''}`" width="460px">
      <p class="muted">Student: {{ current?.studentName }} · {{ current?.ruleName }} · {{ current?.requestedPoints }} pts</p>
      <el-form label-width="90px">
        <el-form-item label="Comments">
          <el-input v-model="comments" type="textarea" :rows="3" placeholder="Optional comment for the student" />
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
import { firstTierQueue, firstTierReview } from '../../api/reviews'
import { showError } from '../../utils/error'

const rows = ref([])
const loading = ref(false)
const dialog = ref(false)
const current = ref(null)
const decision = ref('')
const comments = ref('')

const decisionLabel = ref('')
const confirmType = ref('primary')

async function load() {
  loading.value = true
  try {
    rows.value = await firstTierQueue()
  } catch (e) {
    showError(e)
  } finally {
    loading.value = false
  }
}
function openReview(row, d) {
  current.value = row
  decision.value = d
  comments.value = ''
  decisionLabel.value = d === 'APPROVE' ? 'Approve' : d === 'RETURN' ? 'Return' : 'Reject'
  confirmType.value = d === 'APPROVE' ? 'primary' : d === 'RETURN' ? 'warning' : 'danger'
  dialog.value = true
}
async function confirm() {
  try {
    await firstTierReview(current.value.id, { decision: decision.value, comments: comments.value })
    ElMessage.success(`${decisionLabel.value} recorded`)
    dialog.value = false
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
