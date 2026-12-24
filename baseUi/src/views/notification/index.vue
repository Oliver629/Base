<template>
  <div class="messages-wrapper">
    <el-card shadow="never" class="notification-page">
      <el-tabs v-model="activeTab" @tab-change="onTabChange">
        <el-tab-pane
          v-for="tab in NOTICE_TABS"
          :key="tab.name"
          :name="tab.name"
        >
          <template #label>
            <span class="tab-label">
              <span>{{ tab.label }}</span>
              <el-badge
                v-if="tabUnreadCount(tab.name) > 0"
                :value="tabUnreadCount(tab.name)"
                :max="99"
                class="tab-badge"
              />
            </span>
          </template>

          <div class="toolbar">
            <span class="toolbar-title">{{ tab.label }}列表</span>
            <el-tooltip content="将该分类下的所有未读消息标记为已读" placement="top">
              <el-button
                type="primary"
                plain
                size="small"
                :disabled="tabUnreadCount(tab.name) <= 0"
                :loading="markingAll"
                @click="handleMarkTabRead(tab.name)"
              >
                全部标为已读
              </el-button>
            </el-tooltip>
          </div>

          <el-empty
            v-if="!loading && pagedNoticeList.length === 0"
            :description="tab.emptyText"
          />

          <div v-loading="loading" class="notice-list">
            <div
              v-for="item in pagedNoticeList"
              :key="item.id"
              class="notice-item"
              :class="{ unread: item.isRead === 0 }"
              @click="handleItemClick(item)"
            >
              <div class="notice-main">
                <div class="notice-title-row">
                  <span v-if="item.isRead === 0" class="unread-dot" />
                  <el-tag size="small" :type="typeTagType(item.type)">
                    {{ typeLabel(item.type) }}
                  </el-tag>
                  <span class="notice-title">{{ item.title }}</span>
                </div>
                <div class="notice-content">{{ item.content }}</div>
                <div class="notice-time">{{ item.createTime }}</div>
              </div>

              <div class="notice-actions" @click.stop>
                <el-button
                  v-if="item.isRead === 0"
                  link
                  type="primary"
                  size="small"
                  @click="handleMarkRead(item)"
                >
                  标为已读
                </el-button>
                <el-button
                  v-if="item.bizId"
                  link
                  type="info"
                  size="small"
                  @click="handleItemClick(item)"
                >
                  查看详情 →
                </el-button>
              </div>
            </div>
          </div>

          <div v-if="filteredNoticeList.length > 0" class="pagination-wrapper">
            <el-pagination
              background
              layout="total, prev, pager, next"
              :total="filteredNoticeList.length"
              v-model:current-page="query.page"
              v-model:page-size="query.size"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane name="messages">
          <template #label>
            <span class="tab-label">
              <span>私信聊天</span>
              <el-badge
                v-if="notificationStore.unreadMessageCount > 0"
                :value="notificationStore.unreadMessageCount"
                :max="99"
                class="tab-badge"
              />
            </span>
          </template>

          <div class="chat-shell">
            <!-- 左侧会话列表 -->
            <aside class="chat-sidebar">
              <div class="chat-sidebar-header">
                <span>会话列表</span>
                <el-tooltip content="获取最新私信会话列表" placement="top">
                  <el-button link type="primary" size="small" @click="loadConversations">
                    刷新
                  </el-button>
                </el-tooltip>
              </div>

              <div v-loading="convLoading" class="conv-list">
                <el-empty
                  v-if="!convLoading && conversations.length === 0 && !activePeerId"
                  description="暂无私信会话"
                  :image-size="60"
                />
                <div
                  v-for="conv in conversations"
                  :key="conv.peerUserId"
                  class="conv-item"
                  :class="{ active: activePeerId === conv.peerUserId }"
                  @click="selectConversation(conv.peerUserId)"
                >
                  <el-badge
                    :value="conv.unreadCount"
                    :hidden="!conv.unreadCount || conv.unreadCount <= 0"
                    :max="99"
                  >
                    <el-avatar
                      :size="38"
                      :src="conv.peerAvatar ? fileUrl(conv.peerAvatar) : ''"
                      icon="UserFilled"
                    />
                  </el-badge>
                  <div class="conv-meta">
                    <div class="conv-top">
                      <span class="conv-name">{{ conv.peerNickname || `用户#${conv.peerUserId}` }}</span>
                      <span class="conv-time">{{ (conv.lastTime || '').slice(5, 16) }}</span>
                    </div>
                    <div class="conv-preview">{{ conv.lastContent || '点击查看聊天记录' }}</div>
                  </div>
                </div>
              </div>
            </aside>

            <!-- 右侧聊天窗口 -->
            <section class="chat-main">
              <div v-if="!activePeerId" class="chat-empty">
                <el-empty description="请选择左侧会话，或从商品详情页点击「私信卖家」发起聊天" />
              </div>

              <template v-else>
                <div class="chat-header">
                  <el-tooltip content="点击查看 TA 的主页" placement="top">
                    <div class="chat-peer clickable-user" @click="goUserProfile(activePeerId)">
                      <el-avatar
                        :size="32"
                        :src="chatData?.peerAvatar ? fileUrl(chatData.peerAvatar) : ''"
                        icon="UserFilled"
                      />
                      <span class="chat-peer-name">
                        {{ chatData?.peerNickname || `用户#${activePeerId}` }}
                      </span>
                    </div>
                  </el-tooltip>
                  <el-tooltip content="获取最新私信记录" placement="top">
                    <el-button link type="primary" size="small" @click="loadChat(activePeerId)">
                      刷新消息
                    </el-button>
                  </el-tooltip>
                </div>

                <!-- 从商品详情页发起咨询时展示的当前咨询商品卡片 -->
                <div
                  v-if="pendingItem"
                  class="pending-item-banner"
                  @click="router.push(`/market/item/${pendingItem.id}`)"
                >
                  <el-image
                    :src="fileUrl(pendingItem.coverImage)"
                    fit="cover"
                    class="item-card-cover"
                  >
                    <template #error>
                      <div class="item-card-cover-empty">无图</div>
                    </template>
                  </el-image>
                  <div class="item-card-info">
                    <div class="item-card-tag-row">
                      <el-tag size="small" type="primary" effect="plain">当前浏览商品</el-tag>
                      <span class="item-card-title">{{ pendingItem.title }}</span>
                    </div>
                    <div class="item-card-price">¥{{ formatPrice(pendingItem.price) }}</div>
                  </div>
                  <span class="item-card-link">查看商品 →</span>
                </div>

                <div ref="chatScrollRef" v-loading="chatLoading" class="chat-messages">
                  <el-empty
                    v-if="!chatLoading && (!chatData?.messages || chatData.messages.length === 0)"
                    description="还没有聊天记录，发一条消息打个招呼吧~"
                    :image-size="64"
                  />

                  <div
                    v-for="msg in chatData?.messages || []"
                    :key="msg.id"
                    class="chat-msg-row"
                    :class="{ mine: msg.isMine }"
                  >
                    <el-avatar
                      v-if="!msg.isMine"
                      :size="32"
                      :src="msg.senderAvatar ? fileUrl(msg.senderAvatar) : ''"
                      icon="UserFilled"
                      class="msg-avatar"
                    />
                    <div class="msg-bubble-wrap">
                      <div class="msg-bubble">{{ msg.content }}</div>
                      <div class="msg-time">{{ msg.createTime }}</div>
                    </div>
                    <el-avatar
                      v-if="msg.isMine"
                      :size="32"
                      :src="msg.senderAvatar ? fileUrl(msg.senderAvatar) : ''"
                      icon="UserFilled"
                      class="msg-avatar"
                    />
                  </div>
                </div>

                <div class="chat-composer">
                  <el-alert
                    v-if="chatData && chatData.canSend === false"
                    type="warning"
                    show-icon
                    :closable="false"
                    :title="chatData.sendTip || '对方回复前只能发送一条私信，请耐心等待对方回复'"
                    class="send-limit-alert"
                  />
                  <el-input
                    v-model="draftContent"
                    type="textarea"
                    :rows="3"
                    maxlength="500"
                    show-word-limit
                    :disabled="chatData?.canSend === false"
                    placeholder="输入私信内容（最多 500 字）..."
                  />
                  <div class="composer-footer">
                    <el-button
                      type="primary"
                      :loading="sendingMsg"
                      :disabled="chatData?.canSend === false || !draftContent.trim()"
                      @click="handleSendMessage"
                    >
                      发送私信
                    </el-button>
                  </div>
                </div>
              </template>
            </section>
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  markNotificationRead,
  pageNotifications
} from '@/api/notification'
import {
  getChatWithUser,
  listConversations,
  sendMessage
} from '@/api/message'
import { getItemDetail } from '@/api/item'
import { fileUrl } from '@/api/file'
import { useNotificationStore } from '@/store/notification'

