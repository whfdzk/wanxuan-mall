<script setup lang="ts">
import { ref } from 'vue'
import { onLoad, onReachBottom } from '@dcloudio/uni-app'
import { fetchOrders } from '@/api/order'
import AppButton from '@/components/AppButton.vue'
import ListEnd from '@/components/ListEnd.vue'
import LoadView from '@/components/LoadView.vue'
import LoginGate from '@/components/LoginGate.vue'
import NavHead from '@/components/NavHead.vue'
import TabStrip from '@/components/TabStrip.vue'
import { useUserStore } from '@/stores/user'
import type { Order, OrderStatus } from '@/types/order'
import { go } from '@/utils/nav'
import { ORDER_TABS } from '@/utils/orderStatus'
import { usePaged } from '@/utils/usePaged'
import { useShow } from '@/utils/useShow'
import OrderCard from './OrderCard.vue'

const user = useUserStore()
const status = ref<OrderStatus | ''>('')
const list = usePaged<Order>((page) => fetchOrders(status.value, page))
const { items, loading, error, noMore, firstLoading, blockError, empty, refreshing } = list

function choose(key: OrderStatus | '') {
  status.value = key
  uni.pageScrollTo({ scrollTop: 0, duration: 0 })
  list.reload()
}

onLoad((query) => {
  status.value = (query?.status as OrderStatus) || ''
})
// 从详情页付完款、退完款回来，状态变了，所以每次显示都重新取
useShow(() => {
  if (user.isLogin) list.reload()
})
onReachBottom(list.more)
</script>

<template>
  <view>
    <NavHead title="我的订单" />
    <view class="orders-tabs"><TabStrip :tabs="ORDER_TABS" :active="status" @choose="choose" /></view>
    <view class="wrap">
      <LoginGate tip="登录后就能看到订单">
        <LoadView :loading="firstLoading" :error="blockError" :empty="empty" empty-text="这里还没有订单" @retry="list.reload()">
          <template #action><AppButton small @press="go('/pages/home/index')">去逛逛</AppButton></template>
          <view :class="{ stale: refreshing }"><OrderCard v-for="o in items" :key="o.id" :order="o" @changed="list.reload()" /></view>
          <ListEnd :loading="loading" :error="error" :no-more="noMore" @retry="list.retry()" />
        </LoadView>
      </LoginGate>
    </view>
  </view>
</template>

<style scoped>
.orders-tabs {
  position: sticky;
  top: 50px;
  z-index: 20;
  background: var(--bg);
}

.stale {
  opacity: 0.55;
}
</style>
