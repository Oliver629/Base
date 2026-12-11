<template>
  <div class="not-found">
    <div style="font-size: 80px; font-weight: 700; color: #409eff">404</div>
    <div class="text-muted">页面不存在，或当前账号没有该菜单权限</div>
    <el-button type="primary" style="margin-top: 20px" @click="$router.push('/dashboard')">
      返回首页
    </el-button>
  </div>
</template>

<script setup>
</script>

<style scoped>
.not-found {
  height: 70vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}
</style>
