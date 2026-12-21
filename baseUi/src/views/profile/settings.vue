<template>
  <div class="settings-page">
    <el-row :gutter="16">
      <el-col :xs="24" :lg="13">
        <el-card shadow="never" class="settings-card">
          <template #header>
            <span class="card-title">个人基础资料</span>
          </template>

          <el-form
            ref="profileFormRef"
            :model="profileForm"
            :rules="profileRules"
            label-width="84px"
          >
            <el-form-item label="头像">
              <div class="avatar-row">
                <el-avatar
                  :size="68"
                  :src="profileForm.avatar ? fileUrl(profileForm.avatar) : ''"
                  icon="UserFilled"
                  class="avatar-preview"
                />
                <div class="avatar-actions">
                  <el-upload
                    :show-file-list="false"
                    accept="image/*"
                    :http-request="handleAvatarUpload"
                  >
                    <el-button size="small" type="primary" plain :loading="uploadingAvatar">
                      上传新头像
                    </el-button>
                  </el-upload>
                  <div class="avatar-tip">支持 JPG/PNG/WebP 图片，上传后点击保存生效</div>
                </div>
              </div>
            </el-form-item>

            <el-form-item label="账号">
              <el-input :model-value="userStore.userInfo?.username || '-'" disabled />
            </el-form-item>

            <el-form-item label="昵称" prop="nickname">
              <el-input
                v-model="profileForm.nickname"
                placeholder="请输入昵称"
                maxlength="64"
                show-word-limit
              />
            </el-form-item>

            <el-form-item label="邮箱" prop="email">
              <el-input
                v-model="profileForm.email"
                placeholder="请输入邮箱（选填）"
                maxlength="64"
              />
            </el-form-item>

            <el-form-item label="手机号" prop="phone">
              <el-input
                v-model="profileForm.phone"
                placeholder="请输入手机号（选填）"
                maxlength="20"
              />
            </el-form-item>

            <el-form-item>
              <el-button type="primary" :loading="savingProfile" @click="submitProfile">
                保存资料
              </el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="11">
        <el-card shadow="never" class="settings-card">
          <template #header>
            <span class="card-title">修改登录密码</span>
          </template>

          <el-form
            ref="passwordFormRef"
            :model="passwordForm"
            :rules="passwordRules"
            label-width="92px"
          >
            <el-form-item label="当前密码" prop="oldPassword">
              <el-input
                v-model="passwordForm.oldPassword"
                type="password"
                placeholder="请输入当前密码"
                show-password
                maxlength="64"
              />
            </el-form-item>

            <el-form-item label="新密码" prop="newPassword">
              <el-input
                v-model="passwordForm.newPassword"
                type="password"
                placeholder="6-64 位字符，不能与原密码相同"
                show-password
                maxlength="64"
              />
            </el-form-item>

            <el-form-item label="确认新密码" prop="confirmPassword">
              <el-input
                v-model="passwordForm.confirmPassword"
                type="password"
                placeholder="请再次输入新密码"
                show-password
                maxlength="64"
              />
            </el-form-item>

            <el-form-item>
              <el-button type="warning" :loading="savingPassword" @click="submitPassword">
                确认修改密码
              </el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { updateProfile, updatePassword } from '@/api/auth'
import { uploadFile, fileUrl } from '@/api/file'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()

const profileFormRef = ref(null)
const passwordFormRef = ref(null)
const uploadingAvatar = ref(false)
const savingProfile = ref(false)
const savingPassword = ref(false)

const profileForm = reactive({
  nickname: '',
  avatar: '',
  email: '',
  phone: ''
})

const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

function validateEmail(rule, value, callback) {
  if (!value || !value.trim()) {
    callback()
    return
  }
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value.trim())) {
    callback(new Error('请输入正确的邮箱格式'))
    return
  }
  callback()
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

function validateNewPassword(rule, value, callback) {
  if (!value) {
    callback(new Error('请输入新密码'))
  } else if (value.length < 6 || value.length > 64) {
    callback(new Error('新密码长度需在 6 到 64 位之间'))
  } else if (value === passwordForm.oldPassword) {
    callback(new Error('新密码不能与当前密码相同'))
  } else {
    callback()
  }
}

function validateConfirmPassword(rule, value, callback) {
  if (!value) {
    callback(new Error('请再次输入新密码'))
  } else if (value !== passwordForm.newPassword) {
    callback(new Error('两次输入的新密码不一致'))
  } else {
    callback()
  }
}

const profileRules = {
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { max: 64, message: '昵称最多 64 个字符', trigger: 'blur' }
  ],
  email: [{ validator: validateEmail, trigger: 'blur' }],
  phone: [{ validator: validatePhone, trigger: 'blur' }]
}

const passwordRules = {
  oldPassword: [{ required: true, message: '请输入当前密码', trigger: 'blur' }],
  newPassword: [{ validator: validateNewPassword, trigger: 'blur' }],
  confirmPassword: [{ validator: validateConfirmPassword, trigger: 'blur' }]
}

function syncFromStore() {
  const info = userStore.userInfo || {}
  profileForm.nickname = info.nickname || ''
  profileForm.avatar = info.avatar || ''
  profileForm.email = info.email || ''
  profileForm.phone = info.phone || ''
}

async function handleAvatarUpload(option) {
  uploadingAvatar.value = true
  try {
    const url = await uploadFile(option.file)
    profileForm.avatar = url
    ElMessage.success('头像上传成功，请点击保存资料')
    option.onSuccess?.(url)
  } catch (err) {
    option.onError?.(err)
  } finally {
    uploadingAvatar.value = false
  }
}

async function submitProfile() {
  const valid = await profileFormRef.value?.validate().catch(() => false)
  if (!valid) return

  const payload = {
    nickname: profileForm.nickname.trim(),
    avatar: profileForm.avatar || null,
    email: profileForm.email.trim() || null,
    phone: profileForm.phone.trim() || null
  }

  savingProfile.value = true
  try {
    const updated = await updateProfile(payload)
    userStore.setUserInfo(updated)
    syncFromStore()
    ElMessage.success('个人资料已更新')
  } finally {
    savingProfile.value = false
  }
}

async function submitPassword() {
  const valid = await passwordFormRef.value?.validate().catch(() => false)
  if (!valid) return

  savingPassword.value = true
  try {
    await updatePassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword
    })
    ElMessage.success('密码修改成功')
    passwordFormRef.value?.resetFields()
  } finally {
    savingPassword.value = false
  }
}

onMounted(syncFromStore)
</script>

<style scoped>
.settings-card {
  border-radius: 10px;
  margin-bottom: 16px;
}

.card-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.avatar-row {
  display: flex;
  align-items: center;
  gap: 16px;
}

.avatar-preview {
  flex-shrink: 0;
  background: #409eff;
  color: #fff;
}

.avatar-actions {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.avatar-tip {
  font-size: 12px;
  color: #909399;
}
</style>
