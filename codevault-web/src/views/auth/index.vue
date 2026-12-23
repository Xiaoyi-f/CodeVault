<!-- 账号入口，登录、注册与找回密码共用邮箱表单 -->
<template>
  <div class="auth-page">
    <header class="auth-header">
      <div class="header-inner">
        <div class="brand">
          <img src="/favicon.svg" width="36" height="36" alt="" />
          CodeVault 码仓
        </div>
        <div class="switch-mode">
          <span v-if="!resetting">{{ registering ? "已有账号？" : "还没有账号？" }}</span>
          <button type="button" :disabled="busy" @click="switchMode(needsVerification ? 'login' : 'register')">
            {{ needsVerification ? "返回登录" : "立即注册" }}
            <el-icon><Right /></el-icon>
          </button>
        </div>
      </div>
    </header>

    <main class="auth-main" :class="{ verifying: needsVerification }">
      <div class="intro">
        <!-- 码仓小助手，气泡与新芽呼应站点图标 -->
        <svg :key="mode" class="mascot" viewBox="0 0 106 112" aria-hidden="true">
          <defs>
            <linearGradient id="mint" x1="0" y1="0" x2=".4" y2="1">
              <stop stop-color="#75efd1" /><stop offset="1" stop-color="#00b99b" />
            </linearGradient>
          </defs>
          <g class="greeting">
            <path d="M14 4h26a11 11 0 0 1 11 11v8q0 10-11 10h-5l-7 7-7-7h-7A11 11 0 0 1 3 22v-7A11 11 0 0 1 14 4Z"
              fill="white" stroke="#b5eddc" />
            <text x="27" y="23" text-anchor="middle" fill="#008867" font-size="14" font-weight="700">Hi~</text>
          </g>
          <g class="sun">
            <circle cx="85" cy="33" r="8.5" fill="#ffbd4a" />
            <path d="M85 17v3m0 26v3M69 33h3m26 0h3M74 22l2 2m18 18 2 2m0-22-2 2M76 42l-2 2"
              stroke="#ffb239" stroke-width="2.2" stroke-linecap="round" />
          </g>
          <!-- 影子留在地面，双脚跟随身体起跳 -->
          <ellipse class="ground" cx="48" cy="105" rx="32" ry="4" fill="#c7f3e5" />
          <g class="robot">
            <g stroke="#00a486" stroke-width="7" stroke-linecap="round" fill="none">
              <path d="M33 95v7h-4m32-7v7h4" />
              <path class="arm" d="M20 79Q8 80 9 91" />
              <path class="wave" d="M75 76q13 5 18-10" />
            </g>
            <path class="sprout" d="M47 56Q31 54 31 43q15 0 16 12 1-18 17-18-1 15-17 19" fill="#13c89e" />
            <rect x="16" y="53" width="63" height="45" rx="17" fill="url(#mint)" />
            <rect x="23" y="59" width="49" height="29" rx="12" fill="#edfff9" />
            <g fill="none" stroke="#144b41" stroke-linecap="round" stroke-width="3">
              <path class="eyes" d="M36 69v4m23-4v4" />
              <path d="M43 75q4 6 9 0" />
            </g>
            <path d="M29 77h5m27 0h5" stroke="#ffb289" stroke-linecap="round" stroke-width="3" />
            <path d="M43 93h9" stroke="#d4fff1" stroke-width="2" stroke-linecap="round" />
          </g>
        </svg>
        <h1>{{ resetting ? "找回密码" : registering ? "创建账号" : "欢迎回来" }}</h1>
      </div>
      <p v-if="resetting" class="subtitle">用注册邮箱验证身份，重置后所有设备都需重新登录。</p>
      <p v-else class="subtitle">
        {{ registering ? "验证邮箱后，开始建立你的代码片段库。" : "登录码仓，继续整理代码、记录笔记和复习。" }}
      </p>

      <el-form
        ref="formRef"
        class="auth-card"
        :model="form"
        :rules="rules"
        label-position="top"
        hide-required-asterisk
        novalidate
        @submit.prevent="handleSubmit"
      >
        <el-form-item label="邮箱" prop="email">
          <el-input
            v-model="form.email"
            name="email"
            type="email"
            inputmode="email"
            autocomplete="email"
            :disabled="busy"
            :maxlength="254"
            :prefix-icon="Message"
            placeholder="请输入邮箱地址"
          />
        </el-form-item>
        <el-form-item v-if="!resetting" label="密码" prop="password">
          <button v-if="!registering" type="button" class="forgot" :disabled="busy" @click="switchMode('reset')">
            忘记密码？
          </button>
          <el-input
            v-model="form.password"
            name="password"
            type="password"
            :autocomplete="registering ? 'new-password' : 'current-password'"
            :disabled="busy"
            show-password
            :prefix-icon="Lock"
            :placeholder="registering ? '请设置 6 到 32 位密码' : '请输入密码'"
          />
        </el-form-item>

        <template v-if="needsVerification">
          <!-- 仅首次发信或主动申请重发时显示图片，原邮件仍可用于提交 -->
          <el-form-item v-if="needsImage" :label="receipt ? '图片验证码（仅重发时填写）' : '图片验证码'" prop="captchaCode">
            <div class="pair">
              <el-input
                ref="captchaInput"
                v-model="form.captchaCode"
                name="captchaCode"
                maxlength="4"
                autocomplete="off"
                :disabled="busy"
                :prefix-icon="Picture"
                placeholder="输入图中字符"
                @keydown.enter.prevent="handleSend"
              />
              <button
                type="button"
                class="captcha"
                aria-label="刷新图片验证码"
                title="看不清？点击换一张"
                :disabled="busy || refreshing"
                @click="refreshCaptcha"
              >
                <img v-if="image" :src="image.image" alt="图片验证码" />
                <span v-else>{{ refreshing ? "正在加载" : "重新加载" }}</span>
                <el-icon><RefreshRight /></el-icon>
              </button>
            </div>
          </el-form-item>
          <p v-else class="sent" role="status">
            <el-icon><CircleCheckFilled /></el-icon>
            <span v-if="resetting">若邮箱已注册，请在 {{ validMinutes }} 分钟内查收并填写验证码</span>
            <span v-else>验证码已发送，请在 {{ validMinutes }} 分钟内查收并填写</span>
          </p>
          <el-form-item label="邮箱验证码" prop="emailCode">
            <div class="pair">
              <el-input
                v-model="form.emailCode"
                name="emailCode"
                autocomplete="one-time-code"
                inputmode="numeric"
                maxlength="6"
                :prefix-icon="Key"
                :disabled="busy"
                placeholder="输入 6 位数字"
              />
              <el-button
                type="primary"
                plain
                class="send-code"
                :disabled="!!remaining || refreshing || busy || (needsImage && !image)"
                :loading="sending"
                @click="handleSend"
              >
                {{ sendLabel }}
              </el-button>
            </div>
          </el-form-item>
        </template>

        <template v-if="resetting">
          <el-form-item label="新密码" prop="password">
            <el-input
              v-model="form.password"
              name="newPassword"
              type="password"
              autocomplete="new-password"
              :disabled="busy"
              show-password
              :prefix-icon="Lock"
              placeholder="请设置 6 到 32 位新密码"
            />
          </el-form-item>
          <el-form-item label="确认新密码" prop="confirmPassword">
            <el-input
              v-model="form.confirmPassword"
              name="confirmPassword"
              type="password"
              autocomplete="new-password"
              :disabled="busy"
              show-password
              :prefix-icon="Lock"
              placeholder="请再次输入新密码"
            />
          </el-form-item>
        </template>

        <el-button class="submit" type="primary" native-type="submit" :loading="submitting" :disabled="busy">
          {{ resetting ? "重置密码" : registering ? "注册并登录" : "登录" }} <el-icon><Right /></el-icon>
        </el-button>
      </el-form>
    </main>
  </div>
