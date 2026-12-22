<template>
  <div class="detail-page">
    <div class="breadcrumb">
      <el-button link type="primary" @click="router.push('/market')">
        <el-icon><ArrowLeft /></el-icon>
        <span style="margin-left: 4px">返回闲置广场</span>
      </el-button>
    </div>

    <el-card v-loading="loading" shadow="never" class="detail-card">
      <el-empty v-if="!loading && !detail" description="商品不存在或已下架" />

      <template v-else-if="detail">
        <el-row :gutter="28">
          <el-col :xs="24" :md="11">
            <el-carousel height="380px" indicator-position="outside" class="gallery">
              <el-carousel-item v-for="(img, idx) in galleryImages" :key="idx">
                <el-image :src="fileUrl(img)" fit="cover" class="gallery-img">
                  <template #error>
                    <div class="image-placeholder">暂无商品图片</div>
                  </template>
                </el-image>
              </el-carousel-item>
            </el-carousel>
          </el-col>

          <el-col :xs="24" :md="13">
            <div class="tag-row">
              <el-tag type="info" plain>{{ detail.categoryName || '未分类' }}</el-tag>
              <el-tag v-if="detail.conditionLevel" plain>{{ detail.conditionLevel }}</el-tag>
            </div>

            <h1 class="title">{{ detail.title }}</h1>

            <div class="price-box">
              <div class="price-main">
                <span class="currency">¥</span>
                <span class="amount">{{ formatPrice(detail.price) }}</span>
                <span v-if="detail.originalPrice" class="original-price">
                  原价 ¥{{ formatPrice(detail.originalPrice) }}
                </span>
              </div>
            </div>

            <el-descriptions :column="2" border class="info-table">
              <el-descriptions-item label="卖家">
                {{ detail.sellerNickname || '校园用户' }}
              </el-descriptions-item>
              <el-descriptions-item label="交易/自提地点">
                {{ detail.location || '校内协商' }}
              </el-descriptions-item>
              <el-descriptions-item label="库存数量">{{ detail.stock }}</el-descriptions-item>
              <el-descriptions-item label="浏览热度">{{ detail.viewCount || 0 }} 次</el-descriptions-item>
            </el-descriptions>

            <div class="action-bar">
              <el-tooltip
                :content="detail.stock <= 0 || detail.status !== 1 ? '该商品暂不可下单' : '下单购买并支持支付宝付款'"
                placement="top"
              >
                <el-button
                  type="primary"
                  size="large"
                  :disabled="detail.stock <= 0 || detail.status !== 1"
                  @click="handleOrderClick"
                >
                  {{ detail.stock <= 0 || detail.status !== 1 ? '暂不可下单' : '立即购买' }}
                </el-button>
              </el-tooltip>
              <el-tooltip
                :content="favoriteState.favorited ? '点击取消收藏该商品' : '收藏该商品方便下次查看'"
                placement="top"
              >
                <el-button
                  size="large"
                  :type="favoriteState.favorited ? 'warning' : 'default'"
                  :plain="!favoriteState.favorited"
                  :loading="favoriting"
                  @click="handleFavoriteClick"
                >
                  <el-icon><component :is="favoriteState.favorited ? 'StarFilled' : 'Star'" /></el-icon>
                  <span style="margin-left: 6px">
                    {{ favoriteState.favorited ? '已收藏' : '收藏商品' }}
                    <template v-if="favoriteState.count > 0">({{ favoriteState.count }})</template>
                  </span>
                </el-button>
              </el-tooltip>
            </div>

            <!-- 卖家信用名片 -->
            <div class="seller-credit-card">
              <div class="seller-credit-left">
                <el-tooltip content="点击查看卖家主页" placement="top">
                  <div class="clickable-user" @click="goUserProfile(detail.sellerId)">
                    <el-avatar
                      :size="40"
                      :src="sellerSummary?.sellerAvatar ? fileUrl(sellerSummary.sellerAvatar) : ''"
                      icon="UserFilled"
                    />
                  </div>
                </el-tooltip>
                <div class="seller-credit-meta">
                  <div class="seller-credit-name">
                    <span class="clickable-name" @click="goUserProfile(detail.sellerId)">
                      {{ sellerSummary?.sellerNickname || detail.sellerNickname || '校园卖家' }}
                    </span>
                    <el-tag
                      v-if="sellerSummary && sellerSummary.totalCount > 0"
                      size="small"
                      type="success"
                      effect="plain"
                    >
                      好评率 {{ Number(sellerSummary.goodRate || 0).toFixed(1) }}%
                    </el-tag>
                    <el-tag v-else-if="sellerSummary" size="small" type="info" effect="plain">
                      暂无评价
                    </el-tag>
                  </div>
                  <div v-if="sellerSummary && sellerSummary.totalCount > 0" class="seller-credit-stats">
                    <el-rate
                      :model-value="Number(sellerSummary.avgRating || 0)"
                      disabled
                      show-score
                      text-color="#ff9900"
                      score-template="{value} 分"
                      size="small"
                    />
                    <span class="review-count-text">共 {{ sellerSummary.totalCount }} 条评价</span>
                  </div>
                </div>
              </div>
              <div class="seller-credit-actions">
                <el-tooltip content="与卖家一对一沟通商品细节" placement="top">
                  <el-button
                    type="primary"
                    plain
                    size="small"
                    @click="handleMessageSeller"
                  >
                    <el-icon><ChatDotRound /></el-icon>
                    <span style="margin-left: 4px">私信卖家</span>
                  </el-button>
                </el-tooltip>
              </div>
            </div>
          </el-col>
        </el-row>

        <el-divider />

        <div class="description-section">
          <h3>商品详情描述</h3>
          <p class="description-text">{{ detail.description || '卖家暂无详细描述。' }}</p>
        </div>
      </template>
    </el-card>

    <!-- 商品留言咨询区 -->
    <el-card v-if="detail" shadow="never" class="comment-card">
      <template #header>
        <div class="comment-header">
          <span class="comment-title">留言咨询</span>
          <span class="comment-total">共 {{ totalCommentCount }} 条</span>
        </div>
      </template>

      <!-- 发表一级留言 -->
      <div class="comment-editor">
        <template v-if="userStore.token">
          <el-input
            v-model="commentContent"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            placeholder="有什么想了解的？向卖家留言咨询吧（如成色细节、面交时间地点等）..."
          />
          <div class="editor-actions">
            <el-button
              type="primary"
              :loading="submittingComment"
              :disabled="!commentContent.trim()"
              @click="submitComment(0)"
            >
              发表留言
            </el-button>
          </div>
        </template>
        <div v-else class="guest-comment-tip">
          <span>登录后即可向卖家留言咨询</span>
          <el-button type="primary" size="small" @click="ensureLogin">立即登录</el-button>
        </div>
      </div>

      <el-divider />

      <!-- 留言列表 -->
      <div v-loading="commentsLoading" class="comment-list">
        <el-empty v-if="!commentsLoading && commentList.length === 0" description="暂无留言，快来抢沙发吧~" />

        <div v-for="comment in commentList" :key="comment.id" class="comment-item">
          <el-tooltip content="点击查看 TA 的主页" placement="top">
            <div class="clickable-user" @click="goUserProfile(comment.userId)">
              <el-avatar :size="36" :src="comment.userAvatar ? fileUrl(comment.userAvatar) : ''" icon="UserFilled" class="comment-avatar" />
            </div>
          </el-tooltip>
          <div class="comment-body">
            <div class="comment-meta">
              <span class="comment-author clickable-name" @click="goUserProfile(comment.userId)">
                {{ comment.userNickname || '校园用户' }}
              </span>
              <el-tag v-if="comment.isSeller" size="small" type="warning" effect="dark">卖家</el-tag>
              <span class="comment-time">{{ comment.createTime }}</span>
            </div>
            <div class="comment-content">{{ comment.content }}</div>
            <div class="comment-actions">
              <el-button link type="primary" size="small" @click="openReplyBox(comment)">
                回复
              </el-button>
              <el-button
                v-if="canDeleteComment(comment)"
                link
                type="danger"
                size="small"
                @click="handleDeleteComment(comment, true)"
              >
                删除
              </el-button>
            </div>

            <!-- 回复输入框 -->
            <div v-if="replyingCommentId === comment.id" class="reply-editor">
              <el-input
                v-model="replyContent"
                type="textarea"
                :rows="2"
                maxlength="500"
                show-word-limit
                :placeholder="`回复 ${comment.userNickname || '校园用户'}...`"
              />
              <div class="reply-editor-actions">
                <el-button size="small" @click="cancelReply">取消</el-button>
                <el-button
                  type="primary"
                  size="small"
                  :loading="submittingComment"
                  :disabled="!replyContent.trim()"
                  @click="submitComment(comment.id)"
                >
                  发送回复
                </el-button>
              </div>
            </div>

            <!-- 楼内回复列表 -->
            <div v-if="comment.replies && comment.replies.length > 0" class="reply-list">
              <div v-for="reply in comment.replies" :key="reply.id" class="reply-item">
                <el-tooltip content="点击查看 TA 的主页" placement="top">
                  <div class="clickable-user" @click="goUserProfile(reply.userId)">
                    <el-avatar :size="28" :src="reply.userAvatar ? fileUrl(reply.userAvatar) : ''" icon="UserFilled" class="comment-avatar" />
                  </div>
                </el-tooltip>
                <div class="comment-body">
                  <div class="comment-meta">
                    <span class="comment-author clickable-name" @click="goUserProfile(reply.userId)">
                      {{ reply.userNickname || '校园用户' }}
                    </span>
                    <el-tag v-if="reply.isSeller" size="small" type="warning" effect="dark">卖家</el-tag>
                    <span class="comment-time">{{ reply.createTime }}</span>
                  </div>
                  <div class="comment-content">{{ reply.content }}</div>
                  <div v-if="canDeleteComment(reply)" class="comment-actions">
                    <el-button
                      link
                      type="danger"
                      size="small"
                      @click="handleDeleteComment(reply, false)"
                    >
                      删除
                    </el-button>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </el-card>

    <!-- 创建订单弹窗 -->
    <el-dialog v-model="orderDialogVisible" title="确认购买信息" width="500px">
      <el-form v-if="detail" :model="orderForm" label-width="88px">
        <el-form-item label="商品名称">
          <b>{{ detail.title }}</b>
        </el-form-item>

        <el-form-item label="商品售价">
          <b class="cost-highlight">¥{{ formatPrice(detail.price) }}</b>
        </el-form-item>

        <el-form-item label="联系人" required>
          <el-input v-model="orderForm.contactName" placeholder="请输入联系人姓名" maxlength="32" />
        </el-form-item>

        <el-form-item label="联系电话" required>
          <el-input v-model="orderForm.contactPhone" placeholder="请输入手机号或联系方式" maxlength="20" />
        </el-form-item>

        <el-form-item label="交易备注">
          <el-input
            v-model="orderForm.remark"
            type="textarea"
            :rows="2"
            maxlength="200"
            show-word-limit
            placeholder="例如：今晚7点东区图书馆门口面交"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="orderDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submittingOrder" @click="submitCreateOrder">
          提交订单
        </el-button>
      </template>
    </el-dialog>

    <!-- 下单成功：支付引导弹窗 -->
    <el-dialog
      v-model="payGuideVisible"
      title="订单已创建，请完成支付"
      width="440px"
      :close-on-click-modal="false"
    >
      <div v-if="createdOrder" class="pay-guide-body">
        <el-alert
          type="success"
          :closable="false"
          show-icon
          :title="`订单号：${createdOrder.orderNo}`"
        />
        <div class="guide-info">
          <div>商品：{{ createdOrder.itemTitle }}</div>
          <div>
            应付金额：<b class="cost-highlight">¥{{ formatPrice(createdOrder.payAmount) }}</b>
          </div>
        </div>
        <div class="guide-actions">
          <el-button
            v-if="createdOrder.needPay"
            type="primary"
            :loading="paying"
            @click="handleGoAlipay"
          >
            前往支付宝收银台付款
          </el-button>
          <el-button @click="goMyOrders">查看我的订单</el-button>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getItemDetail } from '@/api/item'
