<template>
  <el-card>
    <el-tabs v-model="tab">
      <el-tab-pane label="Categories" name="categories">
        <div class="toolbar">
          <el-button type="primary" @click="openCategory()">Add Category</el-button>
        </div>
        <el-table :data="categories" v-loading="loading" border>
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column prop="code" label="Code" width="160" />
          <el-table-column prop="name" label="Name" />
          <el-table-column prop="description" label="Description" show-overflow-tooltip />
          <el-table-column label="Active" width="80">
            <template #default="{ row }">
              <el-tag :type="row.active ? 'success' : 'info'" size="small">{{ row.active ? 'Yes' : 'No' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="Max Score" width="110">
            <template #default="{ row }">
              {{ row.maxScore != null ? row.maxScore : 'No cap' }}
            </template>
          </el-table-column>
          <el-table-column label="Actions" width="180">
            <template #default="{ row }">
              <el-button size="small" @click="openCategory(row)">Edit</el-button>
              <el-button size="small" type="danger" @click="removeCategory(row)">Delete</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="Scoring Rules" name="rules">
        <div class="toolbar">
          <el-button type="primary" @click="openRule()">Add Rule</el-button>
        </div>
        <el-table :data="rules" v-loading="loading" border>
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column prop="categoryName" label="Category" width="180" />
          <el-table-column prop="name" label="Rule" />
          <el-table-column prop="defaultPoints" label="Default Points" width="140" />
          <el-table-column label="Active" width="80">
            <template #default="{ row }">
              <el-tag :type="row.active ? 'success' : 'info'" size="small">{{ row.active ? 'Yes' : 'No' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="Actions" width="180">
            <template #default="{ row }">
              <el-button size="small" @click="openRule(row)">Edit</el-button>
              <el-button size="small" type="danger" @click="removeRule(row)">Delete</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="catDialog" :title="catForm.id ? 'Edit Category' : 'Add Category'" width="460px">
      <el-form :model="catForm" label-width="100px">
        <el-form-item label="Code"><el-input v-model="catForm.code" /></el-form-item>
        <el-form-item label="Name"><el-input v-model="catForm.name" /></el-form-item>
        <el-form-item label="Description"><el-input v-model="catForm.description" type="textarea" /></el-form-item>
        <el-form-item label="Active"><el-switch v-model="catForm.active" /></el-form-item>
        <el-form-item label="Point Cap">
          <el-switch v-model="capEnabled" />
          <span style="margin-left: 8px; color: #909399">{{ capEnabled ? 'Capped' : 'No cap' }}</span>
        </el-form-item>
        <el-form-item v-if="capEnabled" label="Max Score">
          <el-input-number v-model="catForm.maxScore" :precision="2" :step="1" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="catDialog = false">Cancel</el-button>
        <el-button type="primary" @click="saveCategory">Save</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="ruleDialog" :title="ruleForm.id ? 'Edit Rule' : 'Add Rule'" width="460px">
      <el-form :model="ruleForm" label-width="120px">
        <el-form-item label="Category">
          <el-select v-model="ruleForm.categoryId" placeholder="Select category" style="width: 100%">
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="Rule Name"><el-input v-model="ruleForm.name" /></el-form-item>
        <el-form-item label="Default Points"><el-input-number v-model="ruleForm.defaultPoints" :min="0" :precision="2" /></el-form-item>
        <el-form-item label="Active"><el-switch v-model="ruleForm.active" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="ruleDialog = false">Cancel</el-button>
        <el-button type="primary" @click="saveRule">Save</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  listCategories, createCategory, updateCategory, deleteCategory,
  listRules, createRule, updateRule, deleteRule
} from '../../api/categories'
import { showError } from '../../utils/error'

const tab = ref('categories')
const categories = ref([])
const rules = ref([])
const loading = ref(false)
const catDialog = ref(false)
const ruleDialog = ref(false)
const capEnabled = ref(false)
const catForm = ref({ id: null, code: '', name: '', description: '', active: true, maxScore: null })
const ruleForm = ref({ id: null, categoryId: null, name: '', defaultPoints: 0, active: true })

async function load() {
  loading.value = true
  try {
    ;[categories.value, rules.value] = await Promise.all([listCategories(), listRules()])
  } catch (e) {
    showError(e)
  } finally {
    loading.value = false
  }
}
function openCategory(row) {
  catForm.value = row
    ? { ...row }
    : { id: null, code: '', name: '', description: '', active: true, maxScore: null }
  capEnabled.value = catForm.value.maxScore != null
  catDialog.value = true
}
async function saveCategory() {
  if (capEnabled.value && (catForm.value.maxScore == null || catForm.value.maxScore < 0)) {
    ElMessage.error('Max score must be 0 or greater')
    return
  }
  try {
    const payload = { ...catForm.value, maxScore: capEnabled.value ? catForm.value.maxScore : null }
    if (catForm.value.id) await updateCategory(catForm.value.id, payload)
    else await createCategory(payload)
    ElMessage.success('Saved')
    catDialog.value = false
    load()
  } catch (e) {
    showError(e)
  }
}
async function removeCategory(row) {
  try {
    await ElMessageBox.confirm(`Delete category "${row.name}"?`, 'Confirm', { type: 'warning' })
    await deleteCategory(row.id)
    ElMessage.success('Deleted')
    load()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') showError(e)
  }
}
function openRule(row) {
  ruleForm.value = row
    ? { id: row.id, categoryId: row.categoryId, name: row.name, defaultPoints: row.defaultPoints, active: row.active }
    : { id: null, categoryId: categories.value[0]?.id ?? null, name: '', defaultPoints: 0, active: true }
  ruleDialog.value = true
}
async function saveRule() {
  try {
    if (ruleForm.value.id) await updateRule(ruleForm.value.id, ruleForm.value)
    else await createRule(ruleForm.value)
    ElMessage.success('Saved')
    ruleDialog.value = false
    load()
  } catch (e) {
    showError(e)
  }
}
async function removeRule(row) {
  try {
    await ElMessageBox.confirm(`Delete rule "${row.name}"?`, 'Confirm', { type: 'warning' })
    await deleteRule(row.id)
    ElMessage.success('Deleted')
    load()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') showError(e)
  }
}
onMounted(load)
</script>

<style scoped>
.toolbar {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 12px;
}
</style>
