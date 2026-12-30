<script setup lang="ts">
import { computed, ref } from 'vue'
import AppButton from '@/components/AppButton.vue'
import NavHead from '@/components/NavHead.vue'
import { useUserStore } from '@/stores/user'
import { back } from '@/utils/nav'
import { toast } from '@/utils/ui'
import { useSubmit } from '@/utils/useSubmit'

const user = useUserStore()

const mode = ref<'login' | 'register'>('login')
const isLogin = computed(() => mode.value === 'login')
const phone = ref('')
const password = ref('')
const nickname = ref('')

/** 演示账号写在接口说明里，点一下帮着填好，省得来回翻文档 */
function fillDemo() {
  phone.value = '13800000001'
  password.value = '123456'
}

function problem(): string {
  if (!/^1\d{10}$/.test(phone.value)) return '手机号要填 11 位数字'
  if (password.value.length < 6) return '密码至少 6 位'
  if (!isLogin.value && !nickname.value.trim()) return '请填一个昵称'
  return ''
}

const { busy, submit } = useSubmit(async () => {
  const text = problem()
  if (text) {
    toast(text)
    return
  }
  if (isLogin.value) await user.login(phone.value, password.value)
  else await user.register(phone.value, password.value, nickname.value.trim())
  // 登录页是盖在原来那页上面的，返回就回到原页
  back()
})
</script>

<template>
  <view>
    <NavHead :title="isLogin ? '登录' : '注册'" />
    <view class="wrap">
      <view class="sign">
        <view class="sign-hole" />
        <view class="sign-name">万选</view>
        <view class="small">搜得到，算得清，抢不超</view>
      </view>

      <view class="card">
        <view class="login-field"><text class="login-name">手机号</text><input v-model="phone" class="login-input" type="number" maxlength="11" placeholder="11 位手机号" /></view>
        <view class="login-field"><text class="login-name">密码</text><input v-model="password" class="login-input" password maxlength="30" placeholder="至少 6 位" confirm-type="done" @confirm="submit()" /></view>
        <view v-if="!isLogin" class="login-field"><text class="login-name">昵称</text><input v-model="nickname" class="login-input" maxlength="20" placeholder="怎么称呼你" /></view>
        <AppButton class="login-go" :busy="busy" @press="submit()">{{ isLogin ? '登录' : '注册并登录' }}</AppButton>
        <AppButton kind="text" @press="mode = isLogin ? 'register' : 'login'">{{ isLogin ? '没有账号，去注册' : '已有账号，去登录' }}</AppButton>
      </view>

      <view v-if="isLogin" class="demo between">
        <view><view class="strong small">演示账号</view><view class="mono small muted">13800000001 / 123456</view></view>
        <AppButton kind="plain" small @press="fillDemo">帮我填上</AppButton>
      </view>
    </view>
  </view>
</template>

<style scoped>
/* 招牌就是一张大价签 */
.sign {
  position: relative;
  width: 218px;
  margin: 26px auto 28px;
  padding: 20px 20px 18px 46px;
  background: var(--yellow);
  border-radius: 5px;
  clip-path: polygon(26px 0, 100% 0, 100% 100%, 0 100%, 0 26px);
}

.sign-hole {
  position: absolute;
  top: 22px;
  left: 18px;
  width: 14px;
  height: 14px;
  background: var(--bg);
  border: 2.5px solid var(--ink);
  border-radius: 50%;
}

.sign-name {
  font-size: 32px;
  font-weight: 800;
  letter-spacing: 3px;
  line-height: 1.25;
}

.login-field {
  display: flex;
  align-items: center;
  height: 52px;
  border-bottom: 1px solid var(--line);
}

.login-name {
  width: 72px;
}

.login-input {
  flex: 1;
  height: 40px;
}

.login-go {
  margin-top: 18px;
}

.demo {
  padding: 12px 14px;
  border: 1.5px dashed #cbcac1;
  border-radius: 5px;
}
</style>