import { fileUrl } from '@/api/file'
import { createOrder } from '@/api/order'
import { initiateAlipayPay, submitAlipayForm } from '@/api/pay'
import { getFavoriteStatus, toggleFavorite } from '@/api/favorite'
import { listItemComments, createComment, deleteComment } from '@/api/comment'
import { getSellerReviewSummary } from '@/api/review'
import { useUserStore } from '@/store/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const detail = ref(null)

const orderDialogVisible = ref(false)
const submittingOrder = ref(false)
const payGuideVisible = ref(false)
const paying = ref(false)
const createdOrder = ref(null)

const favoriting = ref(false)
const favoriteState = reactive({
  favorited: false,
  count: 0
})

const commentsLoading = ref(false)
const submittingComment = ref(false)
const commentList = ref([])
const commentContent = ref('')
const replyingCommentId = ref(null)
const replyContent = ref('')

const totalCommentCount = computed(() =>
  commentList.value.reduce((sum, item) => sum + 1 + (item.replies?.length || 0), 0)
)

const sellerSummary = ref(null)

const orderForm = reactive({
  contactName: '',
  contactPhone: '',
  remark: ''
})

const galleryImages = computed(() => {
  if (!detail.value) return []
  if (detail.value.images && detail.value.images.length > 0) {
    return detail.value.images
  }
  return [detail.value.coverImage]
})

