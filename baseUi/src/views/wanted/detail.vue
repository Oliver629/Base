<template>
  <div class="wanted-detail-page">
    <div class="breadcrumb">
      <el-button link type="primary" @click="router.push('/wanted')">
        <el-icon><ArrowLeft /></el-icon>
        <span style="margin-left: 4px">返回求购广场</span>
      </el-button>
    </div>

    <el-card v-loading="loading" shadow="never" class="detail-card">
      <el-empty v-if="!loading && !detail" description="求购信息不存在或已关闭" />

      <template v-else-if="detail">
        <div class="detail-header">
          <div class="tag-group">
            <el-tag :type="getWantedStatusInfo(detail.status).type" effect="dark">
              {{ getWantedStatusInfo(detail.status).label }}
            </el-tag>
            <el-tag type="info" plain>{{ detail.categoryName || '未分类' }}</el-tag>
          </div>

          <div v-if="canManage" class="owner-actions">
            <el-button size="small" @click="openEditDialog">编辑求购</el-button>
            <el-button
              v-if="detail.status === 1"
              size="small"
              type="warning"
              plain
              @click="changeStatus(0)"
            >
              关闭求购
            </el-button>
            <el-button
              v-if="detail.status !== 1"
              size="small"
              type="primary"
              plain
              @click="changeStatus(1)"
            >
              重新开启
            </el-button>
            <el-button size="small" type="danger" plain @click="handleDeleteWanted">
              删除
            </el-button>
          </div>
        </div>

        <div class="buyer-card">
          <div class="buyer-card-left" @click="router.push(`/user/${detail.buyerId}`)">
            <el-avatar
              :size="42"
              :src="detail.buyerAvatar ? fileUrl(detail.buyerAvatar) : ''"
              icon="UserFilled"
            />
            <div>
              <div class="buyer-name-row">
                <span class="buyer-name">{{ detail.buyerNickname || '校园用户' }}</span>
                <el-tag v-if="detail.buyerCampusVerified === 1" size="small" type="success" effect="plain">
                  安大邮箱认证
                </el-tag>
              </div>
              <div class="buyer-hint">点击查看他的主页</div>
            </div>
          </div>

          <el-button
            v-if="!isOwner"
            type="primary"
            plain
            size="small"
            @click="messageUser(detail.buyerId)"
          >
            <el-icon><ChatDotRound /></el-icon>
            <span style="margin-left: 4px">私信求购人</span>
          </el-button>
        </div>

        <h1 class="detail-title">{{ detail.title }}</h1>

        <div class="budget-banner">
          <span class="budget-label">心理预期价：</span>
          <span class="budget-value">
            {{
              detail.expectedPrice != null && detail.expectedPrice !== ''
                ? `¥${Number(detail.expectedPrice).toFixed(2)}`
                : '私聊'
            }}
          </span>
        </div>

        <el-descriptions :column="2" border class="info-table">
          <el-descriptions-item label="期望交易地点">
            {{ detail.location || '校内协商' }}
          </el-descriptions-item>
          <el-descriptions-item label="发布时间">
            {{ detail.createTime || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="收到报价">
            {{ offers.length }} 条
          </el-descriptions-item>
          <el-descriptions-item label="浏览热度">
            {{ detail.viewCount || 0 }} 次
          </el-descriptions-item>
        </el-descriptions>

        <div class="desc-block">
          <h3>详细要求说明</h3>
          <p class="desc-text">{{ detail.description || '求购人暂未填写更多要求。' }}</p>
          <div v-if="detail.referenceImage" class="ref-image-wrap">
            <div class="ref-label">参考图片：</div>
            <el-image
              :src="fileUrl(detail.referenceImage)"
              :preview-src-list="[fileUrl(detail.referenceImage)]"
              fit="cover"
              class="ref-image"
            />
          </div>
        </div>
      </template>
    </el-card>

    <!-- 卖家报价表单（非本人且求购中） -->
    <el-card v-if="detail && !isOwner && detail.status === 1" shadow="never" class="offer-form-card">
      <template #header>
        <span class="section-title">我来供货 / 提交报价</span>
      </template>

      <div v-if="!userStore.token" class="guest-tip">
        <span>登录后即可向求购人报价供货</span>
        <el-button type="primary" size="small" @click="ensureLogin">立即登录</el-button>
      </div>

      <el-alert
        v-else-if="myOffer"
        type="info"
        show-icon
        :closable="false"
        :title="`你已对该求购提交过报价（¥${Number(myOffer.offerPrice || 0).toFixed(2)}），如需修改报价请先在下方删除原报价后再重新提交`"
      />

      <el-form v-else :model="offerForm" label-width="96px">
        <el-form-item label="关联闲置">
          <el-select
            v-model="offerForm.itemId"
            placeholder="可选：选择我已发布的在售闲置商品"
            clearable
            style="width: 100%"
          >
            <el-option
              v-for="myItem in mySaleItems"
              :key="myItem.id"
              :label="`${myItem.title}（¥${Number(myItem.price).toFixed(2)}）`"
              :value="myItem.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="供货说明" required>
          <el-input
            v-model="offerForm.message"
            type="textarea"
            :rows="2"
            maxlength="500"
            show-word-limit
            placeholder="请说明商品成色、配件、价格及可面交时间地点..."
          />
        </el-form-item>

        <div class="offer-submit-row">
          <el-button type="primary" :loading="submittingOffer" @click="submitOffer">
            提交供货意向
          </el-button>
        </div>
      </el-form>
    </el-card>

    <!-- 报价列表 -->
    <el-card v-if="detail" shadow="never" class="offers-card">
      <template #header>
        <div class="offers-header">
          <span class="section-title">全部报价（{{ offers.length }}）</span>
        </div>
      </template>

      <el-empty v-if="!offersLoading && offers.length === 0" description="暂无卖家报价" />

      <div v-loading="offersLoading" class="offers-list">
        <div v-for="offer in offers" :key="offer.id" class="offer-item">
          <div class="offer-top">
            <div class="offer-seller" @click="router.push(`/user/${offer.sellerId}`)">
              <el-avatar
                :size="34"
                :src="offer.sellerAvatar ? fileUrl(offer.sellerAvatar) : ''"
                icon="UserFilled"
              />
              <div>
                <div class="seller-name-row">
                  <span class="seller-name">{{ offer.sellerNickname || '校园卖家' }}</span>
                  <el-tag v-if="offer.sellerCampusVerified === 1" size="small" type="success" effect="plain">
                    已认证
                  </el-tag>
                </div>
                <div class="offer-time">{{ offer.createTime }}</div>
              </div>
            </div>

            <div v-if="offer.offerPrice != null && Number(offer.offerPrice) > 0" class="offer-price-box">
              <span class="offer-price-label">报价</span>
              <b class="offer-price">¥{{ Number(offer.offerPrice).toFixed(2) }}</b>
            </div>
          </div>

          <div class="offer-message">{{ offer.message }}</div>

          <div
            v-if="offer.itemId"
            class="linked-item-card"
            @click="router.push(`/market/item/${offer.itemId}`)"
          >
            <el-image :src="fileUrl(offer.itemCover)" fit="cover" class="linked-cover">
              <template #error><div class="cover-empty">无图</div></template>
            </el-image>
            <div class="linked-info">
              <div class="linked-title">{{ offer.itemTitle || `闲置商品 #${offer.itemId}` }}</div>
              <div class="linked-meta">
                <span v-if="offer.itemPrice != null" class="linked-price">
                  当前标价 ¥{{ Number(offer.itemPrice).toFixed(2) }}
                </span>
                <el-tag v-if="offer.itemStatus === 1" size="small" type="success" effect="plain">在售</el-tag>
              </div>
            </div>
            <span class="linked-go">查看商品 →</span>
          </div>

          <div class="offer-actions">
            <el-button
              v-if="userStore.userInfo?.id !== offer.sellerId"
              link
              type="primary"
              size="small"
              @click="messageUser(offer.sellerId, offer.itemId)"
            >
              私信卖家
            </el-button>
            <el-button
              v-if="canDeleteOffer(offer)"
              link
              type="danger"
              size="small"
              @click="handleDeleteOffer(offer)"
            >
              删除报价
            </el-button>
          </div>
        </div>
      </div>
    </el-card>

    <!-- 编辑求购弹窗 -->
    <el-dialog v-model="editVisible" title="编辑求购信息" width="560px">
      <el-form :model="editForm" label-width="92px">
        <el-form-item label="求购分类" required>
          <el-select v-model="editForm.categoryId" placeholder="请选择分类" style="width: 100%">
            <el-option v-for="cat in categories" :key="cat.id" :label="cat.name" :value="cat.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="求购标题" required>
          <el-input v-model="editForm.title" maxlength="100" show-word-limit />
        </el-form-item>
        <el-form-item label="详细要求">
          <el-input v-model="editForm.description" type="textarea" :rows="3" maxlength="1000" show-word-limit />
        </el-form-item>
        <el-form-item label="心理预期价">
          <el-input-number v-model="editForm.expectedPrice" :min="0" :precision="2" placeholder="选填，不填则显示私聊" style="width: 100%" />
        </el-form-item>
        <el-form-item label="期望地点">
          <el-input v-model="editForm.location" maxlength="64" />
        </el-form-item>
        <el-form-item label="参考图片">
          <div class="upload-row">
            <el-image
              v-if="editForm.referenceImage"
              :src="fileUrl(editForm.referenceImage)"
              fit="cover"
              class="preview-img"
            />
            <el-upload :show-file-list="false" accept="image/*" :http-request="handleUploadEditImage">
              <el-button size="small" plain :loading="uploadingEdit">
                {{ editForm.referenceImage ? '更换图片' : '上传参考图' }}
              </el-button>
            </el-upload>
            <el-button v-if="editForm.referenceImage" link type="danger" size="small" @click="editForm.referenceImage = ''">
              移除
            </el-button>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingEdit" @click="submitEdit">保存修改</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createWantedOffer,
  deleteWanted,
  deleteWantedOffer,
  getWantedDetail,
  listWantedOffers,
  updateWanted,
  updateWantedStatus
} from '@/api/wanted'
import { pageMyItems } from '@/api/item'
import { listEnabledCategories } from '@/api/category'
import { fileUrl, uploadFile } from '@/api/file'
import { useUserStore } from '@/store/user'
import { getWantedStatusInfo } from '@/utils/wanted'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const detail = ref(null)
const offersLoading = ref(false)
const offers = ref([])
const categories = ref([])
const mySaleItems = ref([])

const submittingOffer = ref(false)
const offerForm = reactive({
  itemId: undefined,
  message: ''
})

const editVisible = ref(false)
const savingEdit = ref(false)
const uploadingEdit = ref(false)
const editForm = reactive({
  categoryId: undefined,
  title: '',
  description: '',
  referenceImage: '',
  expectedPrice: undefined,
  location: ''
})

const isAdmin = computed(() => (userStore.roles || []).includes('ADMIN'))
const isOwner = computed(
  () => !!userStore.userInfo?.id && detail.value?.buyerId === userStore.userInfo.id
)
const canManage = computed(() => isOwner.value || isAdmin.value)
const myOffer = computed(() =>
  userStore.userInfo?.id
    ? offers.value.find(o => o.sellerId === userStore.userInfo.id) || null
    : null
)

function ensureLogin() {
  if (!userStore.token) {
    ElMessage.info('请先登录后再操作')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return false
  }
  return true
}

function messageUser(peerId, itemId) {
  if (!ensureLogin()) return
  if (userStore.userInfo?.id === peerId) {
    ElMessage.warning('不能给自己发送私信')
    return
  }
  const query = { tab: 'messages', peerId: String(peerId) }
  if (itemId) query.itemId = String(itemId)
  router.push({ path: '/messages', query })
}

async function loadDetail() {
  loading.value = true
  try {
    detail.value = await getWantedDetail(route.params.id)
  } finally {
    loading.value = false
  }
}

async function loadOffers() {
  offersLoading.value = true
  try {
    offers.value = (await listWantedOffers(route.params.id)) || []
  } finally {
    offersLoading.value = false
  }
}

async function loadMySaleItems() {
  if (!userStore.token) return
  try {
    const res = await pageMyItems({ page: 1, size: 50, status: 1 })
    mySaleItems.value = res?.records || []
  } catch {
    mySaleItems.value = []
  }
}

async function submitOffer() {
  if (!ensureLogin() || !detail.value) return
  if (!offerForm.message.trim()) {
    ElMessage.warning('请填写供货说明')
    return
  }
  const selectedItem = mySaleItems.value.find(i => i.id === offerForm.itemId)
  submittingOffer.value = true
  try {
    await createWantedOffer({
      wantedId: detail.value.id,
      itemId: offerForm.itemId || undefined,
      offerPrice: selectedItem?.price != null ? Number(selectedItem.price) : undefined,
      message: offerForm.message.trim()
    })
    ElMessage.success('供货意向已提交，已通知求购人')
    offerForm.itemId = undefined
    offerForm.message = ''
    await loadOffers()
  } finally {
    submittingOffer.value = false
  }
}

function canDeleteOffer(offer) {
  if (!userStore.token || !userStore.userInfo) return false
  const uid = userStore.userInfo.id
  return uid === offer.sellerId || uid === detail.value?.buyerId || isAdmin.value
}

async function handleDeleteOffer(offer) {
  await ElMessageBox.confirm('确定删除这条报价吗？', '删除确认', { type: 'warning' })
  await deleteWantedOffer(offer.id)
  ElMessage.success('报价已删除')
  await loadOffers()
}

function openEditDialog() {
  if (!detail.value) return
  editForm.categoryId = detail.value.categoryId
  editForm.title = detail.value.title || ''
  editForm.description = detail.value.description || ''
  editForm.referenceImage = detail.value.referenceImage || ''
  editForm.expectedPrice = detail.value.expectedPrice != null ? Number(detail.value.expectedPrice) : undefined
  editForm.location = detail.value.location || ''
  editVisible.value = true
}

async function handleUploadEditImage(option) {
  uploadingEdit.value = true
  try {
    editForm.referenceImage = await uploadFile(option.file)
    option.onSuccess?.(editForm.referenceImage)
  } catch (err) {
    option.onError?.(err)
  } finally {
    uploadingEdit.value = false
  }
}

async function submitEdit() {
  if (!detail.value) return
  if (!editForm.categoryId || !editForm.title.trim()) {
    ElMessage.warning('请填写分类和求购标题')
    return
  }
  savingEdit.value = true
  try {
    await updateWanted(detail.value.id, {
      categoryId: editForm.categoryId,
      title: editForm.title.trim(),
      description: editForm.description.trim() || undefined,
      referenceImage: editForm.referenceImage || undefined,
      expectedPrice: editForm.expectedPrice,
      location: editForm.location.trim() || undefined
    })
    ElMessage.success('求购信息已更新')
    editVisible.value = false
    await loadDetail()
  } finally {
    savingEdit.value = false
  }
}

async function changeStatus(status) {
  if (!detail.value) return
  const label = getWantedStatusInfo(status).label
  await ElMessageBox.confirm(`确认将求购状态更改为「${label}」吗？`, '状态确认', { type: 'info' })
  await updateWantedStatus(detail.value.id, status)
  ElMessage.success(`状态已更新为「${label}」`)
  await loadDetail()
}

async function handleDeleteWanted() {
  if (!detail.value) return
  await ElMessageBox.confirm('确认删除这条求购信息吗？删除后不可恢复。', '删除确认', { type: 'warning' })
  await deleteWanted(detail.value.id)
  ElMessage.success('已删除')
  router.push('/wanted')
}

onMounted(async () => {
  categories.value = (await listEnabledCategories()) || []
  await loadDetail()
  if (detail.value) {
    loadOffers()
    if (!isOwner.value && detail.value.status === 1) {
      loadMySaleItems()
    }
  }
})
</script>

<style scoped>
.wanted-detail-page {
  padding: 12px 20px;
}

.breadcrumb {
  margin-bottom: 12px;
}

.detail-card,
.offer-form-card,
.offers-card {
  border-radius: 10px;
  margin-bottom: 16px;
}

.detail-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 12px;
}

