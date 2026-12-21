<template>
  <div class="login-page">
    <el-card class="login-card">
      <h2 style="margin: 0 0 6px">校园二手闲置交易平台</h2>
      <p class="text-muted" style="margin: 0 0 18px">
        {{ activeTab === 'login' ? '登录后可发布闲置、下单交易与管理后台' : '使用安徽大学教育邮箱注册，开启校内闲置交易' }}
      </p>

      <el-tabs v-model="activeTab" stretch class="auth-tabs">
        <el-tab-pane label="账号登录" name="login">
          <el-form ref="loginFormRef" :model="form" :rules="loginRules" @keyup.enter="handleLogin">
            <el-form-item prop="username">
              <el-input v-model="form.username" placeholder="请输入安大教育邮箱或测试账号" size="large">
                <template #prefix><el-icon><User /></el-icon></template>
              </el-input>
            </el-form-item>
            <el-form-item prop="password">
              <el-input
                v-model="form.password"
                type="password"
                placeholder="密码"
                size="large"
                show-password
                @keyup.enter="handleLogin"
              >
                <template #prefix><el-icon><Lock /></el-icon></template>
              </el-input>
            </el-form-item>
            <el-button
              type="primary"
              size="large"
              style="width: 100%; margin-top: 6px"
              :loading="loading"
              @click="handleLogin"
            >
              登录
            </el-button>
            <div class="login-extra">
              <el-button link type="primary" @click="openResetDialog">忘记密码？</el-button>
            </div>
          </el-form>

          <div class="tips">
            测试账号：<b>admin / 123456</b>（管理员）<br />
            <b>user / 123456</b>（普通用户，仅可见首页、公告与闲置功能）
          </div>
        </el-tab-pane>

        <el-tab-pane label="安大邮箱注册" name="register">
          <el-form ref="registerFormRef" :model="registerForm" :rules="registerRules" @keyup.enter="handleRegister">
            <el-form-item prop="email">
              <el-input
                v-model="registerForm.email"
                placeholder="请输入安大教育邮箱（xxx@ahu.edu.cn）"
                size="large"
                maxlength="64"
              >
                <template #prefix><el-icon><Message /></el-icon></template>
              </el-input>
            </el-form-item>

            <el-form-item prop="code">
              <div class="code-row">
                <el-input
                  v-model="registerForm.code"
                  placeholder="请输入邮箱验证码"
                  size="large"
                  maxlength="10"
                >
                  <template #prefix><el-icon><Key /></el-icon></template>
                </el-input>
                <el-button
                  size="large"
                  type="primary"
                  plain
                  class="send-code-btn"
                  :loading="sendingCode"
                  :disabled="cooldown > 0"
                  @click="handleSendCode"
                >
                  {{ cooldown > 0 ? `${cooldown}s 后重发` : '发送验证码' }}
                </el-button>
              </div>
            </el-form-item>

            <el-alert
              v-if="mockTip"
              :title="mockTip"
              type="info"
              show-icon
              :closable="false"
              class="mock-alert"
            />

            <el-form-item prop="password">
              <el-input
                v-model="registerForm.password"
                type="password"
                placeholder="设置登录密码（6-64位）"
                size="large"
                maxlength="64"
                show-password
              >
                <template #prefix><el-icon><Lock /></el-icon></template>
              </el-input>
            </el-form-item>
            <el-form-item prop="confirmPassword">
              <el-input
                v-model="registerForm.confirmPassword"
                type="password"
                placeholder="确认登录密码"
                size="large"
                maxlength="64"
                show-password
              >
                <template #prefix><el-icon><Lock /></el-icon></template>
              </el-input>
            </el-form-item>
            <el-form-item prop="nickname">
              <el-input
                v-model="registerForm.nickname"
                placeholder="昵称（选填，默认取邮箱 @ 前缀）"
                size="large"
                maxlength="64"
              >
                <template #prefix><el-icon><UserFilled /></el-icon></template>
              </el-input>
            </el-form-item>
            <el-form-item prop="phone">
              <el-input
                v-model="registerForm.phone"
                placeholder="手机号（选填）"
                size="large"
                maxlength="20"
              >
                <template #prefix><el-icon><Phone /></el-icon></template>
              </el-input>
            </el-form-item>

            <el-button
              type="primary"
              size="large"
              style="width: 100%; margin-top: 6px"
              :loading="registerLoading"
              @click="handleRegister"
            >
              立即注册
            </el-button>
          </el-form>
        </el-tab-pane>
      </el-tabs>

      <div class="footer-links">
        <el-button link type="primary" @click="router.push('/market')">先逛逛，暂不登录 →</el-button>
      </div>
    </el-card>

    <!-- 忘记密码：安大邮箱验证码重置弹窗 -->
    <el-dialog
      v-model="resetDialogVisible"
      title="重置登录密码"
      width="440px"
      :close-on-click-modal="false"
    >
      <el-form
        ref="resetFormRef"
        :model="resetForm"
        :rules="resetRules"
        @keyup.enter="handleResetPassword"
      >
        <el-form-item prop="email">
          <el-input
            v-model="resetForm.email"
            placeholder="请输入已注册的安大教育邮箱（xxx@ahu.edu.cn）"
            size="large"
            maxlength="64"
          >
            <template #prefix><el-icon><Message /></el-icon></template>
          </el-input>
        </el-form-item>

        <el-form-item prop="code">
          <div class="code-row">
            <el-input
              v-model="resetForm.code"
              placeholder="请输入邮箱验证码"
              size="large"
              maxlength="10"
            >
              <template #prefix><el-icon><Key /></el-icon></template>
            </el-input>
            <el-button
              size="large"
              type="primary"
              plain
              class="send-code-btn"
              :loading="sendingResetCode"
              :disabled="resetCooldown > 0"
              @click="handleSendResetCode"
            >
              {{ resetCooldown > 0 ? `${resetCooldown}s 后重发` : '获取验证码' }}
            </el-button>
          </div>
        </el-form-item>

        <el-alert
          v-if="resetMockTip"
          :title="resetMockTip"
          type="info"
          show-icon
          :closable="false"
          class="mock-alert"
        />

        <el-form-item prop="newPassword">
          <el-input
            v-model="resetForm.newPassword"
            type="password"
            placeholder="请输入新密码（6-64位）"
            size="large"
            maxlength="64"
            show-password
          >
            <template #prefix><el-icon><Lock /></el-icon></template>
          </el-input>
        </el-form-item>

        <el-form-item prop="confirmNewPassword">
          <el-input
            v-model="resetForm.confirmNewPassword"
            type="password"
            placeholder="请再次输入新密码"
            size="large"
            maxlength="64"
            show-password
          >
            <template #prefix><el-icon><Lock /></el-icon></template>
          </el-input>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="resetDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="resettingPassword" @click="handleResetPassword">
          确认重置
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onBeforeUnmount, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { register as registerApi, resetPassword, sendEmailCode, sendResetPasswordCode } from '@/api/auth'
import { useUserStore } from '@/store/user'
import { addDynamicRoutes } from '@/router'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const activeTab = ref(route.query.mode === 'register' ? 'register' : 'login')
const loading = ref(false)
const sendingCode = ref(false)
const registerLoading = ref(false)
const cooldown = ref(0)
const mockTip = ref('')
let cooldownTimer = null