function formatPrice(value) {
  return Number(value || 0).toFixed(2)
}

function ensureLogin() {
  if (!userStore.token) {
    ElMessage.info('请先登录后再操作')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return false
  }
  return true
}

function handleOrderClick() {
  if (!ensureLogin()) return
  if (userStore.userInfo?.id && detail.value?.sellerId === userStore.userInfo.id) {
    ElMessage.warning('不能购买自己发布的商品')
    return
  }
  orderForm.contactName = userStore.userInfo?.nickname || userStore.userInfo?.username || ''
  orderForm.contactPhone = userStore.userInfo?.phone || ''
  orderForm.remark = ''
  orderDialogVisible.value = true
}

async function submitCreateOrder() {
  if (!detail.value) return
  if (!orderForm.contactName.trim()) {
    ElMessage.warning('请填写联系人姓名')
    return
  }
  if (!orderForm.contactPhone.trim()) {
    ElMessage.warning('请填写联系电话')
    return
  }

  submittingOrder.value = true
  try {
    createdOrder.value = await createOrder({
      itemId: detail.value.id,
      contactName: orderForm.contactName.trim(),
      contactPhone: orderForm.contactPhone.trim(),
      remark: orderForm.remark.trim()
    })
    orderDialogVisible.value = false
    payGuideVisible.value = true
    ElMessage.success('下单成功，请在 15 分钟内完成支付')
  } finally {
    submittingOrder.value = false
  }
}

