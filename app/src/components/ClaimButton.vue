<script setup lang="ts">
import { computed } from 'vue'
import { claimCoupon } from '@/api/coupon'
import { useUserStore } from '@/stores/user'
import type { Coupon } from '@/types/coupon'
import { goLogin } from '@/utils/nav'
import { toast } from '@/utils/ui'
import { useSubmit } from '@/utils/useSubmit'
import AppButton from './AppButton.vue'

/** 券右边的“领取”按钮，领券中心和商品页都用 */
const props = defineProps<{ coupon: Coupon }>()
const emit = defineEmits<{ claimed: [] }>()
const user = useUserStore()

const label = computed(() => {
  if (props.coupon.canClaim) return '领取'
  return props.coupon.claimedByMe ? '已领到' : '领完了'
})

const { busy, submit } = useSubmit(async () => {
  if (!user.isLogin) {
    goLogin()
    return
  }
  await claimCoupon(props.coupon.id)
  toast('领到了，结算时会自动用上')
  emit('claimed')
})
</script>

<template>
  <AppButton small :busy="busy" busy-text="领取中" :disabled="!coupon.canClaim" @press="submit()">{{ label }}</AppButton>
</template>