</template>

<script setup lang="ts">
// 登录表单负责交互与倒计时，发码和注册资格由服务端决定
import { computed, nextTick, onUnmounted, reactive, ref, watch } from "vue"
import { useRoute, useRouter } from "vue-router"
import { Key, Lock, Message, Picture } from "@element-plus/icons-vue"
import { ElMessage, type FormInstance, type FormRules, type InputInstance } from "element-plus"
import { getCaptcha, login, register, resetPassword, sendEmailCode, type CaptchaVO } from "@/api/auth"
import { useUserStore } from "@/stores/user"

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const formRef = ref<FormInstance>()
const form = reactive({ email: "", password: "", confirmPassword: "", captchaCode: "", emailCode: "" })
const email = computed(() => form.email.trim().toLowerCase())
type AuthMode = "login" | "register" | "reset"
const mode = ref<AuthMode>("login")
const registering = computed(() => mode.value === "register")
const resetting = computed(() => mode.value === "reset")
const needsVerification = computed(() => mode.value !== "login")

const submitting = ref(false)
const sending = ref(false)
const busy = computed(() => submitting.value || sending.value)
const image = ref<CaptchaVO>()
const captchaInput = ref<InputInstance>()
const refreshing = ref(false)
const receipt = ref("")
const remaining = ref(0)
const validMinutes = ref(0)
const resending = ref(false)
const needsImage = computed(() => !receipt.value || resending.value)
const sendLabel = computed(() => {
  if (remaining.value) {
    return remaining.value + " 秒后重发"
  }
  return resending.value ? "确认重发" : receipt.value ? "重新获取" : "获取验证码"
})
let timer: number | undefined
let imageVersion = 0

