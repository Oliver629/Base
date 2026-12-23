<template>
  <div class="page-container">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="搜索商品标题或描述"
          clearable
          style="width: 210px"
          @keyup.enter="handleSearch"
        />
        <el-select
          v-model="query.categoryId"
          placeholder="全部分类"
          clearable
          style="width: 140px"
          @change="handleSearch"
        >
          <el-option
            v-for="cat in categories"
            :key="cat.id"
            :label="cat.name"
            :value="cat.id"
          />
        </el-select>
        <el-select
          v-model="query.status"
          placeholder="商品状态"
          clearable
          style="width: 130px"
          @change="handleSearch"
        >
          <el-option label="已下架" :value="0" />
          <el-option label="上架中" :value="1" />
          <el-option label="交易中" :value="2" />
          <el-option label="已售出" :value="3" />
        </el-select>
        <el-input
          v-model="query.sellerId"
          placeholder="卖家 ID"
          clearable
          style="width: 110px"
          @keyup.enter="handleSearch"
        />
        <el-select
          v-model="query.sortBy"
          placeholder="排序方式"
          clearable
          style="width: 135px"
          @change="handleSearch"
        >
          <el-option label="最新发布" value="latest" />
          <el-option label="价格从低到高" value="price_asc" />
          <el-option label="价格从高到低" value="price_desc" />
          <el-option label="浏览最多" value="views" />
        </el-select>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button @click="resetQuery">重置</el-button>
      </div>

      <el-table :data="list" v-loading="loading" border>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="商品信息" min-width="260">
          <template #default="{ row }">
            <div class="product-cell">
              <el-image :src="fileUrl(row.coverImage)" fit="cover" class="cover-img">
                <template #error>
                  <div class="img-empty">无图</div>
                </template>
              </el-image>
              <div class="product-meta">
                <div class="product-title" :title="row.title">{{ row.title }}</div>
                <div class="text-muted">
                  {{ row.categoryName || '未分类' }}
                  <template v-if="row.conditionLevel"> · {{ row.conditionLevel }}</template>
                </div>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="卖家" width="140">
          <template #default="{ row }">
            <div>{{ row.sellerNickname || '校园用户' }}</div>
            <div class="text-muted">ID: {{ row.sellerId }}</div>
          </template>
        </el-table-column>

        <el-table-column label="价格" width="130">
          <template #default="{ row }">
            <div class="price-text">¥{{ formatPrice(row.price) }}</div>
            <div v-if="row.originalPrice" class="orig-price">¥{{ formatPrice(row.originalPrice) }}</div>
          </template>
        </el-table-column>

        <el-table-column label="库存 / 浏览" width="110">
          <template #default="{ row }">
            <div>库存：{{ row.stock }}</div>
            <div class="text-muted">浏览：{{ row.viewCount || 0 }}</div>
          </template>
        </el-table-column>

        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)">{{ statusName(row.status) }}</el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="updateTime" label="更新时间" width="170" />

        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openPreview(row)">查看</el-button>
            <el-button
              v-if="row.status === 1"
              link
              type="warning"
              @click="changeStatus(row, 0)"
            >
              强制下架
            </el-button>
            <el-button
              v-if="row.status === 0"
              link
              type="success"
              @click="changeStatus(row, 1)"
            >
              恢复上架
            </el-button>
            <el-tooltip
              :disabled="row.status !== 2"
              content="交易中的商品不可删除"
              placement="top"
            >
              <el-button link type="danger" :disabled="row.status === 2" @click="removeItem(row)">删除</el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrapper">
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
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pageAdminItems, updateItemStatus, deleteItem } from '@/api/item'
import { listAllCategories } from '@/api/category'
import { fileUrl } from '@/api/file'

const router = useRouter()
const loading = ref(false)
const list = ref([])
const total = ref(0)
const categories = ref([])

const query = reactive({
  page: 1,
  size: 10,
  keyword: '',
  categoryId: undefined,
  status: undefined,
  sellerId: '',
  sortBy: undefined
})

function formatPrice(value) {
  return Number(value || 0).toFixed(2)
}

function statusName(status) {
  return { 0: '已下架', 1: '上架中', 2: '交易中', 3: '已售出' }[status] || '未知'
}

function statusType(status) {
  return { 0: 'info', 1: 'success', 2: 'warning', 3: 'danger' }[status] || 'info'
}

async function load() {
  loading.value = true
  try {
    const params = {
      page: query.page,
      size: query.size,
      keyword: query.keyword.trim() || undefined,
      categoryId: query.categoryId,
      status: query.status,
      sellerId: query.sellerId ? Number(query.sellerId) || undefined : undefined,
      sortBy: query.sortBy
    }
    const data = await pageAdminItems(params)
    list.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.page = 1
  load()
}

function resetQuery() {
  query.keyword = ''
  query.categoryId = undefined
  query.status = undefined
  query.sellerId = ''
  query.sortBy = undefined
  query.page = 1
  load()
}

function openPreview(row) {
  const routeUrl = router.resolve(`/market/item/${row.id}`)
  window.open(routeUrl.href, '_blank')
}

async function changeStatus(row, status) {
  const actionText = status === 0 ? '强制下架' : '恢复上架'
  await ElMessageBox.confirm(`确认将商品「${row.title}」${actionText}吗？`, '操作确认', {
    type: status === 0 ? 'warning' : 'info'
  })
  await updateItemStatus(row.id, status)
  ElMessage.success(`已${actionText}`)
  await load()
}

async function removeItem(row) {
  await ElMessageBox.confirm(`确认删除违规商品「${row.title}」吗？删除后不可恢复。`, '删除确认', {
    type: 'warning'
  })
  await deleteItem(row.id)
  ElMessage.success('商品已删除')
  if (list.value.length === 1 && query.page > 1) {
    query.page -= 1
  }
  await load()
}

onMounted(async () => {
  try {
    categories.value = (await listAllCategories()) || []
  } catch {
    categories.value = []
  }
  await load()
})
</script>

<style scoped>
.toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 16px;
}

.product-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}

.cover-img {
  width: 56px;
  height: 56px;
  border-radius: 6px;
  flex-shrink: 0;
  background: #f5f7fa;
}

.img-empty {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: #909399;
}

.product-meta {
  min-width: 0;
}

.product-title {
  font-weight: 600;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.text-muted {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}

.price-text {
  font-weight: 600;
  color: #f56c6c;
}

.orig-price {
  font-size: 12px;
  color: #909399;
  text-decoration: line-through;
}

.pagination-wrapper {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
