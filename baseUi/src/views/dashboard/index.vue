<template>
  <div v-loading="loading" class="page-container dashboard-page">
    <!-- 顶部 4 张核心指标卡 -->
    <el-row :gutter="16" class="kpi-row">
      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="never" class="kpi-card">
          <div class="kpi-head">
            <span class="kpi-label">注册用户数</span>
            <el-icon class="kpi-icon user"><User /></el-icon>
          </div>
          <div class="kpi-value">{{ stats.userCount }}</div>
          <div class="kpi-sub">平台累计注册用户</div>
        </el-card>
      </el-col>

      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="never" class="kpi-card">
          <div class="kpi-head">
            <span class="kpi-label">在售 / 总商品数</span>
            <el-icon class="kpi-icon item"><Goods /></el-icon>
          </div>
          <div class="kpi-value">
            {{ stats.onSaleItemCount }}
            <span class="kpi-slash">/ {{ stats.totalItemCount }}</span>
          </div>
          <div class="kpi-sub">当前正在上架销售的商品占比</div>
        </el-card>
      </el-col>

      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="never" class="kpi-card">
          <div class="kpi-head">
            <span class="kpi-label">累计 / 已付款订单</span>
            <el-icon class="kpi-icon order"><Tickets /></el-icon>
          </div>
          <div class="kpi-value">
            {{ stats.totalOrderCount }}
            <span class="kpi-slash">/ {{ stats.paidOrderCount }}</span>
          </div>
          <div class="kpi-sub">已完成订单：{{ stats.completedOrderCount }} 笔</div>
        </el-card>
      </el-col>

      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="never" class="kpi-card">
          <div class="kpi-head">
            <span class="kpi-label">平台成交总额 (GMV)</span>
            <el-icon class="kpi-icon gmv"><Money /></el-icon>
          </div>
          <div class="kpi-value gmv-text">¥{{ formatMoney(stats.totalGmv) }}</div>
          <div class="kpi-sub">有效交易累计成交金额</div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 近 7 天订单量与成交额趋势 -->
    <el-card shadow="never" class="chart-card">
      <template #header>
        <div class="card-header">
          <span class="card-title">近 7 天订单量与成交额趋势</span>
          <div class="trend-legend">
            <span class="legend-item">
              <i class="dot bar-dot" /> 成交额 (¥)
            </span>
            <span class="legend-item">
              <i class="dot line-dot" /> 订单量 (笔)
            </span>
          </div>
        </div>
      </template>

      <el-empty v-if="!stats.dailyTrends.length" description="暂无趋势数据" />
      <div v-else class="trend-chart-wrap">
        <svg viewBox="0 0 760 250" class="trend-svg" preserveAspectRatio="xMidYMid meet">
          <!-- 水平网格线 -->
          <g v-for="tick in 4" :key="tick">
            <line
              x1="56"
              :y1="30 + (tick - 1) * 55"
              x2="710"
              :y2="30 + (tick - 1) * 55"
              stroke="#ebeef5"
              stroke-dasharray="4 4"
            />
          </g>
          <line x1="56" y1="195" x2="710" y2="195" stroke="#dcdfe6" />

          <!-- 左侧 Y 轴刻度（成交额） -->
          <text x="48" y="34" text-anchor="end" class="axis-text">¥{{ formatShortMoney(maxTrendAmount) }}</text>
          <text x="48" y="116" text-anchor="end" class="axis-text">¥{{ formatShortMoney(maxTrendAmount / 2) }}</text>
          <text x="48" y="198" text-anchor="end" class="axis-text">¥0</text>

          <!-- 右侧 Y 轴刻度（订单量） -->
          <text x="718" y="34" text-anchor="start" class="axis-text">{{ maxTrendCount }}笔</text>
          <text x="718" y="116" text-anchor="start" class="axis-text">{{ Math.round(maxTrendCount / 2) }}笔</text>
          <text x="718" y="198" text-anchor="start" class="axis-text">0笔</text>

          <!-- 柱状图：成交额 -->
          <g v-for="(item, idx) in trendPoints" :key="item.date">
            <rect
              :x="item.x - 18"
              :y="item.barY"
              width="36"
              :height="Math.max(195 - item.barY, 2)"
              rx="4"
              :fill="hoveredDayIndex === idx ? '#2563eb' : '#60a5fa'"
              class="bar-rect"
              @mouseenter="hoveredDayIndex = idx"
              @mouseleave="hoveredDayIndex = -1"
            />
            <text :x="item.x" y="218" text-anchor="middle" class="axis-text">
              {{ item.shortDate }}
            </text>
          </g>

          <!-- 折线图：订单量 -->
          <polyline
            v-if="trendLinePoints"
            fill="none"
            stroke="#f59e0b"
            stroke-width="2.5"
            stroke-linejoin="round"
            stroke-linecap="round"
            :points="trendLinePoints"
          />

          <g v-for="(item, idx) in trendPoints" :key="`pt-${item.date}`">
            <circle
              :cx="item.x"
              :cy="item.lineY"
              :r="hoveredDayIndex === idx ? 6 : 4.5"
              fill="#fff"
              stroke="#f59e0b"
              stroke-width="2.5"
              style="cursor: pointer"
              @mouseenter="hoveredDayIndex = idx"
              @mouseleave="hoveredDayIndex = -1"
            />
            <text
              :x="item.x"
              :y="item.lineY - 10"
              text-anchor="middle"
              class="point-label"
            >
              {{ item.orderCount }}
            </text>
          </g>
        </svg>

        <!-- 悬停详情条 -->
        <div class="trend-hover-bar">
          <template v-if="hoveredDayIndex >= 0 && stats.dailyTrends[hoveredDayIndex]">
            <span>
              <b>{{ stats.dailyTrends[hoveredDayIndex].date }}</b>：
              订单 <b>{{ stats.dailyTrends[hoveredDayIndex].orderCount }}</b> 笔，
              成交额 <b class="gmv-text">¥{{ formatMoney(stats.dailyTrends[hoveredDayIndex].amount) }}</b>
            </span>
          </template>
          <span v-else class="text-muted">将鼠标移至柱状图或折线节点可查看当日明细</span>
        </div>
      </div>
    </el-card>

    <!-- 分类分布 & 订单状态分布 -->
    <el-row :gutter="16" class="pie-row">
      <el-col :xs="24" :lg="12">
        <el-card shadow="never" class="chart-card">
          <template #header>
            <span class="card-title">商品分类分布</span>
          </template>

          <el-empty v-if="!categorySegments.length" description="暂无分类数据" />
          <div v-else class="pie-layout">
            <div class="pie-svg-wrap">
              <svg viewBox="0 0 160 160" class="pie-svg">
                <circle cx="80" cy="80" r="56" fill="none" stroke="#f2f4f7" stroke-width="24" />
                <circle
                  v-for="seg in categorySegments"
                  :key="seg.name"
                  cx="80"
                  cy="80"
                  r="56"
                  fill="none"
                  :stroke="seg.color"
                  stroke-width="24"
                  :stroke-dasharray="`${seg.length} ${CIRCUMFERENCE}`"
                  :stroke-dashoffset="-seg.offset"
                  transform="rotate(-90 80 80)"
                />
              </svg>
              <div class="pie-center">
                <div class="pie-center-num">{{ categoryTotal }}</div>
                <div class="pie-center-label">总商品</div>
              </div>
            </div>

            <div class="pie-legend">
              <div v-for="seg in categorySegments" :key="seg.name" class="pie-legend-item">
                <span class="legend-left">
                  <i class="dot" :style="{ background: seg.color }" />
                  <span class="legend-name">{{ seg.name }}</span>
                </span>
                <span class="legend-right">
                  <b>{{ seg.count }}</b> 件 ({{ seg.percent }}%)
                </span>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="12">
        <el-card shadow="never" class="chart-card">
          <template #header>
            <span class="card-title">订单状态分布</span>
          </template>

          <el-empty v-if="!orderStatusSegments.length" description="暂无订单数据" />
          <div v-else class="pie-layout">
            <div class="pie-svg-wrap">
              <svg viewBox="0 0 160 160" class="pie-svg">
                <circle cx="80" cy="80" r="56" fill="none" stroke="#f2f4f7" stroke-width="24" />
                <circle
                  v-for="seg in orderStatusSegments"
                  :key="seg.name"
                  cx="80"
                  cy="80"
                  r="56"
                  fill="none"
                  :stroke="seg.color"
                  stroke-width="24"
                  :stroke-dasharray="`${seg.length} ${CIRCUMFERENCE}`"
                  :stroke-dashoffset="-seg.offset"
                  transform="rotate(-90 80 80)"
                />
              </svg>
              <div class="pie-center">
                <div class="pie-center-num">{{ orderStatusTotal }}</div>
                <div class="pie-center-label">总订单</div>
              </div>
            </div>

            <div class="pie-legend">
              <div v-for="seg in orderStatusSegments" :key="seg.name" class="pie-legend-item">
                <span class="legend-left">
                  <i class="dot" :style="{ background: seg.color }" />
                  <span class="legend-name">{{ seg.name }}</span>
                </span>
                <span class="legend-right">
                  <b>{{ seg.count }}</b> 笔 ({{ seg.percent }}%)
                </span>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { getDashboardStats } from '@/api/dashboard'

