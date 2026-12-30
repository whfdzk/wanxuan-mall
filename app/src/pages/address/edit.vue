<script setup lang="ts">
import { reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { fetchAddresses, saveAddress } from '@/api/user'
import AppButton from '@/components/AppButton.vue'
import CheckMark from '@/components/CheckMark.vue'
import LoadView from '@/components/LoadView.vue'
import LoginGate from '@/components/LoginGate.vue'
import NavHead from '@/components/NavHead.vue'
import type { AddressForm } from '@/types/user'
import { back } from '@/utils/nav'
import { errorText, toast } from '@/utils/ui'
import { useSubmit } from '@/utils/useSubmit'

const id = ref<number>()
const loading = ref(false)
const loadError = ref('')
const form = reactive<AddressForm>({ name: '', phone: '', detail: '', isDefault: false })

/** 没有“取一个地址”的接口，从列表里找出要改的那个 */
async function fill() {
  if (!id.value) return
  loading.value = true
  loadError.value = ''
  try {
    const found = (await fetchAddresses()).find((a) => a.id === id.value)
    if (!found) throw new Error('这个地址已经不在了')
    Object.assign(form, { name: found.name, phone: found.phone, detail: found.detail, isDefault: found.isDefault })
  } catch (err) {
    loadError.value = errorText(err)
  } finally {
    loading.value = false
  }
}

function problem(): string {
  if (!form.name.trim()) return '收货人还没填'
  if (!/^1\d{10}$/.test(form.phone)) return '手机号要填 11 位数字'
  if (form.detail.trim().length < 5) return '地址写详细一点，方便送到'
  return ''
}

const { busy, submit } = useSubmit(async () => {
  const text = problem()
  if (text) {
    toast(text)
    return
  }
  await saveAddress({ ...form, name: form.name.trim(), detail: form.detail.trim() }, id.value)
  toast('存好了')
  back()
})

onLoad((query) => {
  id.value = Number(query?.id) || undefined
  fill()
})
</script>

<template>
  <view>
    <NavHead :title="id ? '修改地址' : '新增地址'" />
    <view class="wrap">
      <LoginGate tip="登录后才能添地址">
        <LoadView :loading="loading" :error="loadError" @retry="fill">
          <view class="card">
            <view class="field"><text class="field-name">收货人</text><input v-model="form.name" class="field-input" maxlength="20" placeholder="名字" /></view>
            <view class="field"><text class="field-name">手机号</text><input v-model="form.phone" class="field-input" type="number" maxlength="11" placeholder="11 位手机号" /></view>
            <view class="field"><text class="field-name">地址</text><textarea v-model="form.detail" class="field-input field-area" auto-height maxlength="100" placeholder="省市区、街道、门牌号" /></view>
            <view class="as-default" role="checkbox" :aria-checked="form.isDefault" @click="form.isDefault = !form.isDefault"><CheckMark :on="form.isDefault" />设成默认地址</view>
          </view>
          <AppButton :busy="busy" busy-text="正在保存…" @press="submit()">保存</AppButton>
        </LoadView>
      </LoginGate>
    </view>
  </view>
</template>

<style scoped>
.field {
  display: flex;
  align-items: center;
  min-height: 52px;
  border-bottom: 1px solid var(--line);
}

.field-name {
  flex: none;
  width: 72px;
}

.field-input {
  flex: 1;
  height: 40px;
}

.field-area {
  width: auto;
  height: auto;
  min-height: 24px;
  margin: 13px 0;
}

.as-default {
  display: flex;
  align-items: center;
  gap: 8px;
  padding-top: 14px;
  cursor: pointer;
}
</style>
