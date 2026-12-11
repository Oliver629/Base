<template>
  <div class="page-container">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="query.title" placeholder="按标题搜索" clearable style="width: 220px" />
        <el-select v-model="query.status" placeholder="状态" clearable style="width: 130px">
          <el-option label="已发布" :value="1" />
          <el-option label="草稿" :value="0" />
        </el-select>
        <el-button type="primary" @click="load">查询</el-button>
        <el-button v-permission="'system:notice:add'" type="success" @click="openCreate">
          新增公告
        </el-button>
      </div>

      <el-table :data="list" v-loading="loading" border style="width: 100%">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="title" label="标题" min-width="200" />
        <el-table-column prop="type" label="类型" width="100">
          <template #default="{ row }">{{ row.type === 1 ? '通知' : '公告' }}</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '已发布' : '草稿' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="publishTime" label="发布时间" width="180" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button v-permission="'system:notice:edit'" link type="primary" @click="openEdit(row)">
              编辑
            </el-button>
            <el-button v-permission="'system:notice:delete'" link type="danger" @click="remove(row)">
              删除
            </el-button>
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

    <el-card shadow="never" header="文件上传示例（本地 uploads/，后续可换 MinIO/OSS）" style="margin-top: 16px">
      <el-upload
        :action="uploadAction"
        :headers="uploadHeaders"
        :show-file-list="false"
        :on-success="handleUploadSuccess"
        accept="image/*"
      >
        <el-button type="primary">点击上传图片</el-button>
      </el-upload>
      <div v-if="uploadedUrl" style="margin-top: 12px">
        <el-image :src="fileUrl(uploadedUrl)" style="width: 180px; height: 110px" fit="cover" />
        <div class="text-muted">{{ uploadedUrl }}</div>
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑公告' : '新增公告'" width="560px">
      <el-form :model="form" label-width="72px">
        <el-form-item label="标题">
          <el-input v-model="form.title" placeholder="请输入标题" />
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="form.type" style="width: 100%">
            <el-option label="通知" :value="1" />
            <el-option label="公告" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="内容">
          <el-input v-model="form.content" type="textarea" :rows="5" />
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
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pageNotices, createNotice, updateNotice, deleteNotice } from '@/api/notice'
import { fileUrl } from '@/api/file'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
const loading = ref(false)
const submitting = ref(false)
const list = ref([])
const total = ref(0)
const dialogVisible = ref(false)
const editingId = ref(null)
const uploadedUrl = ref('')

const query = reactive({ page: 1, size: 10, title: '', status: null })
const form = reactive({ title: '', content: '', type: 1, status: 1 })

const uploadAction = computed(() => `${import.meta.env.VITE_API_BASE || '/api'}/files/upload`)
const uploadHeaders = computed(() => ({ Authorization: `Bearer ${userStore.token}` }))

async function load() {
  loading.value = true
  try {
    const data = await pageNotices(query)
    list.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  Object.assign(form, { title: '', content: '', type: 1, status: 1 })
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, {
    title: row.title,
    content: row.content,
    type: row.type,
    status: row.status
  })
  dialogVisible.value = true
}

async function submit() {
  submitting.value = true
  try {
    if (editingId.value) {
      await updateNotice(editingId.value, form)
    } else {
      await createNotice(form)
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    await load()
  } finally {
    submitting.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除「${row.title}」？`, '提示', { type: 'warning' })
  await deleteNotice(row.id)
  ElMessage.success('删除成功')
  await load()
}

// el-upload 用原生 XHR，绕过 axios 拦截器，所以这里要自己解 Result 结构
function handleUploadSuccess(res) {
  if (res && res.code === 200) {
    uploadedUrl.value = res.data
    ElMessage.success('上传成功')
  } else {
    ElMessage.error(res?.message || '上传失败')
  }
}

onMounted(load)
</script>
