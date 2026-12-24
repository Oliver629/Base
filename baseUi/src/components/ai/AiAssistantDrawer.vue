<template>
  <el-drawer
    :model-value="modelValue"
    title="AI 智能交易助手"
    size="460px"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <div class="ai-drawer-body">
      <!-- 模式切换 -->
      <div class="mode-bar">
        <el-radio-group v-model="mode" size="small">
          <el-radio-button value="buyer">买家找货助手</el-radio-button>
          <el-radio-button value="seller">卖家发帖助手</el-radio-button>
        </el-radio-group>
        <el-button link type="info" size="small" @click="resetCurrentChat">
          清空对话
        </el-button>
      </div>

      <!-- 对话内容区 -->
      <div ref="scrollRef" class="chat-scroll">
        <div
          v-for="(msg, idx) in currentMessages"
          :key="idx"
          class="msg-row"
          :class="msg.role"
        >
          <div class="msg-col">
            <div v-if="msg.role === 'assistant' && msg.usedTools?.length" class="tools-bar">
              <el-icon><MagicStick /></el-icon>
              <span>已查询：{{ formatTools(msg.usedTools) }}</span>
            </div>

            <div class="msg-bubble">{{ msg.content }}</div>

            <!-- 推荐在售商品卡片 -->
            <div v-if="msg.recommendedItems?.length" class="cards-group">
              <div
                v-for="item in msg.recommendedItems"
                :key="item.id"
                class="mini-card"
                @click="goItem(item.id)"
              >
                <el-image
                  v-if="item.coverImage"
                  :src="fileUrl(item.coverImage)"
                  fit="cover"
                  class="mini-cover"
                />
                <div class="mini-info">
                  <div class="mini-title">{{ item.title }}</div>
                  <div class="mini-meta">
                    <b class="mini-price">¥{{ Number(item.price || 0).toFixed(2) }}</b>
                    <span v-if="item.conditionLevel">{{ item.conditionLevel }}</span>
                    <span v-if="item.location">{{ item.location }}</span>
                  </div>
                </div>
                <span class="mini-go">查看 →</span>
              </div>
            </div>

            <!-- 匹配求购帖卡片 -->
            <div v-if="msg.recommendedWanted?.length" class="cards-group">
              <div
                v-for="w in msg.recommendedWanted"
                :key="w.id"
                class="mini-card wanted"
                @click="goWanted(w.id)"
              >
                <div class="mini-info">
                  <div class="mini-title">{{ w.title }}</div>
                  <div class="mini-meta">
                    <b class="mini-price">{{ formatExpectedPrice(w.expectedPrice) }}</b>
                    <span v-if="w.location">{{ w.location }}</span>
                    <span>{{ w.offerCount || 0 }} 人报价</span>
                  </div>
                </div>
                <span class="mini-go">去报价 →</span>
              </div>
            </div>

            <!-- 求购草稿按钮 -->
            <div v-if="msg.wantedDraft" class="draft-box">
              <div class="draft-title">已为你生成求购草稿：{{ msg.wantedDraft.title }}</div>
              <el-button type="success" size="small" @click="applyWantedDraft(msg.wantedDraft)">
                一键填入求购表单
              </el-button>
            </div>

            <!-- 商品发布草稿按钮 -->
            <div v-if="msg.itemDraft" class="draft-box">
              <div class="draft-title">已为你生成商品草稿：{{ msg.itemDraft.title }}</div>
              <el-button type="primary" size="small" @click="applyItemDraft(msg.itemDraft)">
                一键填入发布商品
              </el-button>
            </div>
          </div>
        </div>

        <div v-if="sending" class="msg-row assistant">
          <div class="msg-col">
            <div class="msg-bubble typing">正在查询平台数据并思考中...</div>
          </div>
        </div>
      </div>

      <!-- 快捷提问 -->
      <div class="quick-prompts">
        <el-tag
          v-for="prompt in quickPrompts"
          :key="prompt"
          size="small"
          effect="plain"
          class="prompt-chip"
          @click="sendQuickPrompt(prompt)"
        >
          {{ prompt }}
        </el-tag>
      </div>

      <!-- 输入区 -->
      <div class="composer">
        <el-input
          v-model="inputText"
          type="textarea"
          :rows="2"
          maxlength="1000"
          show-word-limit
          :disabled="sending"
          :placeholder="mode === 'buyer' ? '告诉我你想找什么物品、预算和交接地点...' : '告诉我你想卖什么、成色如何，帮你估价并写文案...'"
          @keydown.enter.exact.prevent="handleSend"
        />
        <div class="composer-actions">
          <span class="enter-tip">Enter 发送</span>
          <el-button
            type="primary"
            size="small"
            :loading="sending"
            :disabled="!inputText.trim()"
            @click="handleSend"
          >
            发送
          </el-button>
        </div>
      </div>
    </div>
  </el-drawer>