const CIRCUMFERENCE = 2 * Math.PI * 56
const PALETTE = ['#409eff', '#67c23a', '#e6a23c', '#f56c6c', '#909399', '#8b5cf6', '#06b6d4']
const ORDER_STATUS_COLORS = {
  0: '#e6a23c',
  1: '#409eff',
  2: '#06b6d4',
  4: '#67c23a',
  5: '#909399'
}

const loading = ref(false)
const hoveredDayIndex = ref(-1)

const stats = reactive({
  userCount: 0,
  onSaleItemCount: 0,
  totalItemCount: 0,
  totalOrderCount: 0,
  paidOrderCount: 0,
  completedOrderCount: 0,
  totalGmv: 0,
  categoryStats: [],
  orderStatusStats: [],
  dailyTrends: []
})

function formatMoney(val) {
  return Number(val || 0).toFixed(2)
}

function formatShortMoney(val) {
  const num = Number(val || 0)
  if (num >= 10000) return `${(num / 10000).toFixed(1)}w`
  return num.toFixed(0)
}

const maxTrendAmount = computed(() => {
  const vals = stats.dailyTrends.map(d => Number(d.amount || 0))
  const max = Math.max(...vals, 0)
  return max > 0 ? Math.ceil(max * 1.15) : 100
})

