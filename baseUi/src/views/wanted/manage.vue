<template>
  <div class="page-container">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="搜索求购标题或描述"
          clearable
          style="width: 220px"
          @keyup.enter="handleSearch"
        />
        <el-select
          v-model="query.categoryId"
          placeholder="全部分类"
          clearable
          style="width: 140px"
          @change="handleSearch"
        >
          <el-option v-for="cat in categories" :key="cat.id" :label="cat.name" :value="cat.id" />
        </el-select>
        <el-select
          v-model="query.status"
          placeholder="全部状态"
          clearable
          style="width: 130px"
          @change="handleSearch"
        >
          <el-option label="求购中" :value="1" />
          <el-option label="已求到" :value="2" />
          <el-option label="已关闭" :value="0" />
        </el-select>
        <el-input
          v-model="query.buyerId"
          placeholder="求购人 ID"
          clearable
          style="width: 110px"
          @keyup.enter="handleSearch"
        />
        <el-select
          v-model="query.sortBy"
          placeholder="排序方式"
          clearable
          style="width: 165px"
          @change="handleSearch"
        >
          <el-option label="最新发布" value="latest" />
          <el-option label="预期价从高到低" value="price_desc" />
          <el-option label="预期价从低到高" value="price_asc" />
          <el-option label="浏览最多" value="views" />
        </el-select>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button @click="resetQuery">重置</el-button>
      </div>

      <el-table :data="list" v-loading="loading" border>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="求购信息" min-width="260">
          <template #default="{ row }">
            <div class="wanted-cell">
              <el-image v-if="row.referenceImage" :src="fileUrl(row.referenceImage)" fit="cover" class="thumb" />
              <div class="cell-meta">
                <div class="cell-title" :title="row.title">{{ row.title }}</div>
                <div class="text-muted">{{ row.categoryName || '未分类' }} · {{ row.location || '校内面交' }}</div>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="求购人" width="140">
          <template #default="{ row }">
            <div>{{ row.buyerNickname || '校园用户' }}</div>
            <div class="text-muted">ID: {{ row.buyerId }}</div>
          </template>
        </el-table-column>

        <el-table-column label="心理预期价" width="130">
          <template #default="{ row }">
            <span class="budget-text">{{ formatExpectedPrice(row.expectedPrice) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="报价 / 浏览" width="110">
          <template #default="{ row }">
            <div>报价：{{ row.offerCount || 0 }}</div>
            <div class="text-muted">浏览：{{ row.viewCount || 0 }}</div>
          </template>
        </el-table-column>

        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getWantedStatusInfo(row.status).type">
              {{ getWantedStatusInfo(row.status).label }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="updateTime" label="更新时间" width="170" />

        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openPreview(row)">查看</el-button>
            <el-button v-if="row.status === 1" link type="warning" @click="changeStatus(row, 0)">
              关闭下架
            </el-button>
            <el-button v-if="row.status !== 1" link type="success" @click="changeStatus(row, 1)">
              恢复求购
            </el-button>
            <el-button link type="danger" @click="removeWanted(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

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
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteWanted, pageAdminWanted, updateWantedStatus } from '@/api/wanted'
import { listAllCategories } from '@/api/category'
import { fileUrl } from '@/api/file'
import { formatExpectedPrice, getWantedStatusInfo } from '@/utils/wanted'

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
  buyerId: '',
  sortBy: undefined
})

async function load() {
  loading.value = true
  try {
    const data = await pageAdminWanted({
      page: query.page,
      size: query.size,
      keyword: query.keyword.trim() || undefined,
      categoryId: query.categoryId,
      status: query.status,
      buyerId: query.buyerId ? Number(query.buyerId) || undefined : undefined,
      sortBy: query.sortBy
    })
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
  query.buyerId = ''
  query.sortBy = undefined
  query.page = 1
  load()
}

function openPreview(row) {
  const url = router.resolve(`/wanted/${row.id}`)
  window.open(url.href, '_blank')
}

async function changeStatus(row, status) {
  const actionText = status === 0 ? '关闭下架' : '恢复为求购中'
  await ElMessageBox.confirm(`确认将求购「${row.title}」${actionText}吗？`, '操作确认', {
    type: status === 0 ? 'warning' : 'info'
  })
  await updateWantedStatus(row.id, status)
  ElMessage.success(`已${actionText}`)
  await load()
}

async function removeWanted(row) {
  await ElMessageBox.confirm(`确认删除违规求购「${row.title}」吗？删除后不可恢复。`, '删除确认', {
    type: 'warning'
  })
  await deleteWanted(row.id)
  ElMessage.success('求购已删除')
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

.wanted-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.thumb {
  width: 52px;
  height: 52px;
  border-radius: 6px;
  flex-shrink: 0;
  background: #f5f7fa;
}

.cell-meta {
  min-width: 0;
}

.cell-title {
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

.budget-text {
  font-weight: 600;
  color: #f56c6c;
}

.pagination-wrapper {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