// 两个验证码分阶段校验，登录不需要验证码
const rules: FormRules = {
  email: [
    { required: true, message: "请填写邮箱", trigger: "blur" },
    { type: "email", transform: (value: string) => value.trim(), message: "请输入有效的邮箱地址", trigger: "blur" }
  ],
  password: [
    { required: true, message: "请输入密码", trigger: "blur" },
    { min: 6, max: 32, message: "密码长度为 6 到 32 位", trigger: "blur" }
  ],
  confirmPassword: [
    { required: true, message: "请再次输入新密码", trigger: "blur" },
    {
      validator: (_rule, value, callback) => {
        callback(value === form.password ? undefined : new Error("两次输入的新密码不一致"))
      },
      trigger: "blur"
    }
  ],
  captchaCode: [
    { required: true, pattern: /^[a-zA-Z0-9]{4}$/, message: "请输入四位图片验证码", trigger: "blur" }
  ],
  emailCode: [
    { required: true, pattern: /^[0-9]{6}$/, message: "请输入六位邮箱验证码", trigger: "blur" }
  ]
}

// 只展示最后一次请求的图片，切换模式时丢弃旧请求
async function refreshCaptcha(): Promise<void> {
  const version = ++imageVersion
  refreshing.value = true
  image.value = undefined
  form.captchaCode = ""
  formRef.value?.clearValidate("captchaCode")
  try {
    const result = await getCaptcha()
    if (version === imageVersion) {
      image.value = result
    }
  } catch {
    // 请求拦截器已展示失败原因，保留手动刷新入口
    return
  } finally {
    if (version === imageVersion) {
      refreshing.value = false
    }
  }
}

// 邮箱、模式或验证有效期变化时撤销前端回执
function resetVerification(): void {
  window.clearInterval(timer)
  resending.value = false
  receipt.value = ""
  remaining.value = 0
  form.emailCode = ""
  formRef.value?.clearValidate("emailCode")
}

