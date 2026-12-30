<script setup lang="ts">
import { ref } from 'vue'
import { fetchMyCoupons } from '@/api/coupon'
import AppButton from '@/components/AppButton.vue'
import CouponTicket from '@/components/CouponTicket.vue'
import LoadView from '@/components/LoadView.vue'
import LoginGate from '@/components/LoginGate.vue'
import NavHead from '@/components/NavHead.vue'
import TabStrip from '@/components/TabStrip.vue'
import { useUserStore } from '@/stores/user'
import type { CouponStatus } from '@/types/coupon'
import { go } from '@/utils/nav'
import { useLoad } from '@/utils/useLoad'
import { useShow } from '@/utils/useShow'

const TABS: { key: CouponStatus; name: string }[] = [
  { key: 'UNUSED', name: '没用的' },
  { key: 'USED', name: '用过的' },
  { key: 'EXPIRED', name: '过期的' },
]

const user = useUserStore()
const status = ref<CouponStatus>('UNUSED')
const { data, firstLoading, blockError, load } = useLoad(() => fetchMyCoupons(status.value))

function choose(key: CouponStatus) {
  status.value = key
  // 先清空，免得“用过的”页签下短暂显示着没用的券
  data.value = null
  load()
}

useShow(() => {
  if (user.isLogin) load()
})
</script>

<template>
  <view>
    <NavHead title="我的券" />
    <TabStrip :tabs="TABS" :active="status" @choose="choose" />
    <view class="wrap">
      <LoginGate tip="登录后就能看到自己的券">
        <LoadView :loading="firstLoading" :error="blockError" :empty="!data?.length" empty-text="这里没有券" @retry="load">
          <template #action><AppButton v-if="status === 'UNUSED'" small @press="go('/pages/coupons/index')">去领券</AppButton></template>
          <CouponTicket v-for="c in data" :key="c.userCouponId ?? c.id" :coupon="c" :dim="status !== 'UNUSED'">
            <AppButton v-if="status === 'UNUSED'" kind="plain" small @press="go('/pages/home/index')">去用</AppButton>
            <text v-else class="muted small">{{ status === 'USED' ? '用过了' : '过期了' }}</text>
          </CouponTicket>
        </LoadView>
      </LoginGate>
    </view>
  </view>
</template>
