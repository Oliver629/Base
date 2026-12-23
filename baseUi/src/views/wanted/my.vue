<template>
  <el-card shadow="never">
    <div class="toolbar">
      <el-input
        v-model="query.keyword"
        placeholder="搜索我的求购"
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
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button type="success" @click="openCreate">发布求购</el-button>
    </div>

    <el-table :data="list" v-loading="loading" border>
      <el-table-column label="求购信息" min-width="250">
        <template #default="{ row }">
          <div class="wanted-cell" @click="router.push(`/wanted/${row.id}`)">
            <el-image v-if="row.referenceImage" :src="fileUrl(row.referenceImage)" fit="cover" class="thumb" />
            <div class="cell-meta">
              <div class="cell-title">{{ row.title }}</div>
              <div class="text-muted">{{ row.categoryName || '未分类' }} · {{ row.location || '校内面交' }}</div>
            </div>
          </div>
        </template>
      </el-table-column>

      <el-table-column label="心理预期价" width="140">
        <template #default="{ row }">
          <span class="budget-text">{{ formatExpectedPrice(row.expectedPrice) }}</span>
        </template>
      </el-table-column>

      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="getWantedStatusInfo(row.status).type">
            {{ getWantedStatusInfo(row.status).label }}
          </el-tag>
        </template>
      </el-table-column>

      <el-table-column label="报价 / 浏览" width="110">
        <template #default="{ row }">
          <div>报价：{{ row.offerCount || 0 }}</div>
          <div class="text-muted">浏览：{{ row.viewCount || 0 }}</div>
        </template>
      </el-table-column>

      <el-table-column prop="updateTime" label="更新时间" width="170" />

      <el-table-column label="操作" width="240" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="router.push(`/wanted/${row.id}`)">查看</el-button>
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button v-if="row.status === 1" link type="warning" @click="changeStatus(row, 0)">
            关闭
          </el-button>
          <el-button v-if="row.status !== 1" link type="primary" @click="changeStatus(row, 1)">
            重开
          </el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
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
      />
    </div>

    <!-- 发布/编辑求购弹窗 -->
    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑求购' : '发布求购'" width="560px">
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="92px">
        <el-form-item label="求购分类" prop="categoryId">
          <el-select v-model="form.categoryId" placeholder="请选择分类" style="width: 100%">
            <el-option v-for="cat in categories" :key="cat.id" :label="cat.name" :value="cat.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="求购标题" prop="title">
          <el-input v-model="form.title" maxlength="100" show-word-limit />
        </el-form-item>
        <el-form-item label="详细要求">
          <el-input v-model="form.description" type="textarea" :rows="3" maxlength="1000" show-word-limit />
        </el-form-item>
        <el-form-item label="心理预期价">
          <el-input-number v-model="form.expectedPrice" :min="0" :precision="2" placeholder="选填，不填则显示私聊" style="width: 100%" />
        </el-form-item>
        <el-form-item label="期望地点">
          <el-input v-model="form.location" maxlength="64" />
        </el-form-item>
        <el-form-item label="参考图片">
          <div class="upload-row">
            <el-image v-if="form.referenceImage" :src="fileUrl(form.referenceImage)" fit="cover" class="preview-img" />
            <el-upload :show-file-list="false" accept="image/*" :http-request="handleUploadImage">
              <el-button size="small" plain :loading="uploading">
                {{ form.referenceImage ? '更换图片' : '上传参考图' }}
              </el-button>
            </el-upload>
            <el-button v-if="form.referenceImage" link type="danger" size="small" @click="form.referenceImage = ''">
              移除
            </el-button>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">确定</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createWanted,
  deleteWanted,
  pageMyWanted,
  updateWanted,
  updateWantedStatus
} from '@/api/wanted'
import { listEnabledCategories } from '@/api/category'
import { fileUrl, uploadFile } from '@/api/file'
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
  status: undefined
})

const dialogVisible = ref(false)
const submitting = ref(false)
const uploading = ref(false)
const editingId = ref(null)
const formRef = ref(null)

const form = reactive({
  categoryId: undefined,
  title: '',
  description: '',
  referenceImage: '',
  expectedPrice: undefined,
  location: ''
})

const formRules = {
  categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }],
  title: [{ required: true, message: '请输入求购标题', trigger: 'blur' }]
}

async function load() {
  loading.value = true
  try {
    const data = await pageMyWanted({
      ...query,
      keyword: query.keyword.trim() || undefined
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

function openCreate() {
  editingId.value = null
  form.categoryId = undefined
  form.title = ''
  form.description = ''
  form.referenceImage = ''
  form.expectedPrice = undefined
  form.location = ''
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  form.categoryId = row.categoryId
  form.title = row.title || ''
  form.description = row.description || ''
  form.referenceImage = row.referenceImage || ''
  form.expectedPrice = row.expectedPrice != null ? Number(row.expectedPrice) : undefined
  form.location = row.location || ''
  dialogVisible.value = true
}

async function handleUploadImage(option) {
  uploading.value = true
  try {
    form.referenceImage = await uploadFile(option.file)
    option.onSuccess?.(form.referenceImage)
  } catch (err) {
    option.onError?.(err)
  } finally {
    uploading.value = false
  }
}

async function submitForm() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    const payload = {
      categoryId: form.categoryId,
      title: form.title.trim(),
      description: form.description.trim() || undefined,
      referenceImage: form.referenceImage || undefined,
      expectedPrice: form.expectedPrice,
      location: form.location.trim() || undefined
    }
    if (editingId.value) {
      await updateWanted(editingId.value, payload)
      ElMessage.success('更新成功')
    } else {
      await createWanted(payload)
      ElMessage.success('发布成功')
    }
    dialogVisible.value = false
    await load()
  } finally {
    submitting.value = false
  }
}

async function changeStatus(row, status) {
  const label = getWantedStatusInfo(status).label
  await updateWantedStatus(row.id, status)
  ElMessage.success(`状态已更新为「${label}」`)
  await load()
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除求购「${row.title}」吗？`, '删除确认', { type: 'warning' })
  await deleteWanted(row.id)
  ElMessage.success('已删除')
  if (list.value.length === 1 && query.page > 1) {
    query.page -= 1
  }
  await load()
}

onMounted(async () => {
  categories.value = (await listEnabledCategories()) || []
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
  cursor: pointer;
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

.wanted-cell:hover .cell-title {
  color: #409eff;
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

.upload-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.preview-img {
  width: 64px;
  height: 64px;
  border-radius: 6px;
}
</style>
