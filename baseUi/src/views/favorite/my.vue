<template>
  <div class="favorites-page">
    <el-empty v-if="!loading && list.length === 0" description="暂无收藏的商品">
      <el-button type="primary" @click="router.push('/market')">去闲置广场逛逛</el-button>
    </el-empty>

    <el-row v-loading="loading" :gutter="16" class="item-grid">
      <el-col v-for="item in list" :key="item.id" :xs="24" :sm="12" :md="8">
        <el-card shadow="hover" :body-style="{ padding: '0' }" class="item-card" @click="openDetail(item.id)">
          <div class="cover-wrap">
            <el-image :src="fileUrl(item.coverImage)" fit="cover" class="cover">
              <template #error>
                <div class="image-placeholder">暂无图片</div>
              </template>
            </el-image>
            <el-tag
              v-if="item.status !== 1"
              :type="statusTagType(item.status)"
              effect="dark"
              size="small"
              class="status-badge"
            >
              {{ statusLabel(item.status) }}
            </el-tag>
          </div>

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
              <span class="location">{{ item.location || '校内协商' }}</span>
              <el-button
                link
                type="warning"
                size="small"
                :loading="removingId === item.id"
                @click.stop="handleCancelFavorite(item)"
              >
                <el-icon><StarFilled /></el-icon>
                <span style="margin-left: 4px">取消收藏</span>
              </el-button>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <div v-if="total > 0" class="pagination-wrapper">
      <el-pagination
        background
        layout="total, prev, pager, next"
        :total="total"
        v-model:current-page="query.page"
        v-model:page-size="query.size"
        @current-change="load"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { pageMyFavorites, toggleFavorite } from '@/api/favorite'
import { fileUrl } from '@/api/file'

const router = useRouter()
const loading = ref(false)
const removingId = ref(null)
const list = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 12 })

function formatPrice(value) {
  return Number(value || 0).toFixed(2)
}

function statusLabel(status) {
  const map = { 0: '已下架', 1: '上架中', 2: '交易中', 3: '已售出' }
  return map[status] || '不可购买'
}

function statusTagType(status) {
  const map = { 0: 'info', 2: 'warning', 3: 'danger' }
  return map[status] || 'info'
}

async function load() {
  loading.value = true
  try {
    const data = await pageMyFavorites(query)
    list.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

async function handleCancelFavorite(item) {
  removingId.value = item.id
  try {
    await toggleFavorite(item.id)
    ElMessage.success('已取消收藏')
    if (list.value.length === 1 && query.page > 1) {
      query.page -= 1
    }
    await load()
  } finally {
    removingId.value = null
  }
}

function openDetail(id) {
  router.push(`/market/item/${id}`)
}

onMounted(load)
</script>

<style scoped>
.favorites-page {
  min-height: 240px;
}

.item-grid {
  min-height: 200px;
}

.item-card {
  margin-bottom: 16px;
  cursor: pointer;
}

.cover-wrap {
  position: relative;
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

.status-badge {
  position: absolute;
  top: 10px;
  right: 10px;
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
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  color: #909399;
  font-size: 12px;
}

.location {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.pagination-wrapper {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
}
</style>
