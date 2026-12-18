<template>
  <div class="page-container">
    <el-card shadow="never">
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
        <el-table-column label="订单商品" min-width="260">
          <template #default="{ row }">
            <div class="order-item-cell">
              <el-image :src="fileUrl(row.itemCover)" fit="cover" class="cover-img" />
              <div class="item-meta">
                <div class="order-no">{{ row.orderNo }}</div>
                <div class="item-title">{{ row.itemTitle }}</div>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="交易双方" width="160">
          <template #default="{ row }">
            <div>买：{{ row.buyerNickname || `用户#${row.buyerId}` }}</div>
            <div class="text-muted">卖：{{ row.sellerNickname || `用户#${row.sellerId}` }}</div>
          </template>
        </el-table-column>

        <el-table-column label="订单金额" width="130">
          <template #default="{ row }">
            <b>¥{{ formatMoney(row.payAmount) }}</b>
          </template>
        </el-table-column>

        <el-table-column label="订单状态" width="120">
          <template #default="{ row }">
            <el-tag :type="getOrderStatusInfo(row.status).type">
              {{ getOrderStatusInfo(row.status).label }}
            </el-tag>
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

        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <div class="action-group">
              <el-button link type="primary" size="small" @click="openDetail(row)">详情</el-button>
              <el-button link type="info" size="small" @click="handleSync(row)">同步状态</el-button>
              <el-button
                v-if="row.status === 1"
                link
                type="success"
                size="small"
                @click="handleDeliver(row)"
              >代为交付</el-button>
              <el-button
                v-if="row.status === 0 || row.status === 1"
                link
                type="danger"
                size="small"
                @click="handleCancel(row)"
              >关闭订单</el-button>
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
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { cancelOrder, deliverOrder, getAdminOrders } from '@/api/order'
import { syncAlipayStatus } from '@/api/pay'
import { fileUrl } from '@/api/file'
import OrderDetailDrawer from '@/components/order/OrderDetailDrawer.vue'
import {
  ORDER_STATUS_OPTIONS,
  formatMoney,
  getOrderStatusInfo,
  getPayStatusInfo
} from '@/utils/order'

const loading = ref(false)
const list = ref([])
const total = ref(0)

const query = reactive({
  page: 1,
  size: 10,
  orderNo: '',
  keyword: '',
  status: undefined
})

const detailVisible = ref(false)
const detailOrderNo = ref('')

async function load() {
  loading.value = true
  try {
    const data = await getAdminOrders(query)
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

function openDetail(row) {
  detailOrderNo.value = row.orderNo
  detailVisible.value = true
}

async function handleSync(row) {
  await syncAlipayStatus(row.orderNo)
  ElMessage.success('支付宝状态同步成功')
  load()
}

async function handleDeliver(row) {
  await ElMessageBox.confirm('确认代为标记该订单为已交付状态吗？', '管理员操作', {
    type: 'info'
  })
  await deliverOrder(row.orderNo)
  ElMessage.success('已标记交付')
  load()
}

async function handleCancel(row) {
  const { value: reason } = await ElMessageBox.prompt(
    '关闭订单将自动触发原路退款，请输入关闭原因（选填）：',
    '管理员关闭订单',
    {
      confirmButtonText: '确定关闭',
      cancelButtonText: '取消',
      inputPlaceholder: '例如：管理员介入关闭'
    }
  )
  await cancelOrder(row.orderNo, reason ? { reason } : {})
  ElMessage.success('订单已关闭')
  load()
}

onMounted(load)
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
  width: 56px;
  height: 56px;
  border-radius: 6px;
  flex-shrink: 0;
}

.item-meta {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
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

.text-muted {
  font-size: 12px;
  color: #909399;
}

.action-group {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.pagination-wrapper {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
