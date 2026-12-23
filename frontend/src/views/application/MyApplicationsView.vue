<template>
  <div>
    <el-card>
      <div class="toolbar">
        <h3>My Bonus Applications</h3>
        <el-button type="primary" @click="openCreate">New Application</el-button>
      </div>
      <el-table :data="rows" v-loading="loading" border>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="title" label="Title" show-overflow-tooltip />
        <el-table-column prop="ruleName" label="Rule" width="180" show-overflow-tooltip />
        <el-table-column prop="requestedPoints" label="Requested" width="100" />
        <el-table-column prop="approvedPoints" label="Approved" width="100" />
        <el-table-column label="Status" width="190">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="Actions" width="360">
          <template #default="{ row }">
            <el-button size="small" @click="openHistory(row)">History</el-button>
            <el-button size="small" @click="openAttachments(row)">Evidence</el-button>
            <el-button v-if="editable(row)" size="small" @click="openEdit(row)">Edit</el-button>
            <el-button v-if="editable(row)" size="small" type="primary" @click="submit(row)">Submit</el-button>
            <el-button v-if="editable(row)" size="small" type="danger" @click="remove(row)">Delete</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialog" :title="form.id ? 'Edit Application' : 'New Application'" width="560px" :before-close="handleClose">
      <el-form :model="form" label-width="130px">
        <el-form-item label="Period">
          <el-select v-model="form.periodId" placeholder="Select period" style="width: 100%">
            <el-option v-for="p in periods" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="Scoring Rule">
          <el-select v-model="form.ruleId" placeholder="Select rule" filterable style="width: 100%" @change="onRuleChange">
            <el-option v-for="r in rules" :key="r.id" :label="`${r.name} (${r.defaultPoints} pts)`" :value="r.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="Title"><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="Description"><el-input v-model="form.description" type="textarea" :rows="3" /></el-form-item>
        <el-form-item label="Requested Points">
          <el-input-number v-model="form.requestedPoints" :min="0" :precision="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="onCancel">Cancel</el-button>
        <el-button type="primary" @click="save">Save</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="attachmentsOpen" :title="`Evidence — ${current?.title || ''}`" size="520px">
      <el-upload :http-request="doUpload" :show-file-list="false" accept=".pdf,.jpg,.jpeg,.png">
        <el-button type="primary" :disabled="!current || final(current)">Upload file</el-button>
      </el-upload>
      <div class="upload-hint">Supported formats: PDF, JPG, PNG · Maximum size: 5 MB</div>
      <el-table :data="attachments" v-loading="attLoading" class="att-table">
        <el-table-column prop="originalFilename" label="File" show-overflow-tooltip />
        <el-table-column label="Size" width="100">
          <template #default="{ row }">{{ (row.fileSize / 1024).toFixed(1) }} KB</template>
        </el-table-column>
        <el-table-column label="Actions" width="160">
          <template #default="{ row }">
            <el-button size="small" @click="download(row)">Download</el-button>
            <el-button v-if="!final(current)" size="small" type="danger" @click="removeAtt(row)">Delete</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-drawer>

    <el-drawer v-model="timelineOpen" :title="`History — ${current?.title || ''}`" size="480px">
      <el-timeline>
        <el-timeline-item
          v-for="(e, i) in timelineEvents"
          :key="i"
          :timestamp="formatTime(e.at)"
          :type="e.type === 'SUBMISSION' ? 'success' : 'primary'"
        >
          <div class="tl-title">{{ e.actorName }} · {{ actionLabel(e) }}</div>
          <div v-if="e.comments" class="tl-body">{{ e.comments }}</div>
          <div v-if="e.confirmedPoints != null" class="tl-body">Confirmed points: {{ e.confirmedPoints }}</div>
        </el-timeline-item>
      </el-timeline>
      <el-empty v-if="!timelineEvents.length" description="No history yet" />
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  listMine, createApplication, updateApplication, submitApplication, deleteApplication
} from '../../api/applications'
import { listAttachments, uploadAttachment, deleteAttachment, attachmentUrl } from '../../api/attachments'
import { timeline } from '../../api/reviews'
import { openPeriods } from '../../api/periods'
import { listActiveCategories, listActiveRules } from '../../api/categories'
import { showError, statusLabel } from '../../utils/error'

const rows = ref([])
const periods = ref([])
const rules = ref([])
const loading = ref(false)
const dialog = ref(false)
const form = ref({ id: null, periodId: null, ruleId: null, title: '', description: '', requestedPoints: 0 })
let initialForm = null

const attachmentsOpen = ref(false)
const attachments = ref([])
const attLoading = ref(false)
const current = ref(null)

const timelineOpen = ref(false)
const timelineEvents = ref([])

