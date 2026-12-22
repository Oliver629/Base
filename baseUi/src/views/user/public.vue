<template>
  <div class="public-user-page">
    <div class="breadcrumb">
      <el-button link type="primary" @click="router.back()">
        <el-icon><ArrowLeft /></el-icon>
        <span style="margin-left: 4px">返回上一页</span>
      </el-button>
    </div>

    <el-card v-loading="profileLoading" shadow="never" class="profile-hero-card">
      <el-empty v-if="!profileLoading && !profile" description="用户不存在或已注销" />

      <div v-else-if="profile" class="hero-content">
        <div class="hero-left">
          <el-avatar
            :size="72"
            :src="profile.avatar ? fileUrl(profile.avatar) : ''"
            icon="UserFilled"
            class="hero-avatar"
          />
          <div class="hero-info">
            <div class="hero-name-row">
              <h1 class="hero-name">{{ profile.nickname || '校园用户' }}</h1>
              <el-tag v-if="profile.campusVerified" type="success" size="small" effect="dark">
                安大邮箱认证
              </el-tag>
            </div>
            <div class="hero-join-time">加入时间：{{ (profile.createTime || '').slice(0, 10) || '-' }}</div>
            <div class="hero-rating-row">
              <template v-if="profile.sellerReviewCount > 0">
                <el-rate
                  :model-value="Number(profile.sellerAvgRating || 0)"
                  disabled
                  show-score
                  text-color="#ff9900"
                  score-template="{value} 分"
                  size="small"
                />
                <el-tag type="warning" effect="plain" size="small">
                  卖家好评率 {{ Number(profile.sellerGoodRate || 0).toFixed(1) }}%
                </el-tag>
              </template>
              <el-tag v-else type="info" effect="plain" size="small">
                暂无卖家评价
              </el-tag>
            </div>
          </div>
        </div>

        <div class="hero-right">
          <div class="hero-stats">
            <div class="stat-box">
              <div class="stat-num">{{ profile.onSaleItemCount ?? 0 }}</div>
              <div class="stat-label">在售闲置</div>
            </div>
            <div class="stat-box">
              <div class="stat-num">{{ profile.soldItemCount ?? 0 }}</div>
              <div class="stat-label">已售出</div>
            </div>
            <div class="stat-box">
              <div class="stat-num">{{ profile.sellerReviewCount ?? 0 }}</div>
              <div class="stat-label">收到评价</div>
            </div>
            <div class="stat-box">
              <div class="stat-num">{{ profile.buyerReviewCount ?? 0 }}</div>
              <div class="stat-label">发出评价</div>
            </div>
          </div>

          <el-tooltip v-if="!isSelf" content="向 TA 发送私信沟通" placement="top">
            <el-button type="primary" round @click="handleMessageUser">
              <el-icon><ChatDotRound /></el-icon>
              <span style="margin-left: 6px">私信 TA</span>
            </el-button>
          </el-tooltip>
        </div>
      </div>
    </el-card>

    <el-card v-if="profile" shadow="never" class="tabs-card">
      <el-tabs v-model="activeTab" @tab-change="onTabChange">
        <!-- Tab 1: TA 的在售闲置 -->
        <el-tab-pane :label="`TA 的在售闲置 (${profile.onSaleItemCount ?? 0})`" name="items">
          <el-empty v-if="!itemsLoading && itemsList.length === 0" description="TA 暂无在售的闲置商品" />
          <el-row v-loading="itemsLoading" :gutter="16" class="item-grid">
            <el-col v-for="item in itemsList" :key="item.id" :xs="24" :sm="12" :md="8" :lg="6">
              <el-card
                shadow="hover"
                :body-style="{ padding: '0' }"
                class="item-card"
                @click="router.push(`/market/item/${item.id}`)"
              >
                <el-image :src="fileUrl(item.coverImage)" fit="cover" class="cover">
                  <template #error><div class="image-placeholder">暂无图片</div></template>
                </el-image>
                <div class="item-body">
                  <div class="item-title">{{ item.title }}</div>
                  <div class="item-meta">
                    <el-tag size="small" type="info">{{ item.categoryName || '未分类' }}</el-tag>
                    <span v-if="item.conditionLevel">{{ item.conditionLevel }}</span>
                  </div>
                  <div class="item-price">
                    <b>¥{{ formatPrice(item.price) }}</b>
                    <span v-if="item.originalPrice" class="original-price">¥{{ formatPrice(item.originalPrice) }}</span>
                  </div>
                  <div class="item-footer">
                    <span>{{ item.location || '校内面交' }}</span>
                    <span>{{ item.viewCount || 0 }} 次浏览</span>
                  </div>
                </div>
              </el-card>
            </el-col>
          </el-row>
          <div v-if="itemsTotal > 0" class="pagination-wrapper">
            <el-pagination
              background
              layout="total, prev, pager, next"
              :total="itemsTotal"
              v-model:current-page="itemsQuery.page"
              v-model:page-size="itemsQuery.size"
              @current-change="loadItems"
            />
          </div>
        </el-tab-pane>

        <!-- Tab 2: 收到的评价（卖出评价） -->
        <el-tab-pane :label="`收到的评价 (${profile.sellerReviewCount ?? 0})`" name="sellerReviews">
          <el-empty v-if="!sellerReviewsLoading && sellerReviewsList.length === 0" description="暂无收到的评价" />
          <div v-loading="sellerReviewsLoading" class="review-list">
            <div v-for="rev in sellerReviewsList" :key="rev.id" class="review-item">
              <div class="review-top">
                <div class="review-user" @click="goUser(rev.reviewerId)">
                  <el-avatar
                    :size="30"
                    :src="rev.reviewerAvatar ? fileUrl(rev.reviewerAvatar) : ''"
                    icon="UserFilled"
                  />
                  <span class="review-nickname">{{ rev.reviewerNickname || '匿名同学' }}</span>
                  <el-rate :model-value="rev.rating" disabled size="small" />
                </div>
                <span class="review-time">{{ rev.createTime }}</span>
              </div>
              <div class="review-content">{{ rev.content }}</div>
              <div
                v-if="rev.itemId && rev.itemTitle"
                class="review-item-link"
                @click="router.push(`/market/item/${rev.itemId}`)"
              >
                交易商品：{{ rev.itemTitle }} →
              </div>
            </div>
          </div>
          <div v-if="sellerReviewsTotal > 0" class="pagination-wrapper">
            <el-pagination
              background
              layout="total, prev, pager, next"
              :total="sellerReviewsTotal"
              v-model:current-page="sellerReviewsQuery.page"
              v-model:page-size="sellerReviewsQuery.size"
              @current-change="loadSellerReviews"
            />
          </div>
        </el-tab-pane>

        <!-- Tab 3: 发出的评价（买到评价） -->
        <el-tab-pane :label="`发出的评价 (${profile.buyerReviewCount ?? 0})`" name="buyerReviews">
          <el-empty v-if="!buyerReviewsLoading && buyerReviewsList.length === 0" description="暂无发出的评价" />
          <div v-loading="buyerReviewsLoading" class="review-list">
            <div v-for="rev in buyerReviewsList" :key="rev.id" class="review-item">
              <div class="buyer-review-row">
                <el-image
                  v-if="rev.itemId"
                  :src="fileUrl(rev.itemCover)"
                  fit="cover"
                  class="buyer-item-cover"
                  @click="router.push(`/market/item/${rev.itemId}`)"
                >
                  <template #error><div class="cover-empty">无图</div></template>
                </el-image>
                <div class="buyer-review-body">
                  <div class="review-top">
                    <el-rate :model-value="rev.rating" disabled size="small" />
                    <span class="review-time">{{ rev.createTime }}</span>
                  </div>
                  <div class="review-content">{{ rev.content }}</div>
                  <div
                    v-if="rev.itemId && rev.itemTitle"
                    class="review-item-link"
                    @click="router.push(`/market/item/${rev.itemId}`)"
                  >
                    购买商品：{{ rev.itemTitle }} →
                  </div>
                </div>
              </div>
            </div>
          </div>
          <div v-if="buyerReviewsTotal > 0" class="pagination-wrapper">
            <el-pagination
              background
              layout="total, prev, pager, next"
              :total="buyerReviewsTotal"
              v-model:current-page="buyerReviewsQuery.page"
              v-model:page-size="buyerReviewsQuery.size"
              @current-change="loadBuyerReviews"
            />
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getUserPublicProfile } from '@/api/user'
import { pagePublicItems } from '@/api/item'
import { getBuyerReviews, getSellerReviewSummary } from '@/api/review'
import { fileUrl } from '@/api/file'
import { useUserStore } from '@/store/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const userId = computed(() => Number(route.params.id))
const isSelf = computed(() => !!userStore.userInfo?.id && userStore.userInfo.id === userId.value)