// 邮件发送成功后按服务端时长计时，切换后台标签页不会延长有效期
function startCountdown(retryAfter: number, expiresIn: number): void {
  window.clearInterval(timer)
  const start = Date.now()
  remaining.value = retryAfter
  validMinutes.value = Math.ceil(expiresIn / 60)
  timer = window.setInterval(() => {
    const elapsed = Math.floor((Date.now() - start) / 1000)
    if (elapsed >= expiresIn) {
      resetVerification()
      ElMessage.info("邮箱验证码已过期，请重新获取")
      void refreshCaptcha()
      return
    }
    remaining.value = Math.max(0, retryAfter - elapsed)
  }, 1000) // 每秒更新发送按钮
}

// 模式切换仅保留邮箱，密码与验证码不跨模式复用
async function switchMode(next: AuthMode): Promise<void> {
  mode.value = next
  imageVersion++
  image.value = undefined
  refreshing.value = false
  form.password = ""
  form.confirmPassword = ""
  form.captchaCode = ""
  resetVerification()
  await nextTick()
  formRef.value?.clearValidate()
  if (needsVerification.value) {
    await refreshCaptcha()
  }
}

watch(email, () => {
  if (receipt.value) {
    resetVerification()
    void refreshCaptcha()
  }
})

// 图片答案在服务端一次性使用，失败后换图再试
async function handleSend(): Promise<void> {
  if (busy.value || remaining.value || refreshing.value) {
    return
  }
  // 用户主动重发时再获取新图片，避免冷却结束后图片提前过期
  if (!needsImage.value) {
    resending.value = true
    await refreshCaptcha()
    captchaInput.value?.focus()
    return
  }
  const valid = await formRef.value?.validateField(["email", "captchaCode"]).catch(() => false)
  if (!valid || busy.value || !image.value) {
    return
  }
  sending.value = true
  try {
    const result = await sendEmailCode({
      email: email.value,
      captchaId: image.value.captchaId,
      captchaCode: form.captchaCode.trim()
    }, resetting.value ? "reset" : "register")
    receipt.value = result.verificationId
    resending.value = false
    image.value = undefined
    form.emailCode = ""
    form.captchaCode = ""
    formRef.value?.clearValidate("emailCode")
    startCountdown(result.retryAfter, result.expiresIn)
  } catch {
    await refreshCaptcha()
  } finally {
    sending.value = false
  }
}

// 回执证明图片校验已通过，提交时只验证同一邮箱收到的邮件码
async function handleSubmit(): Promise<void> {
  if (busy.value) {
    return
  }
  if (needsVerification.value && !receipt.value) {
    ElMessage.warning("请先填写图片验证码并获取邮箱验证码")
    return
  }
  const fields = needsVerification.value ? ["email", "password", "emailCode"] : ["email", "password"]
  if (resetting.value) {
    fields.push("confirmPassword")
  }
  const valid = await formRef.value?.validateField(fields).catch(() => false)
  if (!valid || busy.value) {
    return
  }
  submitting.value = true
  try {
    if (resetting.value) {
      await resetPassword({
        email: email.value,
        verificationId: receipt.value,
        emailCode: form.emailCode,
        newPassword: form.password
      })
      await switchMode("login")
      ElMessage.success("密码已重置，请使用新密码登录")
      return
    }
    const account = { email: email.value, password: form.password }
    const data = registering.value
      ? await register({ ...account, verificationId: receipt.value, emailCode: form.emailCode })
      : await login(account)
    userStore.setLogin(data.token, data.user)
    ElMessage.success(registering.value ? "注册成功" : "登录成功")
    const redirect = route.query.redirect
    await router.replace(typeof redirect === "string" && /^\/(?!\/)/.test(redirect) ? redirect : "/snippet")
  } catch {
    // 统一错误提示由请求拦截器处理，允许更正密码或邮件码
    return
  } finally {
    submitting.value = false
  }
}

onUnmounted(() => {
  window.clearInterval(timer)
  imageVersion++
})
</script>

