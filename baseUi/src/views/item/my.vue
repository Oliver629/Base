<template>
  <div class="page-container">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="搜索我的商品" clearable style="width: 220px" @keyup.enter="load" />
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 130px" @change="load">
          <el-option label="已下架" :value="0" />
          <el-option label="上架中" :value="1" />
          <el-option label="交易中" :value="2" />
          <el-option label="已售出" :value="3" />
        </el-select>
        <el-button type="primary" @click="load">查询</el-button>
        <el-button type="success" @click="openCreate()">发布商品</el-button>
      </div>

      <el-table :data="list" v-loading="loading" border>
        <el-table-column label="商品" min-width="280">
          <template #default="{ row }">
            <div class="product-cell">
              <el-image :src="fileUrl(row.coverImage)" fit="cover" style="width: 64px; height: 64px" />
              <div>
                <b>{{ row.title }}</b>
                <div class="text-muted">{{ row.categoryName }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="价格" width="130">
          <template #default="{ row }">
            ¥{{ Number(row.price).toFixed(2) }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)">{{ statusName(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="viewCount" label="浏览" width="80" />
        <el-table-column prop="updateTime" label="更新时间" width="180" />
        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status !== 2 && row.status !== 3"
              link
              type="primary"
              @click="openEdit(row)"
            >编辑</el-button>
            <el-button v-if="row.status === 0" link type="success" @click="changeStatus(row, 1)">上架</el-button>
            <el-button v-if="row.status === 1" link type="warning" @click="changeStatus(row, 0)">下架</el-button>
            <el-tooltip
              :disabled="row.status !== 2"
              content="交易中的商品不可删除"
              placement="top"
            >
              <el-button link type="danger" :disabled="row.status === 2" @click="remove(row)">删除</el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-wrapper">
        <el-pagination background layout="total, prev, pager, next"
          :total="total" v-model:current-page="query.page" v-model:page-size="query.size"
          @current-change="load" @size-change="load" />
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑商品' : '发布商品'" width="680px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="分类" required>
          <el-select v-model="form.categoryId" placeholder="请选择分类" style="width: 100%">
            <el-option v-for="category in categories" :key="category.id" :label="category.name" :value="category.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="标题" required>
          <el-input v-model="form.title" maxlength="120" show-word-limit />
        </el-form-item>
        <el-form-item label="商品描述">
          <el-input v-model="form.description" type="textarea" :rows="4" maxlength="2000" show-word-limit />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="售卖价" required>
              <el-input-number v-model="form.price" :min="0.01" :precision="2" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="原价">
              <el-input-number v-model="form.originalPrice" :min="0" :precision="2" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="成色">
              <el-input v-model="form.conditionLevel" placeholder="例如：95新" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="自提地点">
              <el-input v-model="form.location" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="库存">
              <el-input-number v-model="form.stock" :min="1" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="商品图片">
          <el-upload
            :action="uploadAction"
            :headers="uploadHeaders"
            :file-list="uploadFileList"
            list-type="picture-card"
            accept="image/*"
            :on-success="handleUploadSuccess"
            :on-remove="handleUploadRemove"
          >
            <el-icon><Plus /></el-icon>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { pageMyItems, createItem, updateItem, updateItemStatus, deleteItem } from '@/api/item'
import { listEnabledCategories } from '@/api/category'
import { fileUrl } from '@/api/file'
import { useUserStore } from '@/store/user'
import { useAiDraftStore } from '@/store/aiDraft'

const route = useRoute()
const userStore = useUserStore()
const aiDraftStore = useAiDraftStore()
const loading = ref(false)
const submitting = ref(false)
const list = ref([])
const total = ref(0)
const categories = ref([])
const dialogVisible = ref(false)
const editingId = ref(null)
const uploadFileList = ref([])
const query = reactive({ page: 1, size: 10, keyword: '', status: null })
const form = reactive({
  categoryId: null, title: '', description: '', coverImage: '', images: [],
  price: null, originalPrice: null,
  conditionLevel: '', location: '', stock: 1
})

const uploadAction = computed(() => `${import.meta.env.VITE_API_BASE || '/api'}/files/upload`)
const uploadHeaders = computed(() => ({ Authorization: `Bearer ${userStore.token}` }))

function statusName(status) { return { 0: '已下架', 1: '上架中', 2: '交易中', 3: '已售出' }[status] || '未知' }
function statusType(status) { return { 0: 'info', 1: 'success', 2: 'warning', 3: '' }[status] || 'info' }

async function load() {
  loading.value = true
  try {
    const data = await pageMyItems(query)
    list.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function resetForm() {
  Object.assign(form, {
    categoryId: null, title: '', description: '', coverImage: '', images: [],
    price: null, originalPrice: null,
    conditionLevel: '', location: '', stock: 1
  })
  uploadFileList.value = []
}

function openCreate(draft = null) {
  editingId.value = null
  resetForm()
  if (draft) {
    Object.assign(form, {
      categoryId: draft.categoryId ?? null,
      title: draft.title || '',
      description: draft.description || '',
      price: draft.price != null ? Number(draft.price) : null,
      originalPrice: draft.originalPrice != null ? Number(draft.originalPrice) : null,
      conditionLevel: draft.conditionLevel || '',
      location: draft.location || '',
      stock: draft.stock || 1
    })
    ElMessage.info('已自动填入 AI 生成的商品草稿，请补充上传商品图片后发布')
  }
  dialogVisible.value = true
}

function consumeItemDraftIfNeeded() {
  if (route.query.action === 'create' || aiDraftStore.itemDraft) {
    const draft = aiDraftStore.itemDraft
    if (draft) {
      aiDraftStore.clearItemDraft()
      openCreate(draft)
    } else if (route.query.action === 'create') {
      openCreate()
    }
  }
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, {
    categoryId: row.categoryId, title: row.title, description: row.description || '',
    coverImage: row.coverImage || '', images: row.images?.length ? [...row.images] : [],
    price: row.price,
    originalPrice: row.originalPrice || null, conditionLevel: row.conditionLevel || '',
    location: row.location || '', stock: row.stock || 1
  })
  uploadFileList.value = (row.images?.length ? row.images : (row.coverImage ? [row.coverImage] : [])).map((url, index) => ({
    name: `image-${index}`, url: fileUrl(url), responseUrl: url
  }))
  dialogVisible.value = true
}

function syncImages() {
  form.images = uploadFileList.value.map(file => file.responseUrl || file.url).filter(url => url && !url.startsWith('blob:'))
  form.coverImage = form.images[0] || ''
}

function handleUploadSuccess(res, uploadFile) {
  if (res?.code === 200) {
    uploadFile.responseUrl = res.data
    uploadFile.url = fileUrl(res.data)
    syncImages()
  } else {
    ElMessage.error(res?.message || '上传失败')
  }
}

function handleUploadRemove(uploadFile) {
  if (uploadFile.responseUrl) {
    form.images = form.images.filter(url => url !== uploadFile.responseUrl)
  } else {
    form.images = form.images.filter(url => fileUrl(url) !== uploadFile.url)
  }
  form.coverImage = form.images[0] || ''
  uploadFileList.value = uploadFileList.value.filter(file => file.uid !== uploadFile.uid)
}

async function submit() {
  if (!form.categoryId || !form.title.trim() || !form.price) {
    ElMessage.warning('请填写分类、标题和价格')
    return
  }
  syncImages()
  submitting.value = true
  try {
    if (editingId.value) await updateItem(editingId.value, form)
    else await createItem(form)
    ElMessage.success('保存成功')
    dialogVisible.value = false
    await load()
  } finally {
    submitting.value = false
  }
}

async function changeStatus(row, status) {
  await updateItemStatus(row.id, status)
  ElMessage.success(status === 1 ? '已上架' : '已下架')
  await load()
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除「${row.title}」？`, '提示', { type: 'warning' })
  await deleteItem(row.id)
  ElMessage.success('删除成功')
  await load()
}

watch(
  () => route.query.action,
  action => {
    if (action === 'create') {
      consumeItemDraftIfNeeded()
    }
  }
)

onMounted(async () => {
  categories.value = await listEnabledCategories()
  await load()
  consumeItemDraftIfNeeded()
})
</script>

<style scoped>
.product-cell { display: flex; align-items: center; gap: 10px; }
</style>