.tag-group,
.owner-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.detail-title {
  margin: 0 0 14px;
  font-size: 22px;
  color: #303133;
}

.budget-banner {
  padding: 12px 16px;
  background: #fff5f5;
  border-radius: 8px;
  margin-bottom: 16px;
  display: flex;
  align-items: baseline;
  gap: 6px;
}

.budget-label {
  font-size: 13px;
  color: #606266;
}

.budget-value {
  font-size: 22px;
  font-weight: 700;
  color: #f56c6c;
}

.info-table {
  margin-bottom: 18px;
}

.desc-block h3 {
  margin: 0 0 8px;
  font-size: 15px;
  color: #303133;
}

.desc-text {
  margin: 0;
  line-height: 1.8;
  color: #606266;
  white-space: pre-wrap;
}

.ref-image-wrap {
  margin-top: 12px;
}

.ref-label {
  font-size: 13px;
  color: #909399;
  margin-bottom: 6px;
}

.ref-image {
  width: 140px;
  height: 140px;
  border-radius: 8px;
}

.buyer-card {
  margin: 0 0 16px;
  padding: 12px 16px;
  background: #f8fafc;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
}

.buyer-card-left {
  display: flex;
  align-items: center;
  gap: 12px;
  cursor: pointer;
}

.buyer-name-row,
.seller-name-row {
  display: flex;
  align-items: center;
  gap: 6px;
}

