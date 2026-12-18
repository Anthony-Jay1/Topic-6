<template>
  <el-card>
    <div class="toolbar">
      <h3>Evaluation Categories & Scoring Rules</h3>
    </div>
    <el-select v-model="selectedId" placeholder="Select a category" style="width: 320px" @change="loadRules">
      <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
    </el-select>

    <el-table :data="rules" v-loading="loading" border class="rules-table">
      <el-table-column prop="name" label="Rule" />
      <el-table-column prop="defaultPoints" label="Default Points" width="160" />
    </el-table>
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { listActiveCategories, listActiveRules } from '../../api/categories'
import { showError } from '../../utils/error'

const categories = ref([])
const rules = ref([])
const selectedId = ref(null)
const loading = ref(false)

async function loadRules() {
  if (!selectedId.value) return
  loading.value = true
  try {
    rules.value = await listActiveRules(selectedId.value)
  } catch (e) {
    showError(e)
  } finally {
    loading.value = false
  }
}
onMounted(async () => {
  try {
    categories.value = await listActiveCategories()
    if (categories.value.length) {
      selectedId.value = categories.value[0].id
      await loadRules()
    }
  } catch (e) {
    showError(e)
  }
})
</script>

<style scoped>
.toolbar {
  margin-bottom: 16px;
}
.toolbar h3 {
  margin: 0 0 12px;
}
.rules-table {
  margin-top: 16px;
}
</style>