<style lang="scss" scoped>
/* 账号入口沿用全站薄荷点阵，桌面和手机使用同一套表单 */
.auth-page {
  min-height: 100svh;
  display: flex;
  flex-direction: column;
}

.auth-header {
  background: var(--cv-panel);
  border-bottom: 1px solid #ebf4ef;
}

.header-inner, .brand, .switch-mode, .switch-mode button, .intro, .sent {
  display: flex;
  align-items: center;
}

.header-inner {
  margin: auto;
  width: min(1160px, 100% - 48px);
  height: 68px;
  justify-content: space-between;
}

.brand {
  gap: 10px;
  font-size: 19px;
  font-weight: 750;
  letter-spacing: -0.4px;
}

.switch-mode {
  font-size: 14px;
  color: var(--cv-text-secondary);
  gap: 6px;
  button {
    min-height: 40px;
    gap: 6px;
    font-weight: 600;
    color: var(--cv-primary);
    &:hover { color: var(--el-color-primary-dark-2); }
  }
}

/* 小助手和标题组成一个整体，短屏允许自然滚动 */
.auth-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  padding: 56px 18px clamp(72px, 12vh, 148px);
}

.intro {
  gap: 14px;
  justify-content: center;
  h1 {
    margin: 0;
    font-size: clamp(30px, 4vw, 38px);
    font-weight: 750;
    letter-spacing: 0.03em;
  }
}

.mascot {
  display: block;
  flex: none;
  width: 96px;
  margin-top: -36px;
  overflow: visible;
  filter: drop-shadow(0 3px 2px rgba(23, 112, 81, 0.08));

  /* 登录和注册页自动播放，关节原点使用 SVG 自身坐标 */
  --hello: 5.6s ease-in-out infinite;
  .robot { transform-origin: 48px 105px; animation: hop var(--hello); }
  .ground { transform-origin: 48px 105px; animation: shadow-pulse var(--hello); }
  .wave { transform-origin: 75px 76px; animation: wave-hand var(--hello); }
  .arm { transform-origin: 20px 79px; animation: swing-arm var(--hello); }
  .eyes { transform-origin: 48px 71px; animation: blink var(--hello); }
  .sprout { transform-origin: 47px 55px; animation: sway var(--hello); }
  .greeting { transform-origin: 28px 40px; animation: say-hi var(--hello); }
  .sun { transform-origin: 85px 33px; animation: sunshine 24s linear infinite; }
}

/* 蹲下蓄力、轻跳、落地回弹，停顿时保持微小呼吸 */
@keyframes hop {
  0%, 26%, 69%, 100% { transform: none; }
  4%, 19% { transform: scale(1.03, 0.94); }
  11% { transform: translateY(-6px) rotate(-3deg) scale(0.99, 1.02); }
  23% { transform: scale(0.99, 1.02); }
  47%, 85% { transform: scale(1.01, 0.97); }
}

@keyframes shadow-pulse {
  0%, 20%, 100% { transform: none; opacity: 1; }
  11% { transform: scaleX(0.78); opacity: 0.55; }
}

/* 抬手连挥两次，另一只手随起跳轻摆 */
@keyframes wave-hand {
  0%, 32%, 100% { transform: none; }
  7%, 17% { transform: rotate(-43deg); }
  12%, 22% { transform: rotate(14deg); }
  27% { transform: rotate(-20deg); }
}

@keyframes swing-arm {
  0%, 27%, 100% { transform: none; }
  11% { transform: rotate(23deg); }
  20% { transform: rotate(-9deg); }
}

/* 眨眼避开起跳最高点，新芽稍晚回正 */
@keyframes blink {
  0%, 18%, 22%, 72%, 76%, 100% { transform: none; }
  20%, 74% { transform: scaleY(0.14); }
}

@keyframes sway {
  0%, 32%, 100% { transform: none; }
  9%, 60% { transform: rotate(10deg); }
  18% { transform: rotate(-14deg); }
  25% { transform: rotate(7deg); }
  82% { transform: rotate(-7deg); }
}

