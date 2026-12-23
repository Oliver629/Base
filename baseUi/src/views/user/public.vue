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
              <div class="credit-pill">
                <span class="credit-role">卖家信用：</span>
                <template v-if="sellerCreditCount > 0">
                  <el-rate
                    :model-value="Number(profile.sellerAvgRating || 0)"
                    disabled
                    show-score
                    text-color="#ff9900"
                    score-template="{value} 分"
                    size="small"
                  />
                  <el-tag type="warning" effect="plain" size="small">
                    好评率 {{ sellerGoodRateDisplay }}%
                  </el-tag>
                </template>
                <el-tag v-else type="info" effect="plain" size="small">暂无评价</el-tag>
              </div>

              <div class="credit-pill">
                <span class="credit-role">买家信用：</span>
                <template v-if="buyerCreditCount > 0">
                  <el-rate
                    :model-value="Number(profile.buyerAvgRating || 0)"
                    disabled
                    show-score
                    text-color="#ff9900"
                    score-template="{value} 分"
                    size="small"
                  />
                  <el-tag type="success" effect="plain" size="small">
                    好评率 {{ buyerGoodRateDisplay }}%
                  </el-tag>
                </template>
                <el-tag v-else type="info" effect="plain" size="small">暂无评价</el-tag>
              </div>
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
              <div class="stat-num">{{ displayWantedCount }}</div>
              <div class="stat-label">求购中</div>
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

          <div v-else class="self-preview-box">
            <el-tag type="info" effect="plain">当前正在以他人视角预览你的公开主页</el-tag>
            <el-button type="primary" plain size="small" @click="router.push('/profile/settings')">
              返回编辑资料
            </el-button>
          </div>
        </div>
      </div>
    </el-card>

    <el-card v-if="profile" shadow="never" class="tabs-card">
      <el-tabs v-model="activeTab" @tab-change="onTabChange">
        <!-- Tab 1: TA 的在售闲置 -->
        <el-tab-pane :label="`TA 的在售闲置 (${profile.onSaleItemCount ?? 0})`" name="items">
          <div class="tab-toolbar">
            <el-input
              v-model="itemsQuery.keyword"
              placeholder="搜索 TA 发布的闲置商品"
              clearable
              style="width: 220px"
              @keyup.enter="searchItems"
            />
            <el-select
              v-model="itemsQuery.categoryId"
              placeholder="全部分类"
              clearable
              style="width: 140px"
              @change="searchItems"
            >
              <el-option v-for="cat in categories" :key="cat.id" :label="cat.name" :value="cat.id" />
            </el-select>
            <el-select
              v-model="itemsQuery.sortBy"
              placeholder="排序方式"
              clearable
              style="width: 140px"
              @change="searchItems"
            >
              <el-option label="最新发布" value="latest" />
              <el-option label="价格从低到高" value="price_asc" />
              <el-option label="价格从高到低" value="price_desc" />
              <el-option label="浏览最多" value="views" />
            </el-select>
            <el-button type="primary" @click="searchItems">搜索</el-button>
            <el-button @click="resetItemsSearch">重置</el-button>
          </div>

          <el-empty v-if="!itemsLoading && itemsList.length === 0" description="暂无符合条件的在售商品" />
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

        <!-- Tab 2: TA 的求购 -->
        <el-tab-pane :label="`TA 的求购 (${displayWantedCount})`" name="wanted">
          <div class="tab-toolbar">
            <el-input
              v-model="wantedQuery.keyword"
              placeholder="搜索 TA 的求购帖"
              clearable
              style="width: 240px"
              @keyup.enter="searchWanted"
            />
            <el-button type="primary" @click="searchWanted">搜索</el-button>
            <el-button @click="resetWantedSearch">重置</el-button>
          </div>

          <el-empty v-if="!wantedLoading && wantedList.length === 0" description="TA 暂无求购中的帖子" />
          <el-row v-loading="wantedLoading" :gutter="16" class="item-grid">
            <el-col v-for="w in wantedList" :key="w.id" :xs="24" :sm="12" :lg="8">
              <el-card
                shadow="hover"
                class="wanted-card"
                @click="router.push(`/wanted/${w.id}`)"
              >
                <div class="wanted-card-top">
                  <el-tag size="small" type="info">{{ w.categoryName || '未分类' }}</el-tag>
                  <span class="wanted-price">{{ formatExpectedPrice(w.expectedPrice) }}</span>
                </div>
                <div class="wanted-card-title">{{ w.title }}</div>
                <div class="wanted-card-desc">{{ w.description || '暂无详细要求' }}</div>
                <div class="wanted-card-footer">
                  <span>{{ w.location || '校内面交' }}</span>
                  <span>{{ w.offerCount || 0 }} 人报价 · {{ w.viewCount || 0 }} 浏览</span>
                </div>
              </el-card>
            </el-col>
          </el-row>
          <div v-if="wantedTotal > 0" class="pagination-wrapper">
            <el-pagination
              background
              layout="total, prev, pager, next"
              :total="wantedTotal"
              v-model:current-page="wantedQuery.page"
              v-model:page-size="wantedQuery.size"
              @current-change="loadWanted"
            />
          </div>
        </el-tab-pane>

        <!-- Tab 3: 卖家信用评价 -->
        <el-tab-pane :label="`卖家信用评价 (${sellerCreditCount})`" name="sellerReviews">
          <div v-if="sellerReviewsList.length > 0" class="review-summary-bar">
            <el-radio-group v-model="sellerReviewLevelFilter" size="small" @change="sellerReviewsQuery.page = 1">
              <el-radio-button value="all">全部 ({{ sellerBreakdown.total }})</el-radio-button>
              <el-radio-button value="good">好评 4-5星 ({{ sellerBreakdown.good }})</el-radio-button>
              <el-radio-button value="neutral">中评 3星 ({{ sellerBreakdown.neutral }})</el-radio-button>
              <el-radio-button value="bad">差评 1-2星 ({{ sellerBreakdown.bad }})</el-radio-button>
            </el-radio-group>
            <span class="summary-rate-tip">卖家好评率：<b>{{ sellerGoodRateDisplay }}%</b></span>
          </div>

          <el-empty v-if="!sellerReviewsLoading && pagedSellerReviews.length === 0" description="暂无卖家信用评价" />
          <div v-loading="sellerReviewsLoading" class="review-list">
            <div v-for="rev in pagedSellerReviews" :key="rev.id" class="review-item">
              <div class="review-top">
                <div class="review-user" @click="goUser(rev.reviewerId)">
                  <el-avatar
                    :size="30"
                    :src="rev.reviewerAvatar ? fileUrl(rev.reviewerAvatar) : ''"
                    icon="UserFilled"
                  />
                  <span class="review-nickname">{{ rev.reviewerNickname || '匿名同学' }}</span>
                  <el-rate :model-value="rev.rating" disabled size="small" />
                  <el-tag :type="getRatingLevel(rev.rating).type" size="small" effect="plain">
                    {{ getRatingLevel(rev.rating).label }}
                  </el-tag>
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
          <div v-if="filteredSellerReviews.length > 0" class="pagination-wrapper">
            <el-pagination
              background
              layout="total, prev, pager, next"
              :total="filteredSellerReviews.length"
              v-model:current-page="sellerReviewsQuery.page"
              v-model:page-size="sellerReviewsQuery.size"
            />
          </div>
        </el-tab-pane>

        <!-- Tab 4: 买家信用评价（卖家对 TA 的评价） -->
        <el-tab-pane :label="`买家信用评价 (${buyerCreditCount})`" name="buyerReceivedReviews">
          <div v-if="buyerReceivedList.length > 0" class="review-summary-bar">
            <el-radio-group v-model="buyerReviewLevelFilter" size="small" @change="buyerReceivedQuery.page = 1">
              <el-radio-button value="all">全部 ({{ buyerBreakdown.total }})</el-radio-button>
              <el-radio-button value="good">好评 4-5星 ({{ buyerBreakdown.good }})</el-radio-button>
              <el-radio-button value="neutral">中评 3星 ({{ buyerBreakdown.neutral }})</el-radio-button>
              <el-radio-button value="bad">差评 1-2星 ({{ buyerBreakdown.bad }})</el-radio-button>
            </el-radio-group>
            <span class="summary-rate-tip">买家好评率：<b>{{ buyerGoodRateDisplay }}%</b></span>
          </div>

          <el-empty v-if="!buyerReceivedLoading && pagedBuyerReceivedReviews.length === 0" description="暂无买家信用评价" />
          <div v-loading="buyerReceivedLoading" class="review-list">
            <div v-for="rev in pagedBuyerReceivedReviews" :key="rev.id" class="review-item">
              <div class="review-top">
                <div class="review-user" @click="goUser(rev.reviewerId)">
                  <el-avatar
                    :size="30"
                    :src="rev.reviewerAvatar ? fileUrl(rev.reviewerAvatar) : ''"
                    icon="UserFilled"
                  />
                  <span class="review-nickname">{{ rev.reviewerNickname || '卖家' }}</span>
                  <el-rate :model-value="rev.rating" disabled size="small" />
                  <el-tag :type="getRatingLevel(rev.rating).type" size="small" effect="plain">
                    {{ getRatingLevel(rev.rating).label }}
                  </el-tag>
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
          <div v-if="filteredBuyerReceivedReviews.length > 0" class="pagination-wrapper">
            <el-pagination
              background
              layout="total, prev, pager, next"
              :total="filteredBuyerReceivedReviews.length"
              v-model:current-page="buyerReceivedQuery.page"
              v-model:page-size="buyerReceivedQuery.size"
            />
          </div>
        </el-tab-pane>

        <!-- Tab 5: 他发出的评价（买到评价） -->
        <el-tab-pane :label="`他发出的评价 (${profile.buyerReviewCount ?? 0})`" name="buyerReviews">
          <el-empty v-if="!buyerReviewsLoading && buyerReviewsList.length === 0" description="暂无他发出的评价" />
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
                    <div class="review-rate-row">
                      <el-rate :model-value="rev.rating" disabled size="small" />
                      <el-tag :type="getRatingLevel(rev.rating).type" size="small" effect="plain">
                        {{ getRatingLevel(rev.rating).label }}
                      </el-tag>
                    </div>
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
import { pageWanted } from '@/api/wanted'
import { listEnabledCategories } from '@/api/category'
import { getBuyerReceivedReviews, getBuyerReviews, getSellerReviewSummary } from '@/api/review'
import { fileUrl } from '@/api/file'
import { formatExpectedPrice } from '@/utils/wanted'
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
const categories = ref([])
const itemsQuery = reactive({
  page: 1,
  size: 12,
  keyword: '',
  categoryId: undefined,
  sortBy: undefined
})