const maxTrendCount = computed(() => {
  const vals = stats.dailyTrends.map(d => Number(d.orderCount || 0))
  const max = Math.max(...vals, 0)
  return max > 0 ? Math.ceil(max * 1.2) : 5
})

const trendPoints = computed(() => {
  const list = stats.dailyTrends || []
  if (!list.length) return []
  const startX = 105
  const stepX = list.length > 1 ? 560 / (list.length - 1) : 0
  return list.map((item, idx) => {
    const x = list.length === 1 ? 383 : startX + idx * stepX
    const amountRatio = Number(item.amount || 0) / maxTrendAmount.value
    const countRatio = Number(item.orderCount || 0) / maxTrendCount.value
    const barY = 195 - amountRatio * 155
    const lineY = 195 - countRatio * 155
    return {
      ...item,
      x,
      barY,
      lineY,
      shortDate: (item.date || '').slice(5)
    }
  })
})

const trendLinePoints = computed(() =>
  trendPoints.value.map(p => `${p.x},${p.lineY}`).join(' ')
)

function buildPieSegments(items, getName, getCount, getColor) {
  const total = items.reduce((sum, item) => sum + Number(getCount(item) || 0), 0)
  if (total <= 0) return []
  let offset = 0
  return items
    .filter(item => Number(getCount(item) || 0) > 0)
    .map((item, idx) => {
      const count = Number(getCount(item) || 0)
      const ratio = count / total
      const length = ratio * CIRCUMFERENCE
      const segment = {
        name: getName(item),
        count,
        percent: (ratio * 100).toFixed(1),
        length,
        offset,
        color: getColor(item, idx)
      }
      offset += length
      return segment
    })
}

const categoryTotal = computed(() =>
  stats.categoryStats.reduce((sum, item) => sum + Number(item.itemCount || 0), 0)
)

