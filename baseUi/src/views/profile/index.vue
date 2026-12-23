<template>
  <div class="profile-layout">
    <aside class="profile-aside">
      <div class="user-card">
        <el-avatar
          :size="52"
          :src="userStore.userInfo?.avatar ? fileUrl(userStore.userInfo.avatar) : ''"
          icon="UserFilled"
          class="user-avatar"
        />
        <div class="user-name">{{ userStore.userInfo?.nickname || userStore.userInfo?.username || '校园用户' }}</div>
        <div class="user-account">@{{ userStore.userInfo?.username || '-' }}</div>
        <el-tag size="small" :type="isAdmin ? 'danger' : 'info'" class="role-tag">
          {{ isAdmin ? '管理员' : '普通用户' }}
        </el-tag>
        <el-tooltip content="以他人视角预览你的公开主页" placement="bottom">
          <el-button
            v-if="userStore.userInfo?.id"
            type="primary"
            plain
            size="small"
            class="preview-public-btn"
            @click="router.push(`/user/${userStore.userInfo.id}`)"
          >
            查看我的公开主页
          </el-button>
        </el-tooltip>
      </div>

      <el-menu
        :default-active="route.path"
        router
        class="profile-menu"
      >
        <el-menu-item index="/profile/orders">
          <el-icon><Tickets /></el-icon>
          <span>我的订单</span>
        </el-menu-item>
        <el-menu-item index="/profile/items">
          <el-icon><Box /></el-icon>
          <span>我的发布</span>
        </el-menu-item>
        <el-menu-item index="/profile/wanted">
          <el-icon><Search /></el-icon>
          <span>我的求购</span>
        </el-menu-item>
        <el-menu-item index="/profile/favorites">
          <el-icon><Star /></el-icon>
          <span>我的收藏</span>
        </el-menu-item>
        <el-menu-item index="/profile/settings">
          <el-icon><User /></el-icon>
          <span>账号设置</span>
        </el-menu-item>
        <el-menu-item v-if="hasAdminAccess" index="/dashboard">
          <el-icon><Setting /></el-icon>
          <span>进入管理后台</span>
        </el-menu-item>
      </el-menu>
    </aside>

    <section class="profile-content">
      <div class="content-header">
        <h2 class="content-title">{{ route.meta?.title || '个人中心' }}</h2>
      </div>
      <router-view />
    </section>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { fileUrl } from '@/api/file'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const ADMIN_PERMS = ['system:user:list', 'system:category:list', 'biz:item:manage', 'biz:order:manage', 'biz:wanted:manage']
const hasAdminAccess = computed(() =>
  ADMIN_PERMS.some(code => userStore.hasPermission(code))
)
const isAdmin = computed(() => (userStore.roles || []).includes('ADMIN'))
</script>

<style scoped>
.profile-layout {
  display: flex;
  align-items: flex-start;
  gap: 20px;
  padding: 16px 20px;
}

.profile-aside {
  width: 230px;
  flex-shrink: 0;
  background: #fff;
  border-radius: 10px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.05);
  overflow: hidden;
}

.user-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 24px 16px 18px;
  border-bottom: 1px solid #f0f2f5;
  background: linear-gradient(180deg, #f4f8ff 0%, #ffffff 100%);
}

.user-avatar {
  background: #409eff;
  color: #fff;
}

.user-name {
  margin-top: 10px;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.user-account {
  margin-top: 2px;
  font-size: 12px;
  color: #909399;
}

.role-tag {
  margin-top: 8px;
}

.preview-public-btn {
  margin-top: 10px;
}

.profile-menu {
  border-right: none;
  padding: 8px 0;
}

.menu-unread-badge {
  margin-left: auto;
  display: inline-flex;
  align-items: center;
}

.profile-content {
  flex: 1;
  min-width: 0;
}

.content-header {
  margin-bottom: 12px;
}

.content-title {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

@media (max-width: 768px) {
  .profile-layout {
    flex-direction: column;
  }

  .profile-aside {
    width: 100%;
  }
}
</style>
