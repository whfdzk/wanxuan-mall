<script setup lang="ts">
import { onShow } from '@dcloudio/uni-app'
import { fetchCoupons } from '@/api/coupon'
import ClaimButton from '@/components/ClaimButton.vue'
import CouponTicket from '@/components/CouponTicket.vue'
import LineIcon from '@/components/LineIcon.vue'
import LoadView from '@/components/LoadView.vue'
import NavHead from '@/components/NavHead.vue'
import type { Coupon } from '@/types/coupon'
import { go } from '@/utils/nav'
import { useLoad } from '@/utils/useLoad'

const { data, firstLoading, blockError, load } = useLoad(fetchCoupons)

const percent = (c: Coupon) => (c.total ? Math.min(100, Math.round((c.claimed / c.total) * 100)) : 0)

onShow(load)
</script>

<template>
  <view>
    <NavHead title="领券中心">
      <template #right><view class="link" role="button" @click="go('/pages/coupons/mine')">我的券<LineIcon name="next" :size="13" /></view></template>
    </NavHead>
    <view class="wrap">
      <LoadView :loading="firstLoading" :error="blockError" :empty="!data?.length" empty-text="现在没有能领的券" @retry="load">
        <CouponTicket v-for="c in data" :key="c.id" :coupon="c" :dim="!c.canClaim && !c.claimedByMe">
          <template #extra>
            <view class="claimed"><view class="claimed-bar"><view class="claimed-fill" :style="{ width: `${percent(c)}%` }" /></view><text class="muted tiny">领走 {{ percent(c) }}%</text></view>
          </template>
          <ClaimButton :coupon="c" @claimed="load" />
        </CouponTicket>
      </LoadView>
    </view>
  </view>
</template>

<style scoped>
.claimed {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 6px;
}

.claimed-bar {
  overflow: hidden;
  width: 84px;
  height: 5px;
  background: var(--fill);
  border-radius: 3px;
}

.claimed-fill {
  height: 100%;
  background: var(--ink);
}
</style>
