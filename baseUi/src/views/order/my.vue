<template>
  <div class="page-container">
    <el-card shadow="never">
      <el-tabs v-model="activeTab" @tab-change="onTabChange">
        <el-tab-pane label="我买到的" name="bought" />
        <el-tab-pane label="我卖出的" name="sold" />
      </el-tabs>

      <div class="toolbar">
        <el-input
          v-model="query.orderNo"
          placeholder="订单号"
          clearable
          style="width: 200px"
          @keyup.enter="handleSearch"
        />
        <el-input
          v-model="query.keyword"
          placeholder="搜索商品标题"
          clearable
          style="width: 200px"
          @keyup.enter="handleSearch"
        />
        <el-select
          v-model="query.status"
          placeholder="订单状态"
          clearable
          style="width: 140px"
          @change="handleSearch"
        >
          <el-option
            v-for="opt in ORDER_STATUS_OPTIONS"
            :key="opt.value"
            :label="opt.label"
            :value="opt.value"
          />
        </el-select>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button @click="resetQuery">重置</el-button>
      </div>

      <el-table :data="list" v-loading="loading" border>
        <el-table-column label="订单商品" min-width="280">
          <template #default="{ row }">
            <div class="order-item-cell">
              <el-image :src="fileUrl(row.itemCover)" fit="cover" class="cover-img" />
              <div class="item-meta">
                <div class="order-no-line">
                  <span class="order-no">{{ row.orderNo }}</span>
                </div>
                <div class="item-title">{{ row.itemTitle }}</div>
                <div class="sub-line">
                  {{ activeTab === 'bought' ? `卖家：${row.sellerNickname || '-'}` : `买家：${row.buyerNickname || '-'}` }}
                </div>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="应付金额" width="130">
          <template #default="{ row }">
            <b>¥{{ formatMoney(row.payAmount) }}</b>
          </template>
        </el-table-column>

        <el-table-column label="订单状态" width="150">
          <template #default="{ row }">
            <el-tag :type="getOrderStatusInfo(row.status).type">
              {{ getOrderStatusInfo(row.status).label }}
            </el-tag>
            <div v-if="row.status === 0 && row.expireTime" class="countdown-text">
              剩余 {{ formatExpireCountdown(row.expireTime, nowMs) }}
            </div>
          </template>
        </el-table-column>

        <el-table-column label="支付状态" width="120">
          <template #default="{ row }">
            <el-tag size="small" :type="getPayStatusInfo(row.payStatus).type">
              {{ getPayStatusInfo(row.payStatus).label }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="createTime" label="下单时间" width="170" />

        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <div class="action-group">
              <!-- 买家视角操作 -->
              <template v-if="activeTab === 'bought'">
                <el-button
                  v-if="row.status === 0 && row.needPay"
                  type="primary"
                  size="small"
                  @click="handlePay(row)"
                >去支付</el-button>
                <el-button
                  v-if="row.status === 2"
                  type="success"
                  size="small"
                  @click="handleConfirmReceive(row)"
                >确认收货</el-button>
                <el-button
                  v-if="row.status === 0 || row.status === 1"
                  type="danger"
                  link
                  size="small"
                  @click="handleCancel(row)"
                >{{ row.status === 1 ? '取消并退款' : '取消订单' }}</el-button>
              </template>

              <!-- 卖家视角操作 -->
              <template v-else>
                <el-button
                  v-if="row.status === 1"
                  type="primary"
                  size="small"
                  @click="handleDeliver(row)"
                >确认交付/发货</el-button>
                <el-button
                  v-if="row.status === 1"
                  type="danger"
                  link
                  size="small"
                  @click="handleCancel(row)"
                >取消并退款</el-button>
              </template>

              <el-button
                v-if="row.status === 0"
                link
                type="info"
                size="small"
                @click="handleSync(row)"
              >同步状态</el-button>
              <el-button link type="primary" size="small" @click="openDetail(row)">详情</el-button>
            </div>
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

    <OrderDetailDrawer
      v-model="detailVisible"
      :order-no="detailOrderNo"
      @updated="load"
    />
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  cancelOrder,
  confirmReceiveOrder,
  deliverOrder,
  getBoughtOrders,
  getSoldOrders
} from '@/api/order'
import { initiateAlipayPay, submitAlipayForm, syncAlipayStatus } from '@/api/pay'
import { fileUrl } from '@/api/file'
import OrderDetailDrawer from '@/components/order/OrderDetailDrawer.vue'
import {
  ORDER_STATUS_OPTIONS,
  formatExpireCountdown,
  formatMoney,
  getOrderStatusInfo,
  getPayStatusInfo
} from '@/utils/order'