const EDITABLE = ['DRAFT', 'RETURNED_TO_STUDENT']
const editable = (row) => EDITABLE.includes(row.status)
const final = (row) => row && ['APPROVED', 'REJECTED'].includes(row.status)
function statusType(status) {
  if (status === 'APPROVED') return 'success'
  if (status === 'REJECTED' || status === 'RETURNED_TO_STUDENT') return 'danger'
  if (status === 'DRAFT') return 'info'
  return 'warning'
}

async function load() {
  loading.value = true
  try {
    rows.value = await listMine()
  } catch (e) {
    showError(e)
  } finally {
    loading.value = false
  }
}
async function loadMeta() {
  try {
    periods.value = await openPeriods()
    const cats = await listActiveCategories()
    const all = await Promise.all(cats.map((c) => listActiveRules(c.id)))
    rules.value = all.flat()
  } catch (e) {
    showError(e)
  }
}
function onRuleChange(ruleId) {
  const r = rules.value.find((x) => x.id === ruleId)
  if (r) form.value.requestedPoints = r.defaultPoints
}
function openCreate() {
  form.value = {
    id: null, periodId: periods.value[0]?.id ?? null,
    ruleId: rules.value[0]?.id ?? null, title: '', description: '', requestedPoints: rules.value[0]?.defaultPoints ?? 0
  }
  markClean()
  dialog.value = true
}
function openEdit(row) {
  form.value = {
    id: row.id, periodId: row.periodId, ruleId: row.ruleId,
    title: row.title, description: row.description, requestedPoints: row.requestedPoints
  }
  markClean()
  dialog.value = true
}
async function save() {
  try {
    if (form.value.id) await updateApplication(form.value.id, form.value)
    else await createApplication(form.value)
    ElMessage.success('Saved')
    dialog.value = false
    load()
  } catch (e) {
    showError(e)
  }
}
function markClean() {
  initialForm = JSON.stringify(form.value)
}
function isDirty() {
  return initialForm !== null && JSON.stringify(form.value) !== initialForm
}
async function confirmDiscard() {
  await ElMessageBox.confirm('Discard unsaved changes?', 'Unsaved changes', {
    type: 'warning', confirmButtonText: 'Discard', cancelButtonText: 'Keep editing'
  })
}
async function handleClose(done) {
  if (!isDirty()) { done(); return }
  try { await confirmDiscard(); done() } catch (e) { /* keep editing */ }
}
async function onCancel() {
  if (!isDirty()) { dialog.value = false; return }
  try { await confirmDiscard(); dialog.value = false } catch (e) { /* keep editing */ }
}
async function submit(row) {
  try {
    await submitApplication(row.id)
    ElMessage.success('Submitted for review')
    load()
  } catch (e) {
    showError(e)
  }
}
async function remove(row) {
  try {
    await ElMessageBox.confirm(`Delete application "${row.title}"?`, 'Confirm', { type: 'warning' })
    await deleteApplication(row.id)
    ElMessage.success('Deleted')
    load()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') showError(e)
  }
}

async function openAttachments(row) {
  current.value = row
  attachmentsOpen.value = true
  await loadAttachments()
}
async function loadAttachments() {
  attLoading.value = true
  try {
    attachments.value = await listAttachments(current.value.id)
  } catch (e) {
    showError(e)
  } finally {
    attLoading.value = false
  }
}
async function doUpload({ file }) {
  try {
    await uploadAttachment(current.value.id, file)
    ElMessage.success('Uploaded')
    loadAttachments()
  } catch (e) {
    showError(e)
  }
}
function download(row) {
  window.open(attachmentUrl(current.value.id, row.id), '_blank')
}
async function removeAtt(row) {
  try {
    await deleteAttachment(current.value.id, row.id)
    ElMessage.success('Deleted')
    loadAttachments()
  } catch (e) {
    showError(e)
  }
}

async function openHistory(row) {
  current.value = row
  timelineOpen.value = true
  timelineEvents.value = []
  try {
    timelineEvents.value = await timeline(row.id)
  } catch (e) {
    showError(e)
  }
}
function actionLabel(e) {
  if (e.type === 'SUBMISSION') {
    return e.action === 'SUBMITTED' ? `Submitted (revision ${e.revisionNo})` : `Resubmitted (revision ${e.revisionNo})`
  }
  const tier = e.reviewTier === 1 ? 'First-tier' : 'Second-tier'
  const verbs = { APPROVE: 'approved', REJECT: 'rejected', RETURN: 'returned for revision', CONFIRM: 'confirmed' }
  return `${tier} ${verbs[e.action] || e.action} (revision ${e.revisionNo})`
}
function formatTime(t) {
  return t ? new Date(t).toLocaleString() : ''
}

onMounted(async () => {
  load()
  await loadMeta()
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
.att-table {
  margin-top: 16px;
}
.upload-hint {
  color: #909399;
  font-size: 12px;
  margin-top: 8px;
}
.tl-title {
  font-weight: 600;
}
.tl-body {
  color: #606266;
  font-size: 13px;
  margin-top: 2px;
}
</style>
