<template>
  <div class="wanted-page">
    <el-card shadow="never" class="filter-card">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="搜索求购标题或要求描述"
          clearable
          style="width: 240px"
          @keyup.enter="handleSearch"
        />
        <el-select
          v-model="query.categoryId"
          placeholder="全部分类"
          clearable
          style="width: 150px"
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
        <el-button type="primary" @click="handleSearch">搜索</el-button>
        <el-button @click="resetQuery">重置</el-button>

        <el-tooltip content="发布一条求购需求，让校内卖家主动联系你" placement="top">
          <el-button type="success" class="publish-btn" @click="openCreateDialog()">
            <el-icon><Plus /></el-icon>
            <span style="margin-left: 4px">发布求购</span>
          </el-button>
        </el-tooltip>
      </div>
    </el-card>

    <el-empty v-if="!loading && list.length === 0" description="暂无求购信息" />

    <el-row v-loading="loading" :gutter="16" class="wanted-grid">
      <el-col v-for="item in list" :key="item.id" :xs="24" :sm="12" :lg="8">
        <el-card shadow="hover" class="wanted-card" @click="openDetail(item.id)">
          <div class="card-top">
            <el-tag size="small" type="info">{{ item.categoryName || '未分类' }}</el-tag>
            <span class="budget-text">{{ formatExpectedPrice(item.expectedPrice) }}</span>
          </div>

          <div class="card-main">
            <div class="card-text">
              <div class="wanted-title">{{ item.title }}</div>
              <div class="wanted-desc">{{ item.description || '暂无详细要求' }}</div>
            </div>
            <el-image
              v-if="item.referenceImage"
              :src="fileUrl(item.referenceImage)"
              fit="cover"
              class="ref-thumb"
            />
          </div>

          <div class="card-meta">
            <span>{{ item.location || '校内面交' }}</span>
            <span>{{ item.offerCount || 0 }} 人报价 · {{ item.viewCount || 0 }} 浏览</span>
          </div>

          <div class="card-footer">
            <div class="buyer-info" @click.stop="router.push(`/user/${item.buyerId}`)">
              <el-avatar
                :size="24"
                :src="item.buyerAvatar ? fileUrl(item.buyerAvatar) : ''"
                icon="UserFilled"
              />
              <span class="buyer-name">{{ item.buyerNickname || '校园用户' }}</span>
              <el-tag v-if="item.buyerCampusVerified === 1" size="small" type="success" effect="plain">
                已认证
              </el-tag>
            </div>
            <span class="create-time">{{ (item.createTime || '').slice(0, 10) }}</span>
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

    <!-- 发布求购弹窗 -->
    <el-dialog v-model="createVisible" title="发布求购信息" width="560px">
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="92px">
        <el-form-item label="求购分类" prop="categoryId">
          <el-select v-model="form.categoryId" placeholder="请选择分类" style="width: 100%">
            <el-option
              v-for="cat in categories"
              :key="cat.id"
              :label="cat.name"
              :value="cat.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="求购标题" prop="title">
          <el-input v-model="form.title" placeholder="例如：求购《数据结构与算法》教材" maxlength="100" show-word-limit />
        </el-form-item>

        <el-form-item label="详细要求" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="3"
            maxlength="1000"
            show-word-limit
            placeholder="请描述成色、配置、型号、附件等具体要求"
          />
        </el-form-item>

        <el-form-item label="心理预期价">
          <el-input-number v-model="form.expectedPrice" :min="0" :precision="2" placeholder="选填，不填则显示私聊" style="width: 100%" />
        </el-form-item>

        <el-form-item label="期望地点">
          <el-input v-model="form.location" placeholder="例如：磬苑校区南门" maxlength="64" />
        </el-form-item>

        <el-form-item label="参考图片">
          <div class="upload-row">
            <el-image
              v-if="form.referenceImage"
              :src="fileUrl(form.referenceImage)"
              fit="cover"
              class="preview-img"
            />
            <el-upload :show-file-list="false" accept="image/*" :http-request="handleUploadImage">
              <el-button size="small" plain :loading="uploading">
                {{ form.referenceImage ? '更换图片' : '上传参考图（选填）' }}
              </el-button>
            </el-upload>
            <el-button v-if="form.referenceImage" link type="danger" size="small" @click="form.referenceImage = ''">
              移除
            </el-button>
          </div>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitCreate">发布求购</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createWanted, pageWanted } from '@/api/wanted'