const resetDialogVisible = ref(false)
const sendingResetCode = ref(false)
const resettingPassword = ref(false)
const resetCooldown = ref(0)
const resetMockTip = ref('')
let resetCooldownTimer = null

const loginFormRef = ref(null)
const registerFormRef = ref(null)
const resetFormRef = ref(null)

// 预填测试账号，方便你打开 IDE 后一键联调
const form = reactive({ username: 'admin', password: '123456' })

const registerForm = reactive({
  email: '',
  code: '',
  password: '',
  confirmPassword: '',
  nickname: '',
  phone: ''
})

const resetForm = reactive({
  email: '',
  code: '',
  newPassword: '',
  confirmNewPassword: ''
})

const loginRules = {
  username: [{ required: true, message: '请输入安大教育邮箱或测试账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

function validateAhuEmail(rule, value, callback) {
  const email = (value || '').trim()
  if (!email) {
    callback(new Error('请输入安徽大学教育邮箱'))
    return
  }
  if (!/^[^\s@]+@ahu\.edu\.cn$/i.test(email)) {
    callback(new Error('仅支持 @ahu.edu.cn 结尾的安徽大学教育邮箱'))
    return
  }
  callback()
}

function validateConfirmPassword(rule, value, callback) {
  if (!value) {
    callback(new Error('请再次输入密码'))
  } else if (value !== registerForm.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

function validatePhone(rule, value, callback) {
  if (!value || !value.trim()) {
    callback()
    return
  }
  if (!/^1[3-9]\d{9}$/.test(value.trim())) {
    callback(new Error('请输入正确的 11 位手机号'))
    return
  }
  callback()
}

const registerRules = {
  email: [{ validator: validateAhuEmail, trigger: 'blur' }],
  code: [
    { required: true, message: '请输入邮箱验证码', trigger: 'blur' },
    { min: 4, max: 10, message: '验证码长度需在 4 到 10 位之间', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 64, message: '密码长度需在 6 到 64 个字符之间', trigger: 'blur' }
  ],
  confirmPassword: [{ validator: validateConfirmPassword, trigger: 'blur' }],
  phone: [{ validator: validatePhone, trigger: 'blur' }]
}

function validateConfirmResetPassword(rule, value, callback) {
  if (!value) {
    callback(new Error('请再次输入新密码'))
  } else if (value !== resetForm.newPassword) {
    callback(new Error('两次输入的新密码不一致'))
  } else {
    callback()
  }
}

const resetRules = {
  email: [{ validator: validateAhuEmail, trigger: 'blur' }],
  code: [
    { required: true, message: '请输入邮箱验证码', trigger: 'blur' },
    { min: 4, max: 10, message: '验证码长度需在 4 到 10 位之间', trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 64, message: '密码长度需在 6 到 64 个字符之间', trigger: 'blur' }
  ],
  confirmNewPassword: [{ validator: validateConfirmResetPassword, trigger: 'blur' }]
}

function startCooldown(seconds) {
  if (cooldownTimer) clearInterval(cooldownTimer)
  cooldown.value = seconds > 0 ? seconds : 60
  cooldownTimer = setInterval(() => {
    if (cooldown.value <= 1) {
      clearInterval(cooldownTimer)
      cooldownTimer = null
      cooldown.value = 0
    } else {
      cooldown.value -= 1
    }
  }, 1000)
}

async function handleSendCode() {
  const valid = await registerFormRef.value?.validateField('email').then(() => true).catch(() => false)
  if (!valid) return

  sendingCode.value = true
  try {
    const res = await sendEmailCode({ email: registerForm.email.trim() })
    startCooldown(res?.cooldownSeconds || 60)
    if (res?.mock) {
      const tip = `测试模式验证码：${res.mockCode}（正式环境将发送至您的安大邮箱）`
      mockTip.value = tip
      ElMessage.success({ message: tip, duration: 6000 })
    } else {
      mockTip.value = ''
      ElMessage.success('验证码已发送至您的安大邮箱，请注意查收')
    }
  } finally {
    sendingCode.value = false
  }
}

async function handleLogin() {
  const valid = await loginFormRef.value?.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    await userStore.login(form)
    addDynamicRoutes(userStore.menus)
    userStore.routesLoaded = true
    ElMessage.success('登录成功')
    const redirect = typeof route.query.redirect === 'string' && route.query.redirect
      ? route.query.redirect
      : '/market'
    router.push(redirect)
  } finally {
    loading.value = false
  }
}

async function handleRegister() {
  const valid = await registerFormRef.value?.validate().catch(() => false)
  if (!valid) return

  const payload = {
    email: registerForm.email.trim(),
    code: registerForm.code.trim(),
    password: registerForm.password
  }
  if (registerForm.nickname.trim()) payload.nickname = registerForm.nickname.trim()
  if (registerForm.phone.trim()) payload.phone = registerForm.phone.trim()

  registerLoading.value = true
  try {
    await registerApi(payload)
    ElMessage.success('注册成功，请使用安大邮箱登录')
    form.username = payload.email
    form.password = ''
    mockTip.value = ''
    registerFormRef.value?.resetFields()
    activeTab.value = 'login'
  } finally {
    registerLoading.value = false
  }
}

function openResetDialog() {
  resetMockTip.value = ''
  resetForm.code = ''
  resetForm.newPassword = ''
  resetForm.confirmNewPassword = ''
  if (/^[^\s@]+@ahu\.edu\.cn$/i.test((form.username || '').trim())) {
    resetForm.email = form.username.trim()
  } else {
    resetForm.email = ''
  }
  resetDialogVisible.value = true
}

function startResetCooldown(seconds) {
  if (resetCooldownTimer) clearInterval(resetCooldownTimer)
  resetCooldown.value = seconds > 0 ? seconds : 60
  resetCooldownTimer = setInterval(() => {
    if (resetCooldown.value <= 1) {
      clearInterval(resetCooldownTimer)
      resetCooldownTimer = null
      resetCooldown.value = 0
    } else {
      resetCooldown.value -= 1
    }
  }, 1000)
}

async function handleSendResetCode() {
  const valid = await resetFormRef.value?.validateField('email').then(() => true).catch(() => false)
  if (!valid) return

  sendingResetCode.value = true
  try {
    const res = await sendResetPasswordCode({ email: resetForm.email.trim() })
    startResetCooldown(res?.cooldownSeconds || 60)
    if (res?.mock) {
      const tip = `测试模式验证码：${res.mockCode}（正式环境将发送至您的安大邮箱）`
      resetMockTip.value = tip
      ElMessage.success({ message: tip, duration: 6000 })
    } else {
      resetMockTip.value = ''
      ElMessage.success('重置验证码已发送至您的安大邮箱，请注意查收')
    }
  } finally {
    sendingResetCode.value = false
  }
}

async function handleResetPassword() {
  const valid = await resetFormRef.value?.validate().catch(() => false)
  if (!valid) return

  const email = resetForm.email.trim()
  resettingPassword.value = true
  try {
    await resetPassword({
      email,
      code: resetForm.code.trim(),
      newPassword: resetForm.newPassword
    })
    ElMessage.success('密码重置成功，请使用新密码登录')
    resetDialogVisible.value = false
    resetMockTip.value = ''
    resetFormRef.value?.resetFields()
    activeTab.value = 'login'
    form.username = email
    form.password = ''
  } finally {
    resettingPassword.value = false
  }
}

onBeforeUnmount(() => {
  if (cooldownTimer) {
    clearInterval(cooldownTimer)
    cooldownTimer = null
  }
  if (resetCooldownTimer) {
    clearInterval(resetCooldownTimer)
    resetCooldownTimer = null
  }
})
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  padding: 24px 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #1d3b5c 0%, #0f2027 100%);
}
.login-card {
  width: 450px;
  max-width: 100%;
  padding: 22px 24px 18px;
  border-radius: 10px;
}
.auth-tabs {
  margin-bottom: 6px;
}
.code-row {
  display: flex;
  width: 100%;
  gap: 10px;
}
.send-code-btn {
  flex-shrink: 0;
  min-width: 118px;
}
.mock-alert {
  margin-bottom: 16px;
}
.login-extra {
  margin-top: 10px;
  display: flex;
  justify-content: flex-end;
}
.tips {
  margin-top: 18px;
  padding-top: 14px;
  border-top: 1px solid #eee;
  font-size: 13px;
  color: #606266;
  line-height: 1.8;
}
.footer-links {
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px solid #f2f4f7;
  text-align: right;
}
</style>