const profileLoading = ref(false)
const profile = ref(null)
const activeTab = ref('items')

const itemsLoading = ref(false)
const itemsList = ref([])
const itemsTotal = ref(0)
const itemsQuery = reactive({ page: 1, size: 12 })

const sellerReviewsLoading = ref(false)
const sellerReviewsList = ref([])
const sellerReviewsTotal = ref(0)
const sellerReviewsQuery = reactive({ page: 1, size: 10 })

const buyerReviewsLoading = ref(false)
const buyerReviewsList = ref([])
const buyerReviewsTotal = ref(0)
const buyerReviewsQuery = reactive({ page: 1, size: 10 })

function formatPrice(value) {
  return Number(value || 0).toFixed(2)
}

async function loadProfile() {
  if (!userId.value) return
  profileLoading.value = true
  try {
    profile.value = await getUserPublicProfile(userId.value)
  } finally {
    profileLoading.value = false
  }
}

async function loadItems() {
  if (!userId.value) return
  itemsLoading.value = true
  try {
    const data = await pagePublicItems({
      sellerId: userId.value,
      page: itemsQuery.page,
      size: itemsQuery.size
    })
    itemsList.value = data.records || []
    itemsTotal.value = data.total || 0
  } finally {
    itemsLoading.value = false
  }
}

