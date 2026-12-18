<template>
  <div>
    <el-card v-if="profile" class="profile-card">
      <h3>My Profile</h3>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="Name">{{ profile.fullName }}</el-descriptions-item>
        <el-descriptions-item label="Username">{{ profile.username }}</el-descriptions-item>
        <el-descriptions-item label="Student No.">{{ profile.studentNumber }}</el-descriptions-item>
        <el-descriptions-item label="Class">{{ profile.className }} ({{ profile.classCode }})</el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-card class="classes-card">
      <h3>My Classes</h3>
      <el-table :data="classes" v-loading="loading" border>
        <el-table-column prop="code" label="Code" width="180" />
        <el-table-column prop="name" label="Name" />
        <el-table-column prop="majorName" label="Major" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { myClasses, myProfile } from '../../api/org'
import { showError } from '../../utils/error'

const classes = ref([])
const profile = ref(null)
const loading = ref(false)

onMounted(async () => {
  loading.value = true
  try {
    classes.value = await myClasses()
    try {
      profile.value = await myProfile()
    } catch {
      // advisors/administrators have no student profile — that's expected
    }
  } catch (e) {
    showError(e)
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.profile-card {
  margin-bottom: 16px;
}
.classes-card h3,
.profile-card h3 {
  margin-top: 0;
}
</style>