const wantedLoading = ref(false)
const wantedList = ref([])
const wantedTotal = ref(0)
const wantedQuery = reactive({
  page: 1,
  size: 12,
  keyword: ''
})

const displayWantedCount = computed(() => {
  const backendCount = Number(profile.value?.wantedCount ?? 0)
  return wantedQuery.keyword.trim() ? backendCount : Math.max(backendCount, wantedTotal.value)
})

const sellerReviewsLoading = ref(false)
const sellerReviewsList = ref([])
const sellerReviewsTotal = ref(0)
const sellerReviewLevelFilter = ref('all')
const sellerReviewsQuery = reactive({ page: 1, size: 10 })

const buyerReviewsLoading = ref(false)
const buyerReviewsList = ref([])
const buyerReviewsTotal = ref(0)
const buyerReviewsQuery = reactive({ page: 1, size: 10 })

const buyerReceivedLoading = ref(false)
const buyerReceivedList = ref([])
const buyerReceivedTotal = ref(0)
const buyerReviewLevelFilter = ref('all')
const buyerReceivedQuery = reactive({ page: 1, size: 10 })

function getRatingLevel(rating) {
  const r = Number(rating || 0)
  if (r >= 4) return { label: '好评', type: 'success' }
  if (r === 3) return { label: '中评', type: 'warning' }
  return { label: '差评', type: 'danger' }
}