</template>

<script setup>
import { computed, nextTick, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { chatBuyerAi, chatSellerAi } from '@/api/ai'
import { fileUrl } from '@/api/file'
import { useAiDraftStore } from '@/store/aiDraft'
import { useUserStore } from '@/store/user'
import { formatExpectedPrice } from '@/utils/wanted'

const props = defineProps({
  modelValue: { type: Boolean, default: false }
})

const emit = defineEmits(['update:modelValue'])

const router = useRouter()
const aiDraftStore = useAiDraftStore()
const userStore = useUserStore()

const mode = ref('buyer')
const sending = ref(false)
const inputText = ref('')
const scrollRef = ref(null)

const TOOL_LABELS = {
  list_categories: '商品分类',
  search_items: '在售商品',
  get_seller_credit: '卖家信用',
  search_wanted: '求购广场',
  get_category_price_stats: '历史行情'
}

const BUYER_WELCOME = {
  role: 'assistant',
  content: '你好！我是校园二手买家助手，可以帮你搜索在售闲置、核查卖家信用；如果广场暂时没货，也能帮你生成求购草稿~',
  isWelcome: true
}

const SELLER_WELCOME = {
  role: 'assistant',
  content: '你好！我是校园二手卖家助手，可以帮你查平台同类商品行情、匹配正在求购的同学，还能直接生成发布商品草稿~',
  isWelcome: true
}

const chats = reactive({
  buyer: [{ ...BUYER_WELCOME }],
  seller: [{ ...SELLER_WELCOME }]
})

const currentMessages = computed(() => chats[mode.value])

const quickPrompts = computed(() =>
  mode.value === 'buyer'
    ? [
        '帮我找 500 元以内的降噪耳机，顺便看下卖家信用',
        '广场上有哪些考研教材在卖？',
        '没找到合适的，帮我写一条求购草稿'
      ]
    : [
        '9成新无线鼠标卖多少钱合适？',
        '看看有没有同学在求购教材或耳机',
        '帮我生成一条索尼降噪耳机的发布草稿'
      ]
)

function formatTools(tools) {
  return (tools || []).map(t => TOOL_LABELS[t] || t).join('、')
}

async function scrollToBottom() {
  await nextTick()
  if (scrollRef.value) {
    scrollRef.value.scrollTop = scrollRef.value.scrollHeight
  }
}

function resetCurrentChat() {
  chats[mode.value] = [mode.value === 'buyer' ? { ...BUYER_WELCOME } : { ...SELLER_WELCOME }]
}

function sendQuickPrompt(prompt) {
  if (sending.value) return
  inputText.value = prompt
  handleSend()
}

async function handleSend() {
  const text = inputText.value.trim()
  if (!text || sending.value) return

  const activeMode = mode.value
  const list = chats[activeMode]
  const history = list
    .filter(m => !m.isWelcome)
    .slice(-10)
    .map(m => ({ role: m.role, content: m.content }))

  list.push({ role: 'user', content: text })
  inputText.value = ''
  await scrollToBottom()

  sending.value = true
  try {
    const fetcher = activeMode === 'buyer' ? chatBuyerAi : chatSellerAi
    const res = await fetcher({ message: text, history })
    list.push({
      role: 'assistant',
      content: res?.reply || '暂时没有获取到回复，请稍后再试。',
      recommendedItems: res?.recommendedItems || [],
      recommendedWanted: res?.recommendedWanted || [],
      wantedDraft: res?.wantedDraft || null,
      itemDraft: res?.itemDraft || null,
      usedTools: res?.usedTools || []
    })
    await scrollToBottom()
  } catch (err) {
    list.push({
      role: 'assistant',
      content: err?.message || 'AI 服务暂时不可用，请稍后再试。',
      isWelcome: true
    })
    await scrollToBottom()
  } finally {
    sending.value = false
  }
}

function closeDrawer() {
  emit('update:modelValue', false)
}

function goItem(id) {
  closeDrawer()
  router.push(`/market/item/${id}`)
}

function goWanted(id) {
  closeDrawer()
  router.push(`/wanted/${id}`)
}

function applyWantedDraft(draft) {
  aiDraftStore.setWantedDraft(draft)
  closeDrawer()
  const target = '/wanted?action=create'
  if (!userStore.token) {
    ElMessage.info('请先登录后发布求购')
    router.push({ path: '/login', query: { redirect: target } })
    return
  }
  router.push(target)
}

function applyItemDraft(draft) {
  aiDraftStore.setItemDraft(draft)
  closeDrawer()
  const target = '/profile/items?action=create'
  if (!userStore.token) {
    ElMessage.info('请先登录后发布闲置')
    router.push({ path: '/login', query: { redirect: target } })
    return
  }
  router.push(target)
}

watch(mode, () => {
  scrollToBottom()
})

watch(
  () => props.modelValue,
  val => {
    if (val) scrollToBottom()
  }
)
</script>

<style scoped>
.ai-drawer-body {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.mode-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 8px;
  border-bottom: 1px solid #f0f2f5;
}

.chat-scroll {
  flex: 1;
  overflow-y: auto;
  padding: 6px 4px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.msg-row {
  display: flex;
}

.msg-row.user {
  justify-content: flex-end;
}

.msg-row.assistant {
  justify-content: flex-start;
}

.msg-col {
  max-width: 88%;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.msg-row.user .msg-col {
  align-items: flex-end;
}

.tools-bar {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  color: #409eff;
  background: #ecf5ff;
  padding: 2px 8px;
  border-radius: 999px;
  align-self: flex-start;
}

.msg-bubble {
  padding: 10px 13px;
  border-radius: 10px;
  font-size: 13px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-word;
  background: #f5f7fa;
  color: #303133;
}

.msg-row.user .msg-bubble {
  background: #409eff;
  color: #fff;
}

.msg-bubble.typing {
  color: #909399;
  font-style: italic;
}

.cards-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.mini-card {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 10px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  background: #fff;
  cursor: pointer;
  transition: border-color 0.2s, box-shadow 0.2s;
}

.mini-card:hover {
  border-color: #409eff;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.12);
}

.mini-cover {
  width: 44px;
  height: 44px;
  border-radius: 6px;
  flex-shrink: 0;
  background: #f5f7fa;
}

.mini-info {
  flex: 1;
  min-width: 0;
}

.mini-title {
  font-size: 13px;
  font-weight: 600;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.mini-meta {
  margin-top: 3px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  font-size: 12px;
  color: #909399;
}

.mini-price {
  color: #f56c6c;
}

.mini-go {
  font-size: 12px;
  color: #409eff;
  flex-shrink: 0;
}

.draft-box {
  padding: 10px 12px;
  border-radius: 8px;
  background: #f0f9eb;
  border: 1px solid #e1f3d8;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.draft-title {
  font-size: 12px;
  font-weight: 600;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.quick-prompts {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.prompt-chip {
  cursor: pointer;
}

.prompt-chip:hover {
  border-color: #409eff;
  color: #409eff;
}

.composer {
  padding-top: 8px;
  border-top: 1px solid #f0f2f5;
}

.composer-actions {
  margin-top: 8px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.enter-tip {
  font-size: 11px;
  color: #909399;
}
</style>
