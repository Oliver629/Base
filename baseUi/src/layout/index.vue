<template>
  <el-container class="layout">
    <el-aside :width="isCollapse ? '64px' : '220px'" class="aside">
      <div class="logo">{{ isCollapse ? 'B' : '平台管理后台' }}</div>
      <el-menu
        :default-active="route.path"
        :collapse="isCollapse"
        router
        unique-opened
        background-color="#001529"
        text-color="#bfcbd9"
        active-text-color="#409eff"
      >
        <el-menu-item v-for="menu in menus" :key="menu.id" :index="menu.path">
          <el-icon>
            <component :is="menu.icon || 'House'" />
          </el-icon>
          <template #title>{{ menu.menuName }}</template>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-left">
          <el-button text @click="isCollapse = !isCollapse">
            <el-icon>
              <component :is="isCollapse ? 'Expand' : 'Fold'" />
            </el-icon>
          </el-button>
          <span>{{ route.meta.title || '后台管理' }}</span>
        </div>
        <div class="header-right">
          <el-button text type="primary" @click="router.push('/market')" style="margin-right: 12px">
            返回前台广场
          </el-button>
          <el-dropdown @command="handleCommand">
            <span class="user-info">
              {{ userStore.userInfo?.nickname || '未登录' }}
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const isCollapse = ref(false)

// 菜单来自后端 sys_menu；首页兜底，保证任何账号都能看到；后台侧边栏隐藏前台个人中心的“我的发布/我的订单”以及“示例公告”入口
const HIDDEN_BACKEND_PATHS = new Set(['/item/my', '/order/my', '/notice'])

const menus = computed(() => {
  const list = (userStore.menus || []).filter(menu => {
    if (menu.menuType !== 'C' || menu.visible === 0) return false
    const normalizedPath = menu.path?.startsWith('/') ? menu.path : `/${menu.path || ''}`
    return !HIDDEN_BACKEND_PATHS.has(normalizedPath)
  })
  if (!list.some(menu => menu.path === '/dashboard')) {
    list.unshift({ id: 0, path: '/dashboard', menuName: '首页', icon: 'House' })
  }
  return list
})

async function handleCommand(command) {
  if (command === 'logout') {
    await userStore.logout()
    router.push('/login')
  }
}
</script>

<style scoped>
.layout { height: 100%; }
.aside { background: #001529; overflow: hidden; }
.logo {
  height: 60px;
  line-height: 60px;
  color: #fff;
  text-align: center;
  font-weight: 700;
  letter-spacing: 1px;
  background: #002140;
  white-space: nowrap;
  overflow: hidden;
}
.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  border-bottom: 1px solid #e8e8e8;
  padding: 0 20px;
}
.header-left { display: flex; align-items: center; gap: 8px; }
.header-right { display: flex; align-items: center; }
.user-info { cursor: pointer; display: flex; align-items: center; gap: 4px; }
.main { background: #f5f7fa; padding: 0; }
</style>
