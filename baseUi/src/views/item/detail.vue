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
              <el-tag :type="detail.tradeType === 1 ? 'warning' : 'success'" effect="dark">
                {{ detail.tradeType === 1 ? '二手售卖' : '闲置租赁' }}
              </el-tag>
              <el-tag type="info" plain>{{ detail.categoryName || '未分类' }}</el-tag>
              <el-tag v-if="detail.conditionLevel" plain>{{ detail.conditionLevel }}</el-tag>
            </div>

            <h1 class="title">{{ detail.title }}</h1>

            <div class="price-box">
              <div class="price-main">
                <span class="currency">¥</span>
                <span class="amount">{{ formatPrice(detail.price) }}</span>
                <span v-if="detail.tradeType === 2" class="unit">/ 天</span>
                <span v-if="detail.originalPrice" class="original-price">
                  原价 ¥{{ formatPrice(detail.originalPrice) }}
                </span>
              </div>
              <div v-if="detail.tradeType === 2" class="deposit-tip">
                需押金：<b>¥{{ formatPrice(detail.deposit) }}</b>（归还验货后退还）
              </div>
            </div>

            <el-descriptions :column="2" border class="info-table">
              <el-descriptions-item label="卖家/出租方">
                {{ detail.sellerNickname || '校园用户' }}
              </el-descriptions-item>
              <el-descriptions-item label="交易/自提地点">
                {{ detail.location || '校内协商' }}
              </el-descriptions-item>
              <el-descriptions-item label="库存数量">{{ detail.stock }}</el-descriptions-item>
              <el-descriptions-item label="浏览热度">{{ detail.viewCount || 0 }} 次</el-descriptions-item>
            </el-descriptions>

            <div class="action-bar">
              <el-button type="primary" size="large" @click="handleOrderClick">
                {{ detail.tradeType === 1 ? '立即购买' : '立即预约租赁' }}
              </el-button>
              <el-button size="large" plain @click="handleFavoriteClick">收藏商品</el-button>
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
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getItemDetail } from '@/api/item'
import { fileUrl } from '@/api/file'
import { useUserStore } from '@/store/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const detail = ref(null)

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
  ElMessage.info('订单与租赁下单功能即将接入，下一步马上开发！')
}

function handleFavoriteClick() {
  if (!ensureLogin()) return
  ElMessage.info('商品收藏功能即将接入！')
}

onMounted(async () => {
  loading.value = true
  try {
    detail.value = await getItemDetail(route.params.id)
  } finally {
    loading.value = false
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

.unit {
  font-size: 14px;
}

.original-price {
  margin-left: 12px;
  color: #909399;
  font-size: 13px;
  text-decoration: line-through;
}

.deposit-tip {
  margin-top: 6px;
  font-size: 13px;
  color: #606266;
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
</style>
