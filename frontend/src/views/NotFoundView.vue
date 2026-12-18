<template>
  <div class="not-found">
    <h1>404</h1>
    <p>Page not found.</p>
    <el-button type="primary" @click="$router.push('/')">Back to dashboard</el-button>
  </div>
</template>

<style scoped>
.not-found {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}
.not-found h1 {
  font-size: 64px;
  margin: 0;
  color: #1f3a5f;
}
</style>
