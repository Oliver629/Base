<template>
  <div class="login-page">
    <el-card class="login-card">
      <h2 style="margin: 0 0 6px">校园二手闲置交易平台</h2>
      <p class="text-muted" style="margin: 0 0 24px">登录后可发布闲置、下单交易与管理后台</p>

      <el-form :model="form" @keyup.enter="handleLogin">
        <el-form-item>
          <el-input v-model="form.username" placeholder="用户名" size="large">
            <template #prefix><el-icon><User /></el-icon></template>
          </el-input>
        </el-form-item>
        <el-form-item>
          <el-input
            v-model="form.password"
            type="password"
            placeholder="密码"
            size="large"
            show-password
            @keyup.enter="handleLogin"
          >
            <template #prefix><el-icon><Lock /></el-icon></template>
          </el-input>
        </el-form-item>
        <el-button
          type="primary"
          size="large"
          style="width: 100%; margin-top: 6px"
          :loading="loading"
          @click="handleLogin"
        >
          登录
        </el-button>
      </el-form>

      <div class="tips">
        测试账号：<b>admin / 123456</b>（管理员）<br />
        <b>user / 123456</b>（普通用户，仅可见首页、公告与闲置功能）
        <div style="margin-top: 10px; text-align: right">
          <el-button link type="primary" @click="router.push('/market')">先逛逛，暂不登录 →</el-button>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import { addDynamicRoutes } from '@/router'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)

// 预填测试账号，方便你打开 IDE 后一键联调
const form = reactive({ username: 'admin', password: '123456' })

async function handleLogin() {
  loading.value = true
  try {
    await userStore.login(form)
    addDynamicRoutes(userStore.menus)
    userStore.routesLoaded = true
    ElMessage.success('登录成功')
    const redirect = typeof route.query.redirect === 'string' && route.query.redirect
      ? route.query.redirect
      : '/market'
    router.push(redirect)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #1d3b5c 0%, #0f2027 100%);
}
.login-card { width: 420px; padding: 28px; border-radius: 10px; }
.tips {
  margin-top: 18px;
  padding-top: 16px;
  border-top: 1px solid #eee;
  font-size: 13px;
  color: #606266;
  line-height: 1.8;
}
</style>
