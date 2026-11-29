<template>
  <div class="auth-page">
    <div class="auth-card">
      <div class="auth-logo">
        <span class="logo-mark">CV</span>
        <span class="logo-text">CodeVault 码仓</span>
      </div>
      <div class="auth-subtitle">个人编程学习环境 · 速查库与复习看板</div>

      <div class="auth-tabs">
        <div
          class="tab-item"
          :class="{ active: mode === 'login' }"
          @click="mode = 'login'"
        >
          登录
        </div>
        <div
          class="tab-item"
          :class="{ active: mode === 'register' }"
          @click="mode = 'register'"
        >
          注册
        </div>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent>
        <el-form-item label="用户名" prop="username">
          <el-input
            v-model="form.username"
            placeholder="字母数字下划线 3 到 20 位"
            :prefix-icon="User"
            @keyup.enter="handleSubmit"
          />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            show-password
            placeholder="6 到 32 位"
            :prefix-icon="Lock"
            @keyup.enter="handleSubmit"
          />
        </el-form-item>
      </el-form>

      <el-button type="primary" size="large" class="auth-submit" :loading="loading" @click="handleSubmit">
        {{ mode === "login" ? "登 录" : "注 册" }}
      </el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from "vue"
import { useRoute, useRouter } from "vue-router"
import { User, Lock } from "@element-plus/icons-vue"
import { ElMessage } from "element-plus"
import type { FormInstance, FormRules } from "element-plus"
import { login, register } from "@/api/auth"
import { useUserStore } from "@/stores/user"

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const mode = ref<"login" | "register">("login")
const loading = ref(false)
const formRef = ref<FormInstance>()

const form = reactive({
  username: "",
  password: ""
})

const rules: FormRules = {
  username: [
    { required: true, message: "用户名不能为空", trigger: "blur" },
    { min: 3, max: 20, message: "用户名长度 3 到 20 位", trigger: "blur" },
    { pattern: /^[a-zA-Z0-9_]+$/, message: "用户名只能包含字母数字下划线", trigger: "blur" }
  ],
  password: [
    { required: true, message: "密码不能为空", trigger: "blur" },
    { min: 6, max: 32, message: "密码长度 6 到 32 位", trigger: "blur" }
  ]
}

async function handleSubmit(): Promise<void> {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  loading.value = true
  try {
    const data = mode.value === "login"
      ? await login({ username: form.username.trim(), password: form.password })
      : await register({ username: form.username.trim(), password: form.password })
    userStore.setLogin(data.token, data.user)
    ElMessage.success(mode.value === "login" ? "登录成功" : "注册成功")
    const redirect = route.query.redirect as string | undefined
    router.push(redirect || "/snippet")
  } finally {
    loading.value = false
  }
}
</script>

<style lang="scss" scoped>
.auth-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(160deg, #eef3fb 0%, #f7f9fc 60%, #eef6f4 100%);
  padding: 20px;
}

.auth-card {
  width: 400px;
  max-width: 100%;
  background: var(--cv-panel);
  border: 1px solid var(--cv-border);
  border-radius: 14px;
  padding: 36px 32px;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.08);
}

.auth-logo {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  margin-bottom: 8px;

  .logo-mark {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 40px;
    height: 40px;
    border-radius: 10px;
    background: var(--cv-primary);
    color: #fff;
    font-weight: 700;
    font-size: 16px;
  }

  .logo-text {
    font-size: 22px;
    font-weight: 700;
  }
}

.auth-subtitle {
  text-align: center;
  font-size: 13px;
  color: var(--cv-text-secondary);
  margin-bottom: 24px;
}

.auth-tabs {
  display: flex;
  background: var(--cv-bg);
  border-radius: 8px;
  padding: 4px;
  margin-bottom: 24px;

  .tab-item {
    flex: 1;
    text-align: center;
    padding: 8px 0;
    border-radius: 6px;
    font-size: 14px;
    color: var(--cv-text-secondary);
    cursor: pointer;
    transition: all 0.2s;

    &.active {
      background: var(--cv-panel);
      color: var(--cv-primary);
      font-weight: 600;
      box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
    }
  }
}

.auth-submit {
  width: 100%;
  margin-top: 4px;
}

.auth-hint {
  margin-top: 18px;
  text-align: center;
  font-size: 12px;
  color: var(--cv-text-secondary);
  line-height: 1.6;

  .hint-code {
    color: var(--cv-primary);
    font-family: "JetBrains Mono", Consolas, monospace;
  }
}
</style>
