<template>
  <div class="pay-result-page">
    <el-card v-loading="loading" shadow="never" class="result-card">
      <el-empty v-if="!loading && !orderNo" description="缺少订单号参数，无法查询支付结果">
        <el-button type="primary" @click="goOrders">前往我的订单</el-button>
      </el-empty>

      <template v-else-if="order">
        <el-result
          :icon="resultView.icon"
          :title="resultView.title"
          :sub-title="resultView.subTitle"
        >
          <template #extra>
            <div class="extra-actions">
              <el-button
                v-if="order.needPay"
                type="primary"
                size="large"
                :loading="paying"
                @click="handleRetryPay"
              >
                继续支付
              </el-button>
              <el-button :loading="loading" @click="syncStatus">刷新同步状态</el-button>
              <el-button type="primary" plain @click="goOrders">查看我的订单</el-button>
              <el-button @click="router.push('/market')">返回闲置广场</el-button>
            </div>
          </template>
        </el-result>

        <el-descriptions :column="2" border class="summary-table">
          <el-descriptions-item label="订单编号">{{ order.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="商品名称">{{ order.itemTitle }}</el-descriptions-item>
          <el-descriptions-item label="订单状态">
            <el-tag :type="statusInfo.type">{{ statusInfo.label }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="支付状态">
            <el-tag :type="payInfo.type">{{ payInfo.label }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="实付金额">
            ¥{{ formatMoney(order.payAmount) }}
          </el-descriptions-item>
          <el-descriptions-item label="支付时间">{{ order.payTime || '-' }}</el-descriptions-item>
          <el-descriptions-item label="支付宝交易号" :span="2">
            {{ order.payTradeNo || '-' }}
          </el-descriptions-item>
        </el-descriptions>
      </template>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { initiateAlipayPay, submitAlipayForm, syncAlipayStatus } from '@/api/pay'
import {
  formatMoney,
  getOrderStatusInfo,
  getPayStatusInfo
} from '@/utils/order'

const route = useRoute()
const router = useRouter()

const orderNo = computed(() => String(route.query.orderNo || '').trim())
const loading = ref(false)
const paying = ref(false)
const order = ref(null)

const statusInfo = computed(() => getOrderStatusInfo(order.value?.status))
const payInfo = computed(() => getPayStatusInfo(order.value?.payStatus))

const resultView = computed(() => {
  if (!order.value) {
    return { icon: 'info', title: '正在查询支付结果...', subTitle: '' }
  }
  if (order.value.payStatus === 1) {
    return {
      icon: 'success',
      title: '支付成功',
      subTitle:
        order.value.status === 1
          ? '订单已进入待交付状态，请联系卖家完成当面交付或发货。'
          : '订单状态已同步更新。'
    }
  }
  if (order.value.status === 5) {
    return {
      icon: 'info',
      title: '订单已取消',
      subTitle: order.value.cancelReason || '该订单已关闭。'
    }
  }
  return {
    icon: 'warning',
    title: '暂未检测到支付成功',
    subTitle: '如果您刚刚完成付款，请稍等片刻后点击“刷新同步状态”。'
  }
})

async function syncStatus() {
  if (!orderNo.value) return
  loading.value = true
  try {
    order.value = await syncAlipayStatus(orderNo.value)
  } finally {
    loading.value = false
  }
}

async function handleRetryPay() {
  if (!order.value?.orderNo) return
  paying.value = true
  try {
    const res = await initiateAlipayPay(order.value.orderNo, 'PAGE')
    submitAlipayForm(res.formHtml)
  } catch (err) {
    ElMessage.error(err?.message || '发起支付失败')
  } finally {
    paying.value = false
  }
}

function goOrders() {
  router.push('/profile/orders')
}

onMounted(() => {
  if (orderNo.value) {
    syncStatus()
  }
})
</script>

<style scoped>
.pay-result-page {
  padding: 20px;
}

.result-card {
  max-width: 820px;
  margin: 0 auto;
  border-radius: 10px;
}

.extra-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 10px;
}

.summary-table {
  margin-top: 12px;
}
</style>