async function handleGoAlipay() {
  if (!createdOrder.value?.orderNo) return
  paying.value = true
  try {
    const res = await initiateAlipayPay(createdOrder.value.orderNo, 'PAGE')
    submitAlipayForm(res.formHtml)
  } finally {
    paying.value = false
  }
}

function goMyOrders() {
  payGuideVisible.value = false
  router.push(`/profile/orders?orderNo=${createdOrder.value?.orderNo || ''}`)
}

async function handleFavoriteClick() {
  if (!ensureLogin() || !detail.value) return
  favoriting.value = true
  try {
    const res = await toggleFavorite(detail.value.id)
    favoriteState.favorited = !!res.favorited
    favoriteState.count = res.count ?? 0
    ElMessage.success(favoriteState.favorited ? '已加入收藏' : '已取消收藏')
  } finally {
    favoriting.value = false
  }
}

async function loadFavorite() {
  try {
    const res = await getFavoriteStatus(route.params.id)
    favoriteState.favorited = !!res?.favorited
    favoriteState.count = res?.count ?? 0
  } catch {
    // 忽略收藏状态加载异常，避免阻塞商品详情主流程
  }
}

async function loadComments() {
  commentsLoading.value = true
  try {
    commentList.value = (await listItemComments(route.params.id)) || []
  } finally {
    commentsLoading.value = false
  }
}

