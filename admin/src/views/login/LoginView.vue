<script setup lang="ts">
import type { FormInstance, FormRules } from 'element-plus'
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import BrandMark from '@/components/BrandMark.vue'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const formRef = ref<FormInstance>()
const form = reactive({ phone: '', password: '' })
const busy = ref(false)
const error = ref('')

const rules: FormRules = {
  phone: [
    { required: true, message: '请填手机号', trigger: 'blur' },
    { pattern: /^1\d{10}$/, message: '手机号是 11 位数字', trigger: 'blur' },
  ],
  password: [{ required: true, message: '请填密码', trigger: 'blur' }],
}

function fillDemo() {
  form.phone = '13900000001'
  form.password = 'admin123'
  formRef.value?.clearValidate()
}

async function submit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid || busy.value) return
  busy.value = true
  error.value = ''
  try {
    await userStore.login(form.phone, form.password)
    const redirect = route.query.redirect
    // 只认站内地址，避免别人拼个链接把人带到外面去
    const target = typeof redirect === 'string' && /^\/(?!\/)/.test(redirect) ? redirect : '/dashboard'
    await router.replace(target)
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <div class="login">
    <section class="slogan">
      <p class="brand"><BrandMark :size="34" /> 万选管理端</p>
      <h1>搜得到，<br />算得清，<br />抢不超。</h1>
    </section>

    <!-- 登录框本身就是一张挂起来的大价签 -->
    <section class="hang">
      <div class="hung">
        <svg class="string" width="140" height="420" viewBox="0 0 140 420" aria-hidden="true">
          <path fill="none" stroke="#1D1D1F" stroke-width="2.5" d="M128 0Q20 210 74 418" />
        </svg>
        <el-form
          ref="formRef"
          class="card"
          :model="form"
          :rules="rules"
          label-position="top"
          size="large"
          hide-required-asterisk
          @submit.prevent="submit"
        >
          <span class="hole" />
          <h2>登录</h2>
          <el-form-item label="手机号" prop="phone">
            <el-input v-model.trim="form.phone" maxlength="11" autocomplete="username" autofocus />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input v-model="form.password" type="password" show-password autocomplete="current-password" />
          </el-form-item>
          <p v-if="error" class="error" role="alert">{{ error }}</p>
          <button type="submit" class="submit" :disabled="busy">{{ busy ? '正在登录' : '进去看看' }}</button>
          <p class="demo">
            演示账号 <span class="num">13900000001 / admin123</span>
            <el-button link type="primary" size="small" @click="fillDemo">填进去</el-button>
          </p>
        </el-form>
      </div>
    </section>
  </div>
</template>

<style scoped>
.login {
  display: flex;
  align-items: stretch;
  height: 100%;
  overflow: hidden;
  background: var(--gj-yellow);
}

.slogan {
  display: flex;
  flex: 1.1;
  flex-direction: column;
  justify-content: space-between;
  padding: 44px 0 56px 72px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 17px;
  font-weight: 600;
}

.slogan h1 {
  font-size: 84px;
  font-weight: 700;
  letter-spacing: 2px;
  line-height: 1.24;
}

.hang {
  display: grid;
  flex: 1;
  align-content: center;
  padding-top: 40px;
}

.hung {
  position: relative;
  width: 400px;
}

/* 绳子从顶上垂下来，末端正好落在价签的孔里（孔心离左上角各 54px） */
.string {
  position: absolute;
  bottom: calc(100% - 56px);
  left: -20px;
  z-index: 1;
}

.card {
  position: relative;
  padding: 72px 44px 32px;
  background: #ffffff;
  clip-path: polygon(64px 0, 100% 0, 100% 100%, 0 100%, 0 64px);
}

.hole {
  position: absolute;
  top: 44px;
  left: 44px;
  width: 20px;
  height: 20px;
  background: var(--gj-yellow);
  border: 3px solid var(--gj-ink);
  border-radius: 50%;
}

.card h2 {
  margin-bottom: 22px;
  font-size: 24px;
  font-weight: 600;
}

.submit {
  width: 100%;
  height: 46px;
  margin-top: 4px;
  color: #ffffff;
  font-size: 16px;
  background: var(--gj-ink);
  border: 0;
  cursor: pointer;
}

.submit:hover {
  background: #3a3a3c;
}

.submit:disabled {
  background: #8e8e8f;
  cursor: default;
}

.error {
  margin-bottom: 10px;
  color: var(--gj-price);
  font-size: 13px;
}

.demo {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 18px;
  color: var(--gj-sub);
  font-size: 13px;
}
</style>
