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
              <el-tag type="warning" effect="dark">二手闲置</el-tag>
              <el-tag type="info" plain>{{ detail.categoryName || '未分类' }}</el-tag>
              <el-tag v-if="detail.conditionLevel" plain>{{ detail.conditionLevel }}</el-tag>
            </div>

            <h1 class="title">{{ detail.title }}</h1>

            <div class="price-box">
              <div class="price-main">
                <span class="currency">¥</span>
                <span class="amount">{{ formatPrice(detail.price) }}</span>
                <span v-if="detail.originalPrice" class="original-price">
                  原价 ¥{{ formatPrice(detail.originalPrice) }}
                </span>
              </div>
            </div>

            <el-descriptions :column="2" border class="info-table">
              <el-descriptions-item label="卖家">
                {{ detail.sellerNickname || '校园用户' }}
              </el-descriptions-item>
              <el-descriptions-item label="交易/自提地点">
                {{ detail.location || '校内协商' }}
              </el-descriptions-item>
              <el-descriptions-item label="库存数量">{{ detail.stock }}</el-descriptions-item>
              <el-descriptions-item label="浏览热度">{{ detail.viewCount || 0 }} 次</el-descriptions-item>
            </el-descriptions>

            <div class="action-bar">
              <el-button
                type="primary"
                size="large"
                :disabled="detail.stock <= 0 || detail.status !== 1"
                @click="handleOrderClick"
              >
                {{ detail.stock <= 0 || detail.status !== 1 ? '暂不可下单' : '立即购买' }}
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

    <!-- 创建订单弹窗 -->
    <el-dialog v-model="orderDialogVisible" title="确认购买信息" width="500px">
      <el-form v-if="detail" :model="orderForm" label-width="88px">
        <el-form-item label="商品名称">
          <b>{{ detail.title }}</b>
        </el-form-item>

        <el-form-item label="商品售价">
          <b class="cost-highlight">¥{{ formatPrice(detail.price) }}</b>
        </el-form-item>

        <el-form-item label="联系人" required>
          <el-input v-model="orderForm.contactName" placeholder="请输入联系人姓名" maxlength="32" />
        </el-form-item>

        <el-form-item label="联系电话" required>
          <el-input v-model="orderForm.contactPhone" placeholder="请输入手机号或联系方式" maxlength="20" />
        </el-form-item>

        <el-form-item label="交易备注">
          <el-input
            v-model="orderForm.remark"
            type="textarea"
            :rows="2"
            maxlength="200"
            show-word-limit
            placeholder="例如：今晚7点东区图书馆门口面交"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="orderDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submittingOrder" @click="submitCreateOrder">
          提交订单
        </el-button>
      </template>
    </el-dialog>

    <!-- 下单成功：支付引导弹窗 -->
    <el-dialog
      v-model="payGuideVisible"
      title="订单已创建，请完成支付"
      width="440px"
      :close-on-click-modal="false"
    >
      <div v-if="createdOrder" class="pay-guide-body">
        <el-alert
          type="success"
          :closable="false"
          show-icon
          :title="`订单号：${createdOrder.orderNo}`"
        />
        <div class="guide-info">
          <div>商品：{{ createdOrder.itemTitle }}</div>
          <div>
            应付金额：<b class="cost-highlight">¥{{ formatPrice(createdOrder.payAmount) }}</b>
          </div>
        </div>
        <div class="guide-actions">
          <el-button
            v-if="createdOrder.needPay"
            type="primary"
            :loading="paying"
            @click="handleGoAlipay"
          >
            前往支付宝收银台付款
          </el-button>
          <el-button @click="goMyOrders">查看我的订单</el-button>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getItemDetail } from '@/api/item'
import { fileUrl } from '@/api/file'
import { createOrder } from '@/api/order'
import { initiateAlipayPay, submitAlipayForm } from '@/api/pay'
import { useUserStore } from '@/store/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const detail = ref(null)

const orderDialogVisible = ref(false)
const submittingOrder = ref(false)
const payGuideVisible = ref(false)
const paying = ref(false)
const createdOrder = ref(null)

const orderForm = reactive({
  contactName: '',
  contactPhone: '',
  remark: ''
})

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
  if (userStore.userInfo?.id && detail.value?.sellerId === userStore.userInfo.id) {
    ElMessage.warning('不能购买自己发布的商品')
    return
  }
  orderForm.contactName = userStore.userInfo?.nickname || userStore.userInfo?.username || ''
  orderForm.contactPhone = userStore.userInfo?.phone || ''
  orderForm.remark = ''
  orderDialogVisible.value = true
}

async function submitCreateOrder() {
  if (!detail.value) return
  if (!orderForm.contactName.trim()) {
    ElMessage.warning('请填写联系人姓名')
    return
  }
  if (!orderForm.contactPhone.trim()) {
    ElMessage.warning('请填写联系电话')
    return
  }

  submittingOrder.value = true
  try {
    createdOrder.value = await createOrder({
      itemId: detail.value.id,
      contactName: orderForm.contactName.trim(),
      contactPhone: orderForm.contactPhone.trim(),
      remark: orderForm.remark.trim()
    })
    orderDialogVisible.value = false
    payGuideVisible.value = true
    ElMessage.success('下单成功，请在 15 分钟内完成支付')
  } finally {
    submittingOrder.value = false
  }
}

async function handleGoAlipay() {
  if (!createdOrder.value?.orderNo) return
  paying.value = true
  try {
    const res = await initiateAlipayPay(createdOrder.value.orderNo, 'PAGE')
    submitAlipayForm(res.formHtml)
  } finally {
    paying.value = false
  }
}

function goMyOrders() {
  payGuideVisible.value = false
  router.push(`/profile/orders?orderNo=${createdOrder.value?.orderNo || ''}`)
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

.original-price {
  margin-left: 12px;
  color: #909399;
  font-size: 13px;
  text-decoration: line-through;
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

.cost-highlight {
  color: #f56c6c;
  font-size: 16px;
}

.pay-guide-body {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.guide-info {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 12px 14px;
  background: #f5f7fa;
  border-radius: 8px;
  color: #303133;
}

.guide-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  justify-content: flex-end;
}
</style>