import { listEnabledCategories } from '@/api/category'
import { fileUrl, uploadFile } from '@/api/file'
import { useUserStore } from '@/store/user'
import { useAiDraftStore } from '@/store/aiDraft'
import { formatExpectedPrice } from '@/utils/wanted'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const aiDraftStore = useAiDraftStore()

const loading = ref(false)
const list = ref([])
const total = ref(0)
const categories = ref([])

const query = reactive({
  page: 1,
  size: 12,
  keyword: '',
  categoryId: undefined,
  status: 1,
  sortBy: 'latest'
})

const createVisible = ref(false)
const submitting = ref(false)
const uploading = ref(false)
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
    const data = await pageWanted({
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

function resetQuery() {
  query.keyword = ''
  query.categoryId = undefined
  query.sortBy = 'latest'
  query.page = 1
  load()
}

function openDetail(id) {
  router.push(`/wanted/${id}`)
}

function openCreateDialog(draft = null) {
  if (!userStore.token) {
    ElMessage.info('请先登录后再发布求购')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  form.categoryId = draft?.categoryId ?? undefined
  form.title = draft?.title || ''
  form.description = draft?.description || ''
  form.referenceImage = draft?.referenceImage || ''
  form.expectedPrice = draft?.expectedPrice != null ? Number(draft.expectedPrice) : undefined
  form.location = draft?.location || ''
  createVisible.value = true
}

function consumeWantedDraftIfNeeded() {
  if (route.query.action === 'create' || aiDraftStore.wantedDraft) {
    const draft = aiDraftStore.wantedDraft
    if (draft) {
      aiDraftStore.clearWantedDraft()
      openCreateDialog(draft)
      ElMessage.info('已自动填入 AI 生成的求购草稿，确认后点击发布即可')
    } else if (route.query.action === 'create') {
      openCreateDialog()
    }
  }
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

async function submitCreate() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    const id = await createWanted({
      categoryId: form.categoryId,
      title: form.title.trim(),
      description: form.description.trim() || undefined,
      referenceImage: form.referenceImage || undefined,
      expectedPrice: form.expectedPrice,
      location: form.location.trim() || undefined
    })
    ElMessage.success('求购发布成功')
    createVisible.value = false
    if (id) {
      router.push(`/wanted/${id}`)
    } else {
      load()
    }
  } finally {
    submitting.value = false
  }
}

watch(
  () => route.query.action,
  action => {
    if (action === 'create') {
      consumeWantedDraftIfNeeded()
    }
  }
)

onMounted(async () => {
  categories.value = (await listEnabledCategories()) || []
  await load()
  consumeWantedDraftIfNeeded()
})
</script>

<style scoped>
.wanted-page {
  padding: 20px;
}

.filter-card {
  margin-bottom: 16px;
}

.toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
}

.publish-btn {
  margin-left: auto;
}

.wanted-grid {
  min-height: 220px;
}

.wanted-card {
  margin-bottom: 16px;
  cursor: pointer;
  border-radius: 10px;
}

.card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.budget-text {
  font-size: 16px;
  font-weight: 700;
  color: #f56c6c;
}

.card-main {
  display: flex;
  gap: 12px;
  min-height: 76px;
}

.card-text {
  flex: 1;
  min-width: 0;
}

.wanted-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.wanted-desc {
  margin-top: 6px;
  font-size: 13px;
  color: #606266;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.ref-thumb {
  width: 72px;
  height: 72px;
  border-radius: 6px;
  flex-shrink: 0;
  background: #f5f7fa;
}

.card-meta {
  margin-top: 12px;
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #909399;
}

.card-footer {
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px solid #f0f2f5;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.buyer-info {
  display: flex;
  align-items: center;
  gap: 6px;
}

.buyer-name {
  font-size: 12px;
  color: #303133;
}

.buyer-info:hover .buyer-name {
  color: #409eff;
}

.create-time {
  font-size: 12px;
  color: #909399;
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
