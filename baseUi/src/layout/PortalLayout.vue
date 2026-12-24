<template>
  <div class="portal-wrapper">
    <header class="portal-header">
      <div class="portal-header-inner">
        <el-tooltip content="返回校园闲置广场首页" placement="bottom">
          <div class="brand" @click="goHome()">
            <el-icon class="brand-icon"><Shop /></el-icon>
            <span class="brand-name">校园二手闲置交易平台</span>
          </div>
        </el-tooltip>

        <nav class="portal-nav">
          <a
            class="nav-item"
            :class="{ active: isMarket }"
            @click="goHome()"
          >闲置广场</a>
          <a
            class="nav-item"
            :class="{ active: isWanted }"
            @click="goWanted()"
          >求购广场</a>
          <a
            class="nav-item"
            :class="{ active: isMessages }"
            @click="goMessages()"
          >
            <span>消息中心</span>
            <el-badge
              v-if="userStore.token && notificationStore.totalUnreadCount > 0"
              :value="notificationStore.totalUnreadCount"
              :max="99"
              class="nav-badge"
            />
          </a>
        </nav>

        <div class="portal-actions">
          <template v-if="userStore.token">
            <el-tooltip content="进入平台管理后台" placement="bottom">
              <el-button
                v-permission="['system:user:list', 'system:category:list', 'biz:item:manage', 'biz:order:manage', 'biz:wanted:manage']"
                round
                @click="router.push('/dashboard')"
              >管理中心</el-button>
            </el-tooltip>
            <el-tooltip content="点击进入个人空间" placement="bottom">
              <div class="user-trigger" @click="goProfile">
                <el-avatar
                  :size="30"
                  :src="userStore.userInfo?.avatar ? fileUrl(userStore.userInfo.avatar) : ''"
                  icon="UserFilled"
                />
                <span class="nickname">{{ userStore.userInfo?.nickname || userStore.userInfo?.username || '用户' }}</span>
              </div>
            </el-tooltip>
            <el-tooltip content="退出当前账号登录" placement="bottom">
              <el-button link type="info" @click="handleLogout">退出登录</el-button>
            </el-tooltip>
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
      校园二手闲置交易平台 · 校内面交更放心
    </footer>

    <el-tooltip v-if="showFloatingPublish" content="发布一条新的二手闲置商品" placement="top">
      <button
        type="button"
        class="floating-publish-btn"
        @click="goPublish"
      >
        <el-icon><Plus /></el-icon>
        <span>发布闲置</span>
      </button>
    </el-tooltip>

    <!-- 右下角 AI 交易助手悬浮入口 -->
    <el-tooltip content="AI 找货 / 卖家估价发帖助手" placement="left">
      <button
        type="button"
        class="floating-ai-btn"
        @click="aiDrawerVisible = true"
      >
        <el-icon><MagicStick /></el-icon>
        <span>AI 交易助手</span>
      </button>
    </el-tooltip>

    <AiAssistantDrawer v-model="aiDrawerVisible" />
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { useNotificationStore } from '@/store/notification'
import { fileUrl } from '@/api/file'
import AiAssistantDrawer from '@/components/ai/AiAssistantDrawer.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const notificationStore = useNotificationStore()

const aiDrawerVisible = ref(false)
let pollTimer = null

const isMarket = computed(() =>
  route.path === '/' || route.path.startsWith('/market')
)
const isWanted = computed(() => route.path.startsWith('/wanted'))
const isMessages = computed(() => route.path.startsWith('/messages'))
const showFloatingPublish = computed(() => route.path === '/market' || route.path === '/')

function goHome() {
  router.push('/market')
}

function goWanted() {
  router.push('/wanted')
}

function goMessages() {
  if (!userStore.token) {
    router.push({ path: '/login', query: { redirect: '/messages' } })
    return
  }
  router.push('/messages')
}

function goProfile() {
  if (!userStore.token) {
    router.push({ path: '/login', query: { redirect: '/profile/orders' } })
    return
  }
  router.push('/profile/orders')
}

function goPublish() {
  if (!userStore.token) {
    router.push({ path: '/login', query: { redirect: '/profile/items?action=create' } })
    return
  }
  router.push('/profile/items?action=create')
}

function goLogin() {
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}

async function handleLogout() {
  await userStore.logout()
  notificationStore.reset()
  router.push('/market')
}

watch(
  () => userStore.token,
  token => {
    if (token) {
      notificationStore.refreshUnreadCount()
    } else {
      notificationStore.reset()
    }
  }
)

onMounted(() => {
  if (userStore.token) {
    notificationStore.refreshUnreadCount()
  }
  pollTimer = setInterval(() => {
    if (userStore.token) {
      notificationStore.refreshUnreadCount()
    }
  }, 30000)
})

onBeforeUnmount(() => {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
})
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
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 15px;
  color: #606266;
  cursor: pointer;
  padding: 6px 2px;
  border-bottom: 2px solid transparent;
  transition: all 0.2s;
}

.nav-badge {
  display: inline-flex;
  align-items: center;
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
  padding: 18px 18px 76px;
  color: #909399;
  font-size: 13px;
  background: #fff;
  border-top: 1px solid #ebeef5;
}

.floating-publish-btn {
  position: fixed;
  left: 50%;
  bottom: 24px;
  transform: translateX(-50%);
  z-index: 99;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  height: 46px;
  padding: 0 26px;
  border: none;
  border-radius: 999px;
  background: linear-gradient(135deg, #409eff 0%, #2563eb 100%);
  color: #fff;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.5px;
  cursor: pointer;
  box-shadow: 0 8px 22px rgba(37, 99, 235, 0.35);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.floating-publish-btn:hover {
  transform: translateX(-50%) translateY(-2px);
  box-shadow: 0 12px 26px rgba(37, 99, 235, 0.45);
}

.floating-publish-btn:active {
  transform: translateX(-50%) translateY(0);
}

.floating-ai-btn {
  position: fixed;
  right: 24px;
  bottom: 24px;
  z-index: 99;
  display: inline-flex;
  align-items: center;
  gap: 7px;
  height: 44px;
  padding: 0 18px;
  border: none;
  border-radius: 999px;
  background: linear-gradient(135deg, #10b981 0%, #059669 100%);
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  box-shadow: 0 8px 20px rgba(5, 150, 105, 0.35);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.floating-ai-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 12px 24px rgba(5, 150, 105, 0.45);
}
</style>
