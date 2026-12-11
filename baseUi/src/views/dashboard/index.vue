<template>
  <div class="page-container">
    <el-row :gutter="16">
      <el-col :span="8">
        <el-card shadow="never">
          <template #title><span class="text-muted">当前账号</span></template>
          <div class="stat">{{ userStore.userInfo?.nickname || '-' }}</div>
          <div class="text-muted">@{{ userStore.userInfo?.username || '-' }}</div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="never">
          <template #title><span class="text-muted">角色</span></template>
          <div class="stat">{{ userStore.roles.join(' / ') || '无' }}</div>
          <div class="text-muted">来自 sys_role + sys_user_role</div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="never">
          <template #title><span class="text-muted">可见菜单</span></template>
          <div class="stat">{{ userStore.menus.filter(m => m.menuType === 'C').length }}</div>
          <div class="text-muted">后端动态下发，前端按权限渲染</div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" style="margin-top: 16px">
      <template #title><span>这是一个可复制改造的毕设底座</span></template>
      <ol class="steps">
        <li>数据库：<code>sql/schema.sql</code> + <code>sql/data.sql</code>，含 RBAC 与示例公告。</li>
        <li>后端：<code>baseBoot</code> 提供登录/JWT/统一响应/分页/上传/示例 CRUD。</li>
        <li>前端：<code>baseUi</code> 提供动态菜单、登录态、权限指令、表格弹窗样板。</li>
        <li>改造：把「示例公告」复制成商品/线路/文章/订单，改实体、SQL、菜单、前端 views 即可。</li>
      </ol>
      <div class="text-muted" style="margin-top: 12px">
        接口文档：<a href="http://localhost:8080/doc.html" target="_blank">http://localhost:8080/doc.html</a>（需先启动后端）
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
</script>

<style scoped>
.stat { font-size: 22px; font-weight: 700; margin: 6px 0; }
.steps { line-height: 2; padding-left: 20px; }
code {
  background: #f4f4f5;
  padding: 2px 6px;
  border-radius: 4px;
  font-size: 13px;
}
</style>
