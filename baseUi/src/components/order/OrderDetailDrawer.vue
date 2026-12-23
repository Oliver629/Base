<template>
  <el-drawer
    :model-value="modelValue"
    title="订单详情"
    size="540px"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <div v-loading="loading" class="detail-drawer">
      <template v-if="order">
        <div class="header-card">
          <div class="header-top">
            <span class="order-no">{{ order.orderNo }}</span>
            <el-tag :type="statusInfo.type" effect="dark">{{ statusInfo.label }}</el-tag>
          </div>
          <div v-if="order.status === 0 && countdownText" class="countdown-tip">
            支付剩余时间：<b>{{ countdownText }}</b>（超时将自动关闭订单）
          </div>
        </div>

        <div class="item-card">
          <el-image :src="fileUrl(order.itemCover)" fit="cover" class="item-cover" />
          <div class="item-info">
            <div class="item-title">{{ order.itemTitle }}</div>
            <div class="item-meta">
              <span>商品单价：¥{{ formatMoney(order.unitPrice) }}</span>
            </div>
          </div>
        </div>

        <el-descriptions title="金额与支付状态" :column="2" border size="small" class="section">
          <el-descriptions-item label="应付金额">
            <b class="money">¥{{ formatMoney(order.payAmount) }}</b>
          </el-descriptions-item>
          <el-descriptions-item label="支付状态">
            <el-tag size="small" :type="payInfo.type">{{ payInfo.label }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="订单总额">
            ¥{{ formatMoney(order.totalAmount) }}
          </el-descriptions-item>
          <el-descriptions-item label="支付宝交易号">
            {{ order.payTradeNo || '-' }}
          </el-descriptions-item>
          <el-descriptions-item v-if="Number(order.refundAmount) > 0" label="退款金额">
            ¥{{ formatMoney(order.refundAmount) }}
          </el-descriptions-item>
          <el-descriptions-item v-if="order.refundTime" label="退款时间">
            {{ order.refundTime }}
          </el-descriptions-item>
        </el-descriptions>

        <el-descriptions title="交易双方与联系信息" :column="2" border size="small" class="section">
          <el-descriptions-item label="买家">
            {{ order.buyerNickname || `用户#${order.buyerId}` }}
          </el-descriptions-item>
          <el-descriptions-item label="卖家">
            {{ order.sellerNickname || `用户#${order.sellerId}` }}
          </el-descriptions-item>
          <el-descriptions-item label="联系人">{{ order.contactName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="联系电话">{{ order.contactPhone || '-' }}</el-descriptions-item>
          <el-descriptions-item label="下单备注" :span="2">
            {{ order.remark || '无' }}
          </el-descriptions-item>
        </el-descriptions>

        <el-descriptions title="流程时间线" :column="2" border size="small" class="section">
          <el-descriptions-item label="创建时间">{{ order.createTime || '-' }}</el-descriptions-item>
          <el-descriptions-item label="支付时间">{{ order.payTime || '-' }}</el-descriptions-item>
          <el-descriptions-item label="交付时间">{{ order.deliverTime || '-' }}</el-descriptions-item>
          <el-descriptions-item label="完成时间">{{ order.finishTime || '-' }}</el-descriptions-item>
          <el-descriptions-item label="取消时间">{{ order.cancelTime || '-' }}</el-descriptions-item>
          <el-descriptions-item v-if="order.cancelReason" label="取消原因" :span="2">
            {{ order.cancelReason }}
          </el-descriptions-item>
        </el-descriptions>

        <div v-if="order.status === 4" class="review-section">
          <div class="review-section-title">双向交易评价</div>

          <div class="review-card">
            <div class="review-role-label">{{ buyerReviewTitle }}</div>
            <template v-if="reviewPair?.buyerReview">
              <div class="review-top">
                <div class="review-left">
                  <span class="reviewer-name">{{ reviewPair.buyerReview.reviewerNickname || order.buyerNickname || '买家' }}</span>
                  <el-rate :model-value="reviewPair.buyerReview.rating" disabled size="small" />
                </div>
                <span class="review-time">{{ reviewPair.buyerReview.createTime }}</span>
              </div>
              <div class="review-content">{{ reviewPair.buyerReview.content }}</div>
            </template>
            <div v-else class="review-empty-inline">{{ isBuyer ? '我暂未评价' : '买家暂未评价' }}</div>
          </div>

          <div class="review-card">
            <div class="review-role-label">{{ sellerReviewTitle }}</div>
            <template v-if="reviewPair?.sellerReview">
              <div class="review-top">
                <div class="review-left">
                  <span class="reviewer-name">{{ reviewPair.sellerReview.reviewerNickname || order.sellerNickname || '卖家' }}</span>
                  <el-rate :model-value="reviewPair.sellerReview.rating" disabled size="small" />
                </div>
                <span class="review-time">{{ reviewPair.sellerReview.createTime }}</span>
              </div>
              <div class="review-content">{{ reviewPair.sellerReview.content }}</div>
            </template>
            <div v-else class="review-empty-inline">{{ isSeller ? '我暂未评价' : '卖家暂未评价' }}</div>
          </div>
        </div>

        <div class="drawer-actions">
          <el-button :loading="syncing" @click="handleSync">同步支付宝状态</el-button>
          <el-button type="primary" plain @click="emit('update:modelValue', false)">关闭</el-button>
        </div>
      </template>
    </div>
  </el-drawer>
</template>

<script setup>
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { getOrderDetail } from '@/api/order'
import { getOrderReview } from '@/api/review'
import { syncAlipayStatus } from '@/api/pay'
import { fileUrl } from '@/api/file'
import { useUserStore } from '@/store/user'
import {
  formatExpireCountdown,
  formatMoney,
  getOrderStatusInfo,
  getPayStatusInfo
} from '@/utils/order'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  orderNo: { type: String, default: '' }
})

const emit = defineEmits(['update:modelValue', 'updated'])
const userStore = useUserStore()

const loading = ref(false)
const syncing = ref(false)
const order = ref(null)
const reviewPair = ref(null)
const nowMs = ref(Date.now())
let timer = null

const isBuyer = computed(
  () => !!userStore.userInfo?.id && order.value?.buyerId === userStore.userInfo.id
)
const isSeller = computed(
  () => !!userStore.userInfo?.id && order.value?.sellerId === userStore.userInfo.id
)
const buyerReviewTitle = computed(() => {
  if (isBuyer.value) return '我评价卖家'
  if (isSeller.value) return '买家评价我'
  return '买家评价卖家'
})
const sellerReviewTitle = computed(() => {
  if (isBuyer.value) return '卖家评价我'
  if (isSeller.value) return '我评价买家'
  return '卖家评价买家'
})

const statusInfo = computed(() => getOrderStatusInfo(order.value?.status))
const payInfo = computed(() => getPayStatusInfo(order.value?.payStatus))
const countdownText = computed(() => formatExpireCountdown(order.value?.expireTime, nowMs.value))

async function loadDetail() {
  if (!props.orderNo) return
  loading.value = true
  reviewPair.value = null
  try {
    order.value = await getOrderDetail(props.orderNo)
    if (order.value?.status === 4) {
      try {
        reviewPair.value = (await getOrderReview(props.orderNo)) || null
      } catch {
        reviewPair.value = null
      }
    }
  } finally {
    loading.value = false
  }
}

async function handleSync() {
  if (!props.orderNo) return
  syncing.value = true
  try {
    order.value = await syncAlipayStatus(props.orderNo)
    ElMessage.success('状态已同步')
    emit('updated', order.value)
  } finally {
    syncing.value = false
  }
}

watch(
  () => [props.modelValue, props.orderNo],
  ([visible]) => {
    if (visible) {
      loadDetail()
      if (!timer) {
        timer = setInterval(() => {
          nowMs.value = Date.now()
        }, 1000)
      }
    } else if (timer) {
      clearInterval(timer)
      timer = null
    }
  }
)

onBeforeUnmount(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.detail-drawer {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.header-card {
  padding: 14px 16px;
  background: #f5f7fa;
  border-radius: 8px;
}

.header-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.order-no {
  font-weight: 700;
  color: #303133;
}

.countdown-tip {
  margin-top: 8px;
  font-size: 13px;
  color: #e6a23c;
}

.item-card {
  display: flex;
  gap: 12px;
  padding: 12px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
}

.item-cover {
  width: 76px;
  height: 76px;
  border-radius: 6px;
  flex-shrink: 0;
}

.item-info {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.item-title {
  font-weight: 600;
  color: #303133;
}

.item-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #606266;
}

.section {
  margin-top: 4px;
}

.money {
  color: #f56c6c;
}

.drawer-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 6px;
}

.review-section {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.review-section-title {
  font-size: 14px;
  font-weight: 700;
  color: #303133;
}

.review-card {
  padding: 12px 14px;
  background: #f8fafc;
  border: 1px solid #ebeef5;
  border-radius: 8px;
}

.review-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.review-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.reviewer-name {
  font-size: 13px;
  font-weight: 600;
  color: #303133;
}

.review-time {
  font-size: 12px;
  color: #909399;
}

.review-content {
  margin-top: 8px;
  font-size: 13px;
  line-height: 1.6;
  color: #303133;
  white-space: pre-wrap;
  word-break: break-word;
}

.review-role-label {
  font-size: 12px;
  font-weight: 600;
  color: #409eff;
  margin-bottom: 6px;
}

.review-empty-inline {
  font-size: 13px;
  color: #909399;
}
</style>