function matchRatingLevel(rating, level) {
  if (level === 'all') return true
  const r = Number(rating || 0)
  if (level === 'good') return r >= 4
  if (level === 'neutral') return r === 3
  return r <= 2
}

function computeBreakdown(list) {
  const total = list.length
  const good = list.filter(r => Number(r.rating) >= 4).length
  const neutral = list.filter(r => Number(r.rating) === 3).length
  const bad = list.filter(r => Number(r.rating) <= 2).length
  return { total, good, neutral, bad }
}

const sellerBreakdown = computed(() => computeBreakdown(sellerReviewsList.value))
const buyerBreakdown = computed(() => computeBreakdown(buyerReceivedList.value))

const sellerCreditCount = computed(() =>
  Math.max(Number(profile.value?.sellerReviewCount ?? 0), sellerReviewsTotal.value)
)
const buyerCreditCount = computed(() =>
  Math.max(Number(profile.value?.buyerReceivedReviewCount ?? 0), buyerReceivedTotal.value)
)

const sellerGoodRateDisplay = computed(() => {
  if (sellerBreakdown.value.total > 0) {
    return ((sellerBreakdown.value.good / sellerBreakdown.value.total) * 100).toFixed(1)
  }
  return Number(profile.value?.sellerGoodRate || 0).toFixed(1)
})

const buyerGoodRateDisplay = computed(() => {
  if (buyerBreakdown.value.total > 0) {
    return ((buyerBreakdown.value.good / buyerBreakdown.value.total) * 100).toFixed(1)
  }
  return Number(profile.value?.buyerGoodRate || 0).toFixed(1)
})