const NOTICE_TABS = [
  { name: 'comment', label: '留言通知', emptyText: '暂无留言通知' },
  { name: 'order', label: '交易通知', emptyText: '暂无交易通知' },
  { name: 'wanted', label: '报价通知', emptyText: '暂无报价通知' }
]

const route = useRoute()
const router = useRouter()
const notificationStore = useNotificationStore()

function resolveInitialTab() {
  if (route.query.tab === 'messages') return 'messages'
  if (route.query.tab === 'order') return 'order'
  if (route.query.tab === 'wanted') return 'wanted'
  return 'comment'
}

const activeTab = ref(resolveInitialTab())

const loading = ref(false)
const markingAll = ref(false)
const allNotifications = ref([])

const query = reactive({
  page: 1,
  size: 10
})

const convLoading = ref(false)
const conversations = ref([])
const activePeerId = ref(route.query.peerId ? Number(route.query.peerId) : null)
const pendingItemId = ref(route.query.itemId ? Number(route.query.itemId) : undefined)
const pendingItem = ref(null)
const chatLoading = ref(false)
const chatData = ref(null)
const draftContent = ref('')
const sendingMsg = ref(false)
const chatScrollRef = ref(null)

function matchNoticeTab(item, tabName) {
  if (tabName === 'comment') return item.type === 'COMMENT'
  if (tabName === 'wanted') return item.type === 'WANTED'
  return item.type !== 'COMMENT' && item.type !== 'WANTED'
}