.buyer-name,
.seller-name {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.buyer-card-left:hover .buyer-name,
.offer-seller:hover .seller-name {
  color: #409eff;
}

.buyer-hint {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}

.section-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.guest-tip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  background: #f5f7fa;
  border-radius: 8px;
  color: #606266;
}

.offer-submit-row {
  display: flex;
  justify-content: flex-end;
}

.offers-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-height: 100px;
}

.offer-item {
  padding: 14px 16px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  background: #fff;
}

.offer-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.offer-seller {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
}

.offer-time {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}

.offer-price-box {
  display: flex;
  align-items: baseline;
  gap: 6px;
}

.offer-price-label {
  font-size: 12px;
  color: #909399;
}

.offer-price {
  font-size: 20px;
  color: #f56c6c;
}

.offer-message {
  margin-top: 10px;
  font-size: 14px;
  line-height: 1.6;
  color: #303133;
  white-space: pre-wrap;
}

.linked-item-card {
  margin-top: 10px;
  padding: 8px 12px;
  border-radius: 8px;
  background: #f8fafc;
  border: 1px solid #e4e7ed;
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
}

.linked-item-card:hover {
  border-color: #409eff;
}

.linked-cover {
  width: 44px;
  height: 44px;
  border-radius: 6px;
  flex-shrink: 0;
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

.linked-info {
  flex: 1;
  min-width: 0;
}

.linked-title {
  font-size: 13px;
  font-weight: 600;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.linked-meta {
  margin-top: 2px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.linked-price {
  font-size: 12px;
  font-weight: 600;
  color: #f56c6c;
}

.linked-go {
  font-size: 12px;
  color: #409eff;
  flex-shrink: 0;
}

.offer-actions {
  margin-top: 8px;
  display: flex;
  justify-content: flex-end;
  gap: 12px;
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