const filteredSellerReviews = computed(() =>
  sellerReviewsList.value.filter(r => matchRatingLevel(r.rating, sellerReviewLevelFilter.value))
)
const pagedSellerReviews = computed(() => {
  const start = (sellerReviewsQuery.page - 1) * sellerReviewsQuery.size
  return filteredSellerReviews.value.slice(start, start + sellerReviewsQuery.size)
})

const filteredBuyerReceivedReviews = computed(() =>
  buyerReceivedList.value.filter(r => matchRatingLevel(r.rating, buyerReviewLevelFilter.value))
)
const pagedBuyerReceivedReviews = computed(() => {
  const start = (buyerReceivedQuery.page - 1) * buyerReceivedQuery.size
  return filteredBuyerReceivedReviews.value.slice(start, start + buyerReceivedQuery.size)
})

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
      size: itemsQuery.size,
      keyword: itemsQuery.keyword.trim() || undefined,
      categoryId: itemsQuery.categoryId,
      sortBy: itemsQuery.sortBy
    })
    itemsList.value = data.records || []
    itemsTotal.value = data.total || 0
  } finally {
    itemsLoading.value = false
  }
}

function searchItems() {
  itemsQuery.page = 1
  loadItems()
}

function resetItemsSearch() {
  itemsQuery.keyword = ''
  itemsQuery.categoryId = undefined
  itemsQuery.sortBy = undefined
  searchItems()
}

async function loadWanted() {
  if (!userId.value) return
  wantedLoading.value = true
  try {
    const data = await pageWanted({
      buyerId: userId.value,
      page: wantedQuery.page,
      size: wantedQuery.size,
      keyword: wantedQuery.keyword.trim() || undefined
    })
    wantedList.value = data.records || []
    wantedTotal.value = data.total || 0
  } finally {
    wantedLoading.value = false
  }
}

function searchWanted() {
  wantedQuery.page = 1
  loadWanted()
}

function resetWantedSearch() {
  wantedQuery.keyword = ''
  searchWanted()
}

async function loadSellerReviews() {
  if (!userId.value) return
  sellerReviewsLoading.value = true
  try {
    const res = await getSellerReviewSummary(userId.value, { page: 1, size: 100 })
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

async function loadBuyerReceivedReviews() {
  if (!userId.value) return
  buyerReceivedLoading.value = true
  try {
    const res = await getBuyerReceivedReviews(userId.value, { page: 1, size: 100 })
    buyerReceivedList.value = res?.reviews?.records || []
    buyerReceivedTotal.value = res?.reviews?.total || 0
  } finally {
    buyerReceivedLoading.value = false
  }
}

function onTabChange(tab) {
  if (tab === 'items') loadItems()
  else if (tab === 'wanted') loadWanted()
  else if (tab === 'sellerReviews') loadSellerReviews()
  else if (tab === 'buyerReceivedReviews') loadBuyerReceivedReviews()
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
  itemsQuery.keyword = ''
  itemsQuery.categoryId = undefined
  itemsQuery.sortBy = undefined
  wantedQuery.page = 1
  wantedQuery.keyword = ''
  sellerReviewsQuery.page = 1
  sellerReviewLevelFilter.value = 'all'
  buyerReceivedQuery.page = 1
  buyerReviewLevelFilter.value = 'all'
  buyerReviewsQuery.page = 1
  if (categories.value.length === 0) {
    categories.value = (await listEnabledCategories().catch(() => [])) || []
  }
  await loadProfile()
  if (profile.value) {
    await Promise.all([
      loadItems(),
      loadWanted(),
      loadSellerReviews(),
      loadBuyerReceivedReviews()
    ])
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
  flex-wrap: wrap;
  gap: 14px;
}

.credit-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.credit-role {
  font-size: 13px;
  font-weight: 600;
  color: #606266;
}

.review-summary-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 16px;
}

.summary-rate-tip {
  font-size: 13px;
  color: #606266;
}

.review-rate-row {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.hero-right {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 24px;
}

.self-preview-box {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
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

.tab-toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 16px;
}

.wanted-card {
  margin-bottom: 16px;
  cursor: pointer;
  border-radius: 8px;
}

.wanted-card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.wanted-price {
  font-size: 15px;
  font-weight: 700;
  color: #f56c6c;
}

.wanted-card-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.wanted-card-desc {
  margin-top: 6px;
  font-size: 13px;
  color: #606266;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 39px;
}

.wanted-card-footer {
  margin-top: 10px;
  padding-top: 8px;
  border-top: 1px solid #f0f2f5;
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #909399;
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
