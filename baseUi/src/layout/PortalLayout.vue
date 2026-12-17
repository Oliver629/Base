<template>
  <div class="portal-wrapper">
    <header class="portal-header">
      <div class="portal-header-inner">
        <div class="brand" @click="goHome()">
          <el-icon class="brand-icon"><Shop /></el-icon>
          <span class="brand-name">校园闲置与租赁平台</span>
        </div>

        <nav class="portal-nav">
          <a
            class="nav-item"
            :class="{ active: isAllMarket }"
            @click="goHome()"
          >全部好物</a>
          <a
            class="nav-item"
            :class="{ active: route.query.tradeType === '1' }"
            @click="goHome(1)"
          >二手售卖</a>
          <a
            class="nav-item"
            :class="{ active: route.query.tradeType === '2' }"
            @click="goHome(2)"
          >闲置租赁</a>
        </nav>

        <div class="portal-actions">
          <el-button type="primary" plain round @click="goPublish">
            <el-icon><Plus /></el-icon>
            <span style="margin-left: 4px">发布闲置</span>
          </el-button>

          <template v-if="userStore.token">
            <el-button
              v-permission="['system:user:list', 'system:category:list', 'biz:item:manage']"
              round
              @click="router.push('/dashboard')"
            >管理中心</el-button>
            <el-dropdown @command="handleCommand">
              <span class="user-trigger">
                <el-avatar :size="30" icon="UserFilled" />
                <span class="nickname">{{ userStore.userInfo?.nickname || userStore.userInfo?.username || '用户' }}</span>
                <el-icon><ArrowDown /></el-icon>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="my">我的发布</el-dropdown-item>
                  <el-dropdown-item
                    v-if="hasAdminAccess"
                    command="dashboard"
                  >进入后台</el-dropdown-item>
                  <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>

          <template v-else>
            <el-button type="primary" round @click="goLogin">登录 / 注册</el-button>
          </template>
        </div>
      </div>
    </header>

    <main class="portal-main">
      <div class="portal-container">
        <router-view />
      </div>
    </main>

    <footer class="portal-footer">
      校园二手闲置交易与租赁平台 · 校内面交更放心
    </footer>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const isAllMarket = computed(() =>
  (route.path === '/' || route.path === '/market') && !route.query.tradeType
)

const ADMIN_PERMS = ['system:user:list', 'system:category:list', 'biz:item:manage']
const hasAdminAccess = computed(() =>
  ADMIN_PERMS.some(code => userStore.hasPermission(code))
)

function goHome(tradeType) {
  if (tradeType) {
    router.push({ path: '/market', query: { tradeType: String(tradeType) } })
  } else {
    router.push('/market')
  }
}

function goPublish() {
  if (!userStore.token) {
    router.push({ path: '/login', query: { redirect: '/my-items' } })
    return
  }
  router.push('/my-items')
}

function goLogin() {
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}

async function handleCommand(command) {
  if (command === 'my') {
    router.push('/my-items')
  } else if (command === 'dashboard') {
    router.push('/dashboard')
  } else if (command === 'logout') {
    await userStore.logout()
    router.push('/market')
  }
}
</script>

<style scoped>
.portal-wrapper {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: #f5f7fa;
}

.portal-header {
  position: sticky;
  top: 0;
  z-index: 100;
  background: #fff;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.portal-header-inner {
  max-width: 1240px;
  margin: 0 auto;
  height: 64px;
  padding: 0 20px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: #303133;
}

.brand-icon {
  font-size: 24px;
  color: #409eff;
}

.brand-name {
  font-size: 18px;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.portal-nav {
  display: flex;
  align-items: center;
  gap: 28px;
  flex: 1;
}

.nav-item {
  font-size: 15px;
  color: #606266;
  cursor: pointer;
  padding: 6px 2px;
  border-bottom: 2px solid transparent;
  transition: all 0.2s;
}

.nav-item:hover,
.nav-item.active {
  color: #409eff;
  border-bottom-color: #409eff;
  font-weight: 600;
}

.portal-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-trigger {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: #303133;
}

.nickname {
  font-size: 14px;
  max-width: 100px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.portal-main {
  flex: 1;
}

.portal-container {
  max-width: 1240px;
  margin: 0 auto;
  padding: 8px 0 32px;
}

.portal-footer {
  text-align: center;
  padding: 18px;
  color: #909399;
  font-size: 13px;
  background: #fff;
  border-top: 1px solid #ebeef5;
}
</style>