function openReplyBox(comment) {
  if (!ensureLogin()) return
  replyingCommentId.value = comment.id
  replyContent.value = ''
}

function cancelReply() {
  replyingCommentId.value = null
  replyContent.value = ''
}

async function submitComment(parentId) {
  if (!ensureLogin() || !detail.value) return
  const text = (parentId ? replyContent.value : commentContent.value).trim()
  if (!text) {
    ElMessage.warning('请输入留言内容')
    return
  }
  submittingComment.value = true
  try {
    await createComment({
      itemId: detail.value.id,
      parentId,
      content: text
    })
    ElMessage.success(parentId ? '回复成功' : '留言成功')
    if (parentId) {
      cancelReply()
    } else {
      commentContent.value = ''
    }
    await loadComments()
  } finally {
    submittingComment.value = false
  }
}

function canDeleteComment(comment) {
  if (!userStore.token || !userStore.userInfo) return false
  const currentUserId = userStore.userInfo.id
  const isAdmin = (userStore.roles || []).includes('ADMIN')
  return (
    currentUserId === comment.userId ||
    currentUserId === detail.value?.sellerId ||
    isAdmin
  )
}

async function handleDeleteComment(comment, isTopLevel) {
  const tip = isTopLevel
    ? '确定要删除这条留言吗？删除一级留言将同时删除其楼内回复。'
    : '确定要删除这条回复吗？'
  await ElMessageBox.confirm(tip, '删除确认', { type: 'warning' })
  await deleteComment(comment.id)
  ElMessage.success('删除成功')
  await loadComments()
}

async function loadSellerSummary() {
  if (!detail.value?.sellerId) return
  try {
    const res = await getSellerReviewSummary(detail.value.sellerId, { page: 1, size: 1 })
    sellerSummary.value = res || null
  } catch {
    // 忽略卖家信用加载异常
  }
}

function goUserProfile(targetId) {
  if (!targetId) return
  router.push(`/user/${targetId}`)
}

function handleMessageSeller() {
  if (!ensureLogin() || !detail.value) return
  if (userStore.userInfo?.id && detail.value.sellerId === userStore.userInfo.id) {
    ElMessage.warning('不能给自己发送私信')
    return
  }
  router.push({
    path: '/messages',
    query: {
      tab: 'messages',
      peerId: String(detail.value.sellerId),
      itemId: String(detail.value.id)
    }
  })
}

onMounted(async () => {
  loading.value = true
  try {
    detail.value = await getItemDetail(route.params.id)
  } finally {
    loading.value = false
  }
  if (detail.value) {
    loadFavorite()
    loadComments()
    loadSellerSummary()
  }
})
</script>

<style scoped>
.detail-page {
  padding: 12px 20px;
}

.breadcrumb {
  margin-bottom: 12px;
}

.detail-card {
  border-radius: 10px;
}

.gallery {
  border-radius: 8px;
  overflow: hidden;
  background: #f5f7fa;
}

.gallery-img {
  width: 100%;
  height: 380px;
}

.image-placeholder {
  height: 380px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #909399;
  background: #f5f7fa;
}

.tag-row {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
}

.title {
  margin: 0 0 16px;
  font-size: 22px;
  line-height: 1.4;
  color: #303133;
}

.price-box {
  background: #fff5f5;
  border-radius: 8px;
  padding: 14px 18px;
  margin-bottom: 18px;
}

.price-main {
  color: #f56c6c;
  display: flex;
  align-items: baseline;
  gap: 4px;
}

.currency {
  font-size: 18px;
  font-weight: 700;
}