const categorySegments = computed(() =>
  buildPieSegments(
    stats.categoryStats,
    item => item.categoryName || '未分类',
    item => item.itemCount,
    (_item, idx) => PALETTE[idx % PALETTE.length]
  )
)

const orderStatusTotal = computed(() =>
  stats.orderStatusStats.reduce((sum, item) => sum + Number(item.count || 0), 0)
)

const orderStatusSegments = computed(() =>
  buildPieSegments(
    stats.orderStatusStats,
    item => item.label || `状态${item.status}`,
    item => item.count,
    (item, idx) => ORDER_STATUS_COLORS[item.status] || PALETTE[idx % PALETTE.length]
  )
)

onMounted(async () => {
  loading.value = true
  try {
    const data = await getDashboardStats()
    if (data) {
      stats.userCount = data.userCount ?? 0
      stats.onSaleItemCount = data.onSaleItemCount ?? 0
      stats.totalItemCount = data.totalItemCount ?? 0
      stats.totalOrderCount = data.totalOrderCount ?? 0
      stats.paidOrderCount = data.paidOrderCount ?? 0
      stats.completedOrderCount = data.completedOrderCount ?? 0
      stats.totalGmv = data.totalGmv ?? 0
      stats.categoryStats = data.categoryStats || []
      stats.orderStatusStats = data.orderStatusStats || []
      stats.dailyTrends = data.dailyTrends || []
    }
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.dashboard-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.kpi-card {
  border-radius: 10px;
  margin-bottom: 12px;
}

.kpi-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.kpi-label {
  font-size: 13px;
  color: #606266;
}

.kpi-icon {
  font-size: 20px;
  padding: 6px;
  border-radius: 8px;
}

.kpi-icon.user {
  color: #409eff;
  background: #ecf5ff;
}

.kpi-icon.item {
  color: #67c23a;
  background: #f0f9eb;
}

.kpi-icon.order {
  color: #e6a23c;
  background: #fdf6ec;
}

.kpi-icon.gmv {
  color: #f56c6c;
  background: #fef0f0;
}

.kpi-value {
  margin: 10px 0 4px;
  font-size: 26px;
  font-weight: 700;
  color: #303133;
}

.kpi-slash {
  font-size: 15px;
  font-weight: 500;
  color: #909399;
}

.kpi-sub {
  font-size: 12px;
  color: #909399;
}

.gmv-text {
  color: #f56c6c;
}

.chart-card {
  border-radius: 10px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 10px;
}

.card-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.trend-legend {
  display: flex;
  align-items: center;
  gap: 16px;
  font-size: 12px;
  color: #606266;
}

.legend-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.dot {
  display: inline-block;
  width: 10px;
  height: 10px;
  border-radius: 50%;
}

.bar-dot {
  background: #60a5fa;
  border-radius: 2px;
}

.line-dot {
  background: #f59e0b;
}

.trend-chart-wrap {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.trend-svg {
  width: 100%;
  max-height: 260px;
}

.axis-text {
  font-size: 11px;
  fill: #909399;
}

.bar-rect {
  cursor: pointer;
  transition: fill 0.2s;
}

.point-label {
  font-size: 11px;
  font-weight: 600;
  fill: #d97706;
}

.trend-hover-bar {
  text-align: center;
  font-size: 13px;
  color: #303133;
  padding: 6px 12px;
  background: #f8f9fb;
  border-radius: 6px;
}

.text-muted {
  color: #909399;
}

.pie-row {
  margin-bottom: 12px;
}

.pie-layout {
  display: flex;
  align-items: center;
  justify-content: space-around;
  flex-wrap: wrap;
  gap: 20px;
  padding: 8px 0;
}

.pie-svg-wrap {
  position: relative;
  width: 160px;
  height: 160px;
  flex-shrink: 0;
}

.pie-svg {
  width: 160px;
  height: 160px;
}

.pie-center {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  pointer-events: none;
}

.pie-center-num {
  font-size: 22px;
  font-weight: 700;
  color: #303133;
}

.pie-center-label {
  font-size: 12px;
  color: #909399;
}

.pie-legend {
  flex: 1;
  min-width: 190px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.pie-legend-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 13px;
  color: #606266;
}

.legend-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.legend-name {
  color: #303133;
}

.legend-right {
  color: #606266;
}
</style>