/* 气泡随招手上扬，太阳独立慢转 */
@keyframes say-hi {
  0%, 35%, 100% { transform: none; }
  4% { transform: scale(0.91); }
  11% { transform: translateY(-9px) rotate(-5deg) scale(1.08); }
  20% { transform: translateY(-3px) rotate(2deg); }
  27%, 70% { transform: translateY(-5px); }
}

@keyframes sunshine {
  to { transform: rotate(1turn); }
}

.subtitle {
  margin: 20px 0 32px;
  color: var(--cv-text-secondary);
  font-size: 15px;
  text-align: center;
  line-height: 1.7;
}

/* 白色卡片与输入区用同一条浅绿边线 */
.auth-card {
  width: min(100%, 450px);
  background: var(--cv-panel);
  border: 1px solid var(--cv-border);
  border-radius: 24px;
  padding: 32px 36px 36px;
  box-shadow: 0 2px 3px rgba(26, 74, 56, 0.05), 0 14px 40px rgba(26, 74, 56, 0.04);
  :deep(.el-form-item) {
    margin-bottom: 24px;
  }
  :deep(.el-form-item__label) {
    font-size: 14px;
    font-weight: 600;
    line-height: 22px;
    color: var(--cv-text);
  }
  :deep(.el-input__wrapper) {
    height: 46px;
    padding-inline: 14px;
    border-radius: 11px;
  }
  :deep(.el-input__inner) {
    font-size: 14px;
  }
  :deep(.el-input__prefix) {
    font-size: 17px;
    color: #638277;
  }
}

.submit {
  width: 100%;
  height: 48px;
  border-radius: 12px;
  font-weight: 600;
  font-size: 16px;
  margin-top: 4px;
  box-shadow: 0 4px 10px rgba(0, 132, 98, 0.13);
  .el-icon { margin-left: 8px; }
}

/* 图片与发码按钮同宽，输入框可在小屏收缩 */
.verifying {
  padding-block: 56px 40px;
  .subtitle { margin: 14px 0 24px; }
}

/* 与密码标签对齐，保留独立的键盘焦点 */
.forgot {
  position: absolute;
  right: 0;
  top: -32px;
  color: var(--cv-primary);
  font-size: 14px;
  line-height: 24px;
  font-weight: 500;
  &:hover { color: var(--el-color-primary-dark-2); }
}

.pair {
  width: 100%;
  display: grid;
  grid-template-columns: minmax(0, 1fr) 148px;
  gap: 10px;
}

.captcha, .send-code {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 46px;
  font-size: 14px;
  border-radius: 11px;
  color: var(--cv-primary);
}

.captcha {
  background: #e4f8f0;
  border: 1px solid #caeee0;
  gap: 3px;
  overflow: hidden;
  img { width: 78%; }
}

.sent {
  gap: 6px;
  color: var(--cv-primary);
  background: var(--el-color-primary-light-9);
  border-radius: 10px;
  padding: 10px 12px;
  font-size: 13px;
  margin-bottom: 18px;
}

/* 手机端保留足够的验证码点击面积 */
@media (max-width: 520px) {
  .header-inner { width: calc(100% - 36px); height: 60px; }
  .brand { gap: 6px; font-size: 16px; }
  .brand img { width: 30px; height: 30px; }
  .switch-mode span { display: none; }
  .auth-main { padding-inline: 14px; }
  .intro { gap: 8px; }
  .mascot { width: 78px; margin-top: -26px; }
  .subtitle { font-size: 13px; }
  .auth-card {
    border-radius: 20px;
    padding: 24px 20px;
    :deep(.el-input__wrapper) { padding-inline: 10px; }
    :deep(.pair .el-input__prefix) { display: none; }
  }
  .pair { grid-template-columns: minmax(0, 1fr) 116px; gap: 8px; }
  .send-code { padding-inline: 4px; }
}
</style>