.amount {
  font-size: 32px;
  font-weight: 700;
}

.original-price {
  margin-left: 12px;
  color: #909399;
  font-size: 13px;
  text-decoration: line-through;
}

.info-table {
  margin-bottom: 22px;
}

.action-bar {
  display: flex;
  gap: 12px;
}

.description-section h3 {
  margin: 0 0 12px;
  font-size: 16px;
  color: #303133;
}

.description-text {
  margin: 0;
  white-space: pre-wrap;
  line-height: 1.8;
  color: #606266;
}

.cost-highlight {
  color: #f56c6c;
  font-size: 16px;
}

.pay-guide-body {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.guide-info {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 12px 14px;
  background: #f5f7fa;
  border-radius: 8px;
  color: #303133;
}

.guide-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  justify-content: flex-end;
}

.comment-card {
  margin-top: 16px;
  border-radius: 10px;
}

.comment-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.comment-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.comment-total {
  font-size: 13px;
  color: #909399;
}

.editor-actions {
  margin-top: 10px;
  display: flex;
  justify-content: flex-end;
}

.guest-comment-tip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px;
  background: #f5f7fa;
  border-radius: 8px;
  color: #606266;
  font-size: 14px;
}

.comment-list {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.comment-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding-bottom: 16px;
  border-bottom: 1px solid #f0f2f5;
}

.comment-item:last-child {
  padding-bottom: 0;
  border-bottom: none;
}

.comment-avatar {
  flex-shrink: 0;
}

.comment-body {
  flex: 1;
  min-width: 0;
}

.comment-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 6px;
}

.comment-author {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.comment-time {
  font-size: 12px;
  color: #909399;
}

.comment-content {
  font-size: 14px;
  line-height: 1.6;
  color: #303133;
  white-space: pre-wrap;
  word-break: break-word;
}

.comment-actions {
  margin-top: 6px;
  display: flex;
  align-items: center;
  gap: 12px;
}

.reply-editor {
  margin-top: 10px;
  padding: 12px;
  background: #f8f9fb;
  border-radius: 8px;
}

.reply-editor-actions {
  margin-top: 8px;
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.reply-list {
  margin-top: 12px;
  padding: 12px 14px;
  background: #f8f9fb;
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.reply-item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}

.seller-credit-card {
  margin-top: 18px;
  padding: 12px 14px;
  border-radius: 8px;
  background: #f8fafc;
  border: 1px solid #ebeef5;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
}

.seller-credit-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.seller-credit-meta {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.seller-credit-name {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.seller-credit-stats {
  display: flex;
  align-items: center;
  gap: 10px;
}

.seller-credit-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.review-count-text {
  font-size: 12px;
  color: #909399;
}

.seller-dialog-head {
  display: flex;
  gap: 20px;
  padding: 10px 14px;
  margin-bottom: 12px;
  background: #f5f7fa;
  border-radius: 8px;
  font-size: 13px;
  color: #606266;
}

.seller-review-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-height: 120px;
}

.seller-review-item {
  padding-bottom: 12px;
  border-bottom: 1px solid #f0f2f5;
}

.seller-review-item:last-child {
  border-bottom: none;
  padding-bottom: 0;
}

.seller-review-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.reviewer-info {
  display: flex;
  align-items: center;
  gap: 8px;
}

.reviewer-name {
  font-size: 13px;
  font-weight: 600;
  color: #303133;
}

.review-time {
  font-size: 12px;
  color: #909399;
}

.review-content {
  margin-top: 8px;
  font-size: 14px;
  line-height: 1.6;
  color: #303133;
}

.review-item-title {
  margin-top: 6px;
  font-size: 12px;
  color: #909399;
}

.seller-review-pager {
  margin-top: 14px;
  display: flex;
  justify-content: flex-end;
}

.clickable-user {
  display: inline-flex;
  cursor: pointer;
}

.clickable-name {
  cursor: pointer;
  transition: color 0.2s;
}

.clickable-name:hover {
  color: #409eff;
}
</style>