function tabUnreadCount(tabName) {
  return allNotifications.value.filter(
    item => matchNoticeTab(item, tabName) && item.isRead === 0
  ).length
}

const filteredNoticeList = computed(() =>
  allNotifications.value.filter(item => matchNoticeTab(item, activeTab.value))
)

const pagedNoticeList = computed(() => {
  const start = (query.page - 1) * query.size
  return filteredNoticeList.value.slice(start, start + query.size)
})

function typeLabel(type) {
  if (type === 'COMMENT') return '留言互动'
  if (type === 'ORDER') return '订单提醒'
  if (type === 'WANTED') return '求购报价'
  return '系统消息'
}

function typeTagType(type) {
  if (type === 'ORDER') return 'success'
  if (type === 'WANTED') return 'primary'
  return 'warning'
}

function formatPrice(value) {
  return Number(value || 0).toFixed(2)
}

function goUserProfile(targetId) {
  if (!targetId) return
  router.push(`/user/${targetId}`)
}

async function loadPendingItem() {
  if (!pendingItemId.value) {
    pendingItem.value = null
    return
  }
  try {
    pendingItem.value = await getItemDetail(pendingItemId.value)
  } catch {
    pendingItem.value = null
  }
}

async function loadNotifications() {
  loading.value = true
  try {
    const data = await pageNotifications({ page: 1, size: 100 })
    allNotifications.value = data.records || []
  } finally {
    loading.value = false
  }
}

async function handleMarkRead(item) {
  if (item.isRead === 1) return
  await markNotificationRead(item.id)
  item.isRead = 1
  await notificationStore.refreshUnreadCount()
}

async function handleMarkTabRead(tabName) {
  const unreadItems = allNotifications.value.filter(
    item => matchNoticeTab(item, tabName) && item.isRead === 0
  )
  if (unreadItems.length === 0) return

  markingAll.value = true
  try {
    await Promise.all(unreadItems.map(item => markNotificationRead(item.id)))
    unreadItems.forEach(item => {
      item.isRead = 1
    })
    ElMessage.success('已将该分类未读消息全部标为已读')
    await notificationStore.refreshUnreadCount()
  } finally {
    markingAll.value = false
  }
}

