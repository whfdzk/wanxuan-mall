<script setup lang="ts">
import { fetchAddresses, removeAddress } from '@/api/user'
import AppButton from '@/components/AppButton.vue'
import LineIcon from '@/components/LineIcon.vue'
import LoadView from '@/components/LoadView.vue'
import LoginGate from '@/components/LoginGate.vue'
import NavHead from '@/components/NavHead.vue'
import { useUserStore } from '@/stores/user'
import type { Address } from '@/types/user'
import { go } from '@/utils/nav'
import { confirmBox, toast, toastError } from '@/utils/ui'
import { useLoad } from '@/utils/useLoad'
import { useShow } from '@/utils/useShow'

const user = useUserStore()
const { data, firstLoading, blockError, load } = useLoad(fetchAddresses)

async function remove(a: Address) {
  if (!(await confirmBox('删掉这个地址', a.detail, '删掉'))) return
  try {
    await removeAddress(a.id)
    toast('删掉了')
    load()
  } catch (err) {
    toastError(err)
  }
}

useShow(() => {
  if (user.isLogin) load()
})
</script>

<template>
  <view>
    <NavHead title="收货地址" />
    <view class="wrap with-bar">
      <LoginGate tip="登录后才能管理地址">
        <LoadView :loading="firstLoading" :error="blockError" :empty="!data?.length" empty-text="还没有收货地址" empty-tip="添一个，下单和秒杀都用得上" @retry="load">
          <view v-for="a in data" :key="a.id" class="card place">
            <view class="grow">
              <view class="row place-name"><text class="strong">{{ a.name }}</text><text class="mono small">{{ a.phone }}</text><text v-if="a.isDefault" class="place-default">默认</text></view>
              <view class="muted small">{{ a.detail }}</view>
            </view>
            <view class="place-btn" role="button" aria-label="修改" @click="go('/pages/address/edit', { id: a.id })"><LineIcon name="edit" :size="19" /></view>
            <view class="place-btn" role="button" aria-label="删除" @click="remove(a)"><LineIcon name="trash" :size="19" /></view>
          </view>
        </LoadView>
      </LoginGate>
    </view>
    <view v-if="user.isLogin" class="bottom-bar"><AppButton class="grow" @press="go('/pages/address/edit')">新增地址</AppButton></view>
  </view>
</template>

<style scoped>
.place {
  display: flex;
  align-items: center;
  gap: 4px;
}

.place-name {
  gap: 8px;
}

.place-default {
  padding: 0 6px;
  background: var(--yellow);
  border-radius: 3px;
  font-size: 11px;
  line-height: 18px;
}

.place-btn {
  padding: 10px;
  color: var(--sub);
  cursor: pointer;
}
</style>
