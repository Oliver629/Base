<template>
  <div class="market-page">
    <el-card shadow="never" class="filter-card">
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="搜索商品名称或描述" clearable style="width: 260px" @keyup.enter="load" />
        <el-select v-model="query.categoryId" placeholder="全部分类" clearable style="width: 150px" @change="load">
          <el-option v-for="category in categories" :key="category.id" :label="category.name" :value="category.id" />
        </el-select>
        <el-select v-model="query.tradeType" placeholder="交易类型" clearable style="width: 130px" @change="load">
          <el-option label="二手售卖" :value="1" />
          <el-option label="闲置租赁" :value="2" />
        </el-select>
        <el-select v-model="query.sortBy" style="width: 130px" @change="load">
          <el-option label="最新发布" value="latest" />
          <el-option label="价格从低到高" value="price_asc" />
          <el-option label="价格从高到低" value="price_desc" />
          <el-option label="浏览最多" value="views" />
        </el-select>
        <el-button type="primary" @click="load">搜索</el-button>
      </div>
    </el-card>

    <el-empty v-if="!loading && list.length === 0" description="暂无符合条件的商品" />
    <el-row v-loading="loading" :gutter="16" class="item-grid">
      <el-col v-for="item in list" :key="item.id" :xs="24" :sm="12" :md="8" :lg="6">
        <el-card shadow="hover" :body-style="{ padding: '0' }" class="item-card" @click="openDetail(item.id)">
          <el-image :src="fileUrl(item.coverImage)" fit="cover" class="cover">
            <template #error><div class="image-placeholder">暂无图片</div></template>
          </el-image>
          <div class="item-body">
            <div class="item-title">{{ item.title }}</div>
            <div class="item-meta">
              <el-tag size="small" :type="item.tradeType === 1 ? 'warning' : 'success'">
                {{ item.tradeType === 1 ? '二手售卖' : '闲置租赁' }}
              </el-tag>
              <span>{{ item.categoryName }}</span>
            </div>
            <div class="item-price">
              <b>¥{{ formatPrice(item.price) }}</b>
              <span v-if="item.tradeType === 2">/天</span>
              <span v-if="item.tradeType === 2" class="deposit">押金 ¥{{ formatPrice(item.deposit) }}</span>
            </div>
            <div class="item-footer">
              <span>{{ item.location || '地点待定' }}</span>
              <span>{{ item.viewCount || 0 }} 次浏览</span>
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
        @size-change="load"
      />
    </div>

  </div>
</template>

<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { pagePublicItems } from '@/api/item'
import { listEnabledCategories } from '@/api/category'
import { fileUrl } from '@/api/file'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const list = ref([])
const total = ref(0)
const categories = ref([])
const query = reactive({ page: 1, size: 12, keyword: '', categoryId: null, tradeType: null, sortBy: 'latest' })

function formatPrice(value) {
  return Number(value || 0).toFixed(2)
}

async function load() {
  loading.value = true
  try {
    const data = await pagePublicItems(query)
    list.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function openDetail(id) {
  router.push(`/market/item/${id}`)
}

function syncTradeTypeFromRoute() {
  const t = route.query.tradeType
  query.tradeType = t ? Number(t) : null
  query.page = 1
}

watch(() => route.query.tradeType, () => {
  if (route.path === '/market') {
    syncTradeTypeFromRoute()
    load()
  }
})

onMounted(async () => {
  syncTradeTypeFromRoute()
  categories.value = await listEnabledCategories()
  await load()
})
</script>

<style scoped>
.market-page { padding: 20px; }
.filter-card { margin-bottom: 16px; }
.item-grid { min-height: 200px; }
.item-card { margin-bottom: 16px; cursor: pointer; }
.cover { width: 100%; height: 180px; display: block; }
.image-placeholder { height: 180px; display: flex; align-items: center; justify-content: center; color: #909399; background: #f5f7fa; }
.item-body { padding: 14px; }
.item-title { height: 44px; line-height: 22px; overflow: hidden; font-weight: 600; }
.item-meta { margin-top: 8px; display: flex; align-items: center; justify-content: space-between; color: #909399; font-size: 12px; }
.item-price { margin-top: 10px; color: #f56c6c; }
.item-price b { font-size: 20px; }
.deposit { margin-left: 8px; color: #909399; font-size: 12px; }
.item-footer { margin-top: 10px; display: flex; justify-content: space-between; color: #909399; font-size: 12px; }
.detail-title { margin: 0 0 10px; }
.detail-price { color: #f56c6c; font-size: 26px; font-weight: 700; margin: 14px 0; }
.detail-description { margin-top: 16px; padding: 16px; background: #f8f9fb; border-radius: 6px; }
.detail-description h3 { margin-top: 0; }
.detail-description p { white-space: pre-wrap; line-height: 1.8; color: #606266; }
</style>