async function handleItemClick(item) {
  if (item.isRead === 0) {
    try {
      await handleMarkRead(item)
    } catch {
      // 忽略单条标已读异常，继续跳转
    }
  }
  if (item.type === 'COMMENT' && item.bizId) {
    router.push(`/market/item/${item.bizId}`)
  } else if (item.type === 'ORDER' && item.bizId) {
    router.push(`/profile/orders?orderNo=${item.bizId}`)
  } else if (item.type === 'WANTED' && item.bizId) {
    router.push(`/wanted/${item.bizId}`)
  }
}

async function scrollChatToBottom() {
  await nextTick()
  if (chatScrollRef.value) {
    chatScrollRef.value.scrollTop = chatScrollRef.value.scrollHeight
  }
}

async function loadConversations() {
  convLoading.value = true
  try {
    conversations.value = (await listConversations()) || []
    if (!activePeerId.value && conversations.value.length > 0) {
      await selectConversation(conversations.value[0].peerUserId)
    }
  } finally {
    convLoading.value = false
  }
}

async function loadChat(peerUserId) {
  if (!peerUserId) return
  chatLoading.value = true
  try {
    chatData.value = await getChatWithUser(peerUserId)
    const targetConv = conversations.value.find(c => c.peerUserId === peerUserId)
    if (targetConv) {
      targetConv.unreadCount = 0
    }
    await notificationStore.refreshUnreadCount()
    await scrollChatToBottom()
  } finally {
    chatLoading.value = false
  }
}

async function selectConversation(peerUserId) {
  if (activePeerId.value !== peerUserId) {
    pendingItemId.value = undefined
    pendingItem.value = null
  }
  activePeerId.value = peerUserId
  await loadChat(peerUserId)
}

async function handleSendMessage() {
  if (!activePeerId.value || !draftContent.value.trim()) return
  sendingMsg.value = true
  try {
    await sendMessage({
      receiverId: activePeerId.value,
      content: draftContent.value.trim()
    })
    draftContent.value = ''
    await Promise.all([
      loadChat(activePeerId.value),
      loadConversations()
    ])
  } finally {
    sendingMsg.value = false
  }
}

function onTabChange(tabName) {
  query.page = 1
  if (tabName === 'messages') {
    loadConversations()
    if (activePeerId.value) {
      loadChat(activePeerId.value)
    }
  } else {
    loadNotifications()
  }
}

watch(
  () => [route.query.tab, route.query.peerId, route.query.itemId],
  ([tab, peerId, itemId]) => {
    if (tab === 'messages') {
      activeTab.value = 'messages'
      if (peerId) {
        activePeerId.value = Number(peerId)
        pendingItemId.value = itemId ? Number(itemId) : undefined
        loadPendingItem()
        loadChat(activePeerId.value)
      }
      loadConversations()
    } else if (tab === 'order' || tab === 'comment' || tab === 'wanted') {
      activeTab.value = tab
    }
  }
)

onMounted(async () => {
  notificationStore.refreshUnreadCount()
  await loadNotifications()
  if (activeTab.value === 'messages') {
    loadPendingItem()
    await loadConversations()
    if (activePeerId.value) {
      await loadChat(activePeerId.value)
    }
  }
})
</script>

<style scoped>
.messages-wrapper {
  padding: 16px 20px;
}

.notification-page {
  border-radius: 10px;
}

.tab-label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.tab-badge {
  display: inline-flex;
  align-items: center;
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 14px;
}

.toolbar-title {
  font-size: 14px;
  font-weight: 600;
  color: #606266;
}

.notice-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-height: 160px;
}

.notice-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 14px 16px;
  border-radius: 8px;
  border: 1px solid #ebeef5;
  background: #fff;
  cursor: pointer;
  transition: border-color 0.2s, background-color 0.2s;
}

.notice-item:hover {
  border-color: #c6e2ff;
  background: #f9fbff;
}

.notice-item.unread {
  background: #f4f8ff;
  border-color: #d9ecff;
}

.notice-main {
  flex: 1;
  min-width: 0;
}

.notice-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.unread-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #f56c6c;
  flex-shrink: 0;
}

.notice-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.notice-content {
  font-size: 13px;
  color: #606266;
  line-height: 1.6;
}

.notice-time {
  margin-top: 6px;
  font-size: 12px;
  color: #909399;
}

.notice-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}