const route = useRoute()

const activeTab = ref(route.query.tab === 'sold' ? 'sold' : 'bought')
const loading = ref(false)
const list = ref([])
const total = ref(0)
const nowMs = ref(Date.now())
let countdownTimer = null

const query = reactive({
  page: 1,
  size: 10,
  orderNo: route.query.orderNo ? String(route.query.orderNo) : '',
  keyword: '',
  status: undefined
})

const detailVisible = ref(false)
const detailOrderNo = ref('')

async function load() {
  loading.value = true
  try {
    const fetcher = activeTab.value === 'bought' ? getBoughtOrders : getSoldOrders
    const data = await fetcher(query)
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
  query.orderNo = ''
  query.keyword = ''
  query.status = undefined
  handleSearch()
}

function onTabChange() {
  query.page = 1
  load()
}

async function handlePay(row) {
  const res = await initiateAlipayPay(row.orderNo, 'PAGE')
  submitAlipayForm(res.formHtml)
}

function openDetail(row) {
  detailOrderNo.value = row.orderNo
  detailVisible.value = true
}

async function handleSync(row) {
  await syncAlipayStatus(row.orderNo)
  ElMessage.success('订单状态已同步')
  load()
}

async function handleCancel(row) {
  const { value: reason } = await ElMessageBox.prompt(
    row.status === 1
      ? '取消后已支付金额将原路全额退款。请输入取消原因（选填）：'
      : '确定要取消该订单吗？请输入取消原因（选填）：',
    '取消订单',
    {
      confirmButtonText: '确定取消',
      cancelButtonText: '再想想',
      inputPlaceholder: '例如：计划有变，暂不购买'
    }
  )
  await cancelOrder(row.orderNo, reason ? { reason } : {})
  ElMessage.success('订单已取消')
  load()
}

async function handleDeliver(row) {
  await ElMessageBox.confirm('确认已将商品交付或发货给买家吗？', '确认交付', {
    type: 'info'
  })
  await deliverOrder(row.orderNo)
  ElMessage.success('已确认交付')
  load()
}

async function handleConfirmReceive(row) {
  await ElMessageBox.confirm('确认已收到商品并完成验货吗？', '确认收货', {
    type: 'success'
  })
  await confirmReceiveOrder(row.orderNo)
  ElMessage.success('交易已完成')
  load()
}

onMounted(() => {
  load()
  countdownTimer = setInterval(() => {
    nowMs.value = Date.now()
  }, 1000)
})

onBeforeUnmount(() => {
  if (countdownTimer) clearInterval(countdownTimer)
})
</script>

<style scoped>
.toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 16px;
}

.order-item-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}

.cover-img {
  width: 64px;
  height: 64px;
  border-radius: 6px;
  flex-shrink: 0;
}

.item-meta {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.order-no-line {
  display: flex;
  align-items: center;
  gap: 6px;
}

.order-no {
  font-size: 12px;
  color: #909399;
}

.item-title {
  font-weight: 600;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.sub-line {
  font-size: 12px;
  color: #909399;
}

.countdown-text {
  margin-top: 4px;
  font-size: 12px;
  color: #e6a23c;
}

.action-group {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
}

.pagination-wrapper {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