async function loadSellerReviews() {
  if (!userId.value) return
  sellerReviewsLoading.value = true
  try {
    const res = await getSellerReviewSummary(userId.value, sellerReviewsQuery)
    sellerReviewsList.value = res?.reviews?.records || []
    sellerReviewsTotal.value = res?.reviews?.total || 0
  } finally {
    sellerReviewsLoading.value = false
  }
}

async function loadBuyerReviews() {
  if (!userId.value) return
  buyerReviewsLoading.value = true
  try {
    const data = await getBuyerReviews(userId.value, buyerReviewsQuery)
    buyerReviewsList.value = data.records || []
    buyerReviewsTotal.value = data.total || 0
  } finally {
    buyerReviewsLoading.value = false
  }
}

function onTabChange(tab) {
  if (tab === 'items') loadItems()
  else if (tab === 'sellerReviews') loadSellerReviews()
  else if (tab === 'buyerReviews') loadBuyerReviews()
}

function handleMessageUser() {
  if (!userStore.token) {
    ElMessage.info('请先登录后再发送私信')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  router.push({
    path: '/messages',
    query: { tab: 'messages', peerId: String(userId.value) }
  })
}

function goUser(targetId) {
  if (!targetId || targetId === userId.value) return
  router.push(`/user/${targetId}`)
}

async function initPage() {
  activeTab.value = 'items'
  itemsQuery.page = 1
  sellerReviewsQuery.page = 1
  buyerReviewsQuery.page = 1
  await loadProfile()
  if (profile.value) {
    await loadItems()
  }
}

watch(() => route.params.id, initPage)

onMounted(initPage)
</script>

<style scoped>
.public-user-page {
  padding: 12px 20px;
}

.breadcrumb {
  margin-bottom: 12px;
}

.profile-hero-card {
  border-radius: 10px;
  margin-bottom: 16px;
}

.hero-content {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 20px;
}

.hero-left {
  display: flex;
  align-items: center;
  gap: 18px;
}

.hero-avatar {
  background: #409eff;
  color: #fff;
  flex-shrink: 0;
}

.hero-info {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.hero-name-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.hero-name {
  margin: 0;
  font-size: 22px;
  color: #303133;
}

.hero-join-time {
  font-size: 13px;
  color: #909399;
}

.hero-rating-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.hero-right {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 24px;
}

.hero-stats {
  display: flex;
  gap: 20px;
}

.stat-box {
  text-align: center;
  padding: 4px 8px;
}

.stat-num {
  font-size: 20px;
  font-weight: 700;
  color: #303133;
}

.stat-label {
  margin-top: 2px;
  font-size: 12px;
  color: #909399;
}

.tabs-card {
  border-radius: 10px;
}

.item-grid {
  min-height: 180px;
}

.item-card {
  margin-bottom: 16px;
  cursor: pointer;
}

.cover {
  width: 100%;
  height: 170px;
  display: block;
}

.image-placeholder {
  height: 170px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #909399;
  background: #f5f7fa;
}

.item-body {
  padding: 12px 14px;
}

.item-title {
  height: 44px;
  line-height: 22px;
  overflow: hidden;
  font-weight: 600;
  color: #303133;
}

.item-meta {
  margin-top: 8px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #909399;
  font-size: 12px;
}

.item-price {
  margin-top: 10px;
  color: #f56c6c;
}

.item-price b {
  font-size: 20px;
}

.original-price {
  margin-left: 8px;
  color: #909399;
  font-size: 12px;
  text-decoration: line-through;
}

.item-footer {
  margin-top: 10px;
  display: flex;
  justify-content: space-between;
  color: #909399;
  font-size: 12px;
}

.review-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-height: 140px;
}

.review-item {
  padding-bottom: 14px;
  border-bottom: 1px solid #f0f2f5;
}

.review-item:last-child {
  border-bottom: none;
  padding-bottom: 0;
}

.review-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.review-user {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
}

.review-user:hover .review-nickname {
  color: #409eff;
}

.review-nickname {
  font-size: 13px;
  font-weight: 600;
  color: #303133;
  transition: color 0.2s;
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

.review-item-link {
  margin-top: 8px;
  font-size: 12px;
  color: #409eff;
  cursor: pointer;
  display: inline-block;
}

.review-item-link:hover {
  text-decoration: underline;
}

.buyer-review-row {
  display: flex;
  gap: 12px;
}

.buyer-item-cover {
  width: 64px;
  height: 64px;
  border-radius: 6px;
  flex-shrink: 0;
  cursor: pointer;
  background: #f5f7fa;
}

.cover-empty {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  color: #909399;
}

.buyer-review-body {
  flex: 1;
  min-width: 0;
}

.pagination-wrapper {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