.pagination-wrapper {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

.chat-shell {
  display: flex;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  overflow: hidden;
  min-height: 520px;
  background: #fff;
}

.chat-sidebar {
  width: 260px;
  flex-shrink: 0;
  border-right: 1px solid #ebeef5;
  display: flex;
  flex-direction: column;
  background: #fafbfc;
}

.chat-sidebar-header {
  padding: 12px 14px;
  border-bottom: 1px solid #ebeef5;
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.conv-list {
  flex: 1;
  overflow-y: auto;
  max-height: 480px;
}

.conv-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 14px;
  cursor: pointer;
  border-bottom: 1px solid #f2f4f7;
  transition: background-color 0.2s;
}

.conv-item:hover {
  background: #f0f5ff;
}

.conv-item.active {
  background: #ecf5ff;
}

.conv-meta {
  flex: 1;
  min-width: 0;
}

.conv-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
}

.conv-name {
  font-size: 13px;
  font-weight: 600;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.conv-time {
  font-size: 11px;
  color: #909399;
  flex-shrink: 0;
}

.conv-preview {
  margin-top: 4px;
  font-size: 12px;
  color: #606266;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.chat-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.chat-empty {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
}

.chat-header {
  padding: 12px 16px;
  border-bottom: 1px solid #ebeef5;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.chat-peer {
  display: flex;
  align-items: center;
  gap: 10px;
}

.chat-peer-name {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.chat-messages {
  flex: 1;
  padding: 16px;
  overflow-y: auto;
  max-height: 330px;
  background: #f8fafc;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.chat-msg-row {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}

.chat-msg-row.mine {
  justify-content: flex-end;
}

.msg-avatar {
  flex-shrink: 0;
}

.msg-bubble-wrap {
  max-width: 70%;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}

.chat-msg-row.mine .msg-bubble-wrap {
  align-items: flex-end;
}

.pending-item-banner {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 16px;
  background: #f4f8ff;
  border-bottom: 1px solid #d9ecff;
  cursor: pointer;
  transition: background-color 0.2s;
}

.pending-item-banner:hover {
  background: #ebf3ff;
}

.item-card-cover {
  width: 44px;
  height: 44px;
  border-radius: 6px;
  flex-shrink: 0;
  background: #f5f7fa;
}

.item-card-cover-empty {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  color: #909399;
}

.item-card-info {
  flex: 1;
  min-width: 0;
}

.item-card-tag-row {
  display: flex;
  align-items: center;
  gap: 6px;
}

.item-card-title {
  font-size: 13px;
  font-weight: 600;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.item-card-price {
  margin-top: 2px;
  font-size: 13px;
  font-weight: 700;
  color: #f56c6c;
}

.item-card-link {
  flex-shrink: 0;
  font-size: 12px;
  color: #409eff;
}

.msg-item-ref {
  margin-bottom: 4px;
  padding: 3px 8px;
  border-radius: 4px;
  background: #ecf5ff;
  color: #409eff;
  font-size: 12px;
  cursor: pointer;
}

.msg-bubble {
  padding: 10px 14px;
  border-radius: 10px;
  background: #fff;
  border: 1px solid #ebeef5;
  color: #303133;
  font-size: 14px;
  line-height: 1.5;
  white-space: pre-wrap;
  word-break: break-word;
}

.chat-msg-row.mine .msg-bubble {
  background: #409eff;
  border-color: #409eff;
  color: #fff;
}

.msg-time {
  margin-top: 4px;
  font-size: 11px;
  color: #909399;
}

.chat-composer {
  padding: 12px 16px;
  border-top: 1px solid #ebeef5;
  background: #fff;
}

.send-limit-alert {
  margin-bottom: 10px;
}

.composer-footer {
  margin-top: 8px;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
}

.composer-tip {
  font-size: 12px;
  color: #909399;
  margin-right: auto;
}

.clickable-user {
  display: inline-flex;
  align-items: center;
  cursor: pointer;
}

.chat-peer.clickable-user:hover .chat-peer-name {
  color: #409eff;
}

@media (max-width: 768px) {
  .chat-shell {
    flex-direction: column;
  }

  .chat-sidebar {
    width: 100%;
    border-right: none;
    border-bottom: 1px solid #ebeef5;
    max-height: 200px;
  }
}
</style>
