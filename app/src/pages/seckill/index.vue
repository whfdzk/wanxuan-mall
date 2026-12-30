<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { fetchSeckill } from '@/api/seckill'
import AddressPicker from '@/components/AddressPicker.vue'
import CountDigits from '@/components/CountDigits.vue'
import LineIcon from '@/components/LineIcon.vue'
import LoadView from '@/components/LoadView.vue'
import NavHead from '@/components/NavHead.vue'
import { useUserStore } from '@/stores/user'
import type { SeckillEvent, SeckillItem, SeckillState } from '@/types/seckill'
import { go, goLogin } from '@/utils/nav'
import { syncClock } from '@/utils/serverClock'
import { parseTime } from '@/utils/time'
import { toast } from '@/utils/ui'
import { useAddresses } from '@/utils/useAddresses'
import { useCountdown } from '@/utils/useCountdown'
import { useLoad } from '@/utils/useLoad'
import { usePolling } from '@/utils/usePolling'
import BuySheet from './BuySheet.vue'
import SeckillRow from './SeckillRow.vue'
import { useSeckillBuy } from './useSeckillBuy'

const STATE_TEXT: Record<SeckillState, string> = { COMING: '快开始', RUNNING: '正在抢', ENDED: '已结束' }

const user = useUserStore()
const { data, firstLoading, blockError, load } = useLoad(async () => {
  const result = await fetchSeckill()
  // 拿服务器的时间对表，手机时间不准也不影响倒计时
  syncClock(parseTime(result.now))
  return result
})

const eventId = ref<number | null>(null)
const events = computed(() => data.value?.events ?? [])
/** 没指定看哪一场时，先看正在抢的，再看快开始的 */
const event = computed<SeckillEvent | undefined>(
  () =>
    events.value.find((e) => e.id === eventId.value) ??
    events.value.find((e) => e.state === 'RUNNING') ??
    events.value.find((e) => e.state === 'COMING') ??
    events.value[0],
)

const left = useCountdown(
  () => {
    if (event.value?.state === 'RUNNING') return event.value.endAt
    return event.value?.state === 'COMING' ? event.value.startAt : null
  },
  // 数到 0 时晚半秒再取，避免比服务器早一点点，取回来还是“没开始”
  () => setTimeout(load, 500),
)

// 正在抢的时候，每 5 秒刷新一次剩余件数
const refreshing = usePolling(async () => {
  if (events.value.some((e) => e.state === 'RUNNING')) await load()
  return false
}, 5000)

const showAddress = ref(false)
const { addresses, selected: address, refresh: loadAddresses } = useAddresses()
const buying = useSeckillBuy(load)

function press(item: SeckillItem) {
  if (!user.isLogin) {
    goLogin()
    return
  }
  if (item.mine === 'BOUGHT') {
    if (item.orderId) go('/pages/orders/detail', { id: item.orderId })
    return
  }
  if (item.mine === 'QUEUING') {
    if (!buying.resume(item)) load()
    return
  }
  // 抢的时候没工夫填地址，所以要先选好
  if (!address.value) {
    showAddress.value = true
    toast('先选好收货地址，抢的时候才来得及')
    return
  }
  buying.buy(item, address.value.id)
}

onLoad((query) => {
  eventId.value = Number(query?.eventId) || null
  refreshing.start()
})
onShow(() => {
  load()
  if (user.isLogin) loadAddresses()
})
</script>

<template>
  <view>
    <NavHead title="秒杀" />
    <view class="wrap">
      <LoadView :loading="firstLoading" :error="blockError" :empty="!events.length" empty-text="今天没有秒杀" empty-tip="晚点再来看看" @retry="load">
        <view class="sessions">
          <view v-for="e in events" :key="e.id" class="session" :class="{ on: e.id === event?.id }" role="tab" @click="eventId = e.id">
            <text class="session-time mono">{{ e.startAt.slice(11, 16) }}</text>
            <text class="tiny">{{ STATE_TEXT[e.state] }}</text>
          </view>
        </view>

        <template v-if="event">
          <view class="between clock">
            <view class="grow">
              <view class="strong one-line">{{ event.name }}</view>
              <view class="muted tiny">每人每件限买 1 件，抢到要在规定时间内付款</view>
            </view>
            <view v-if="event.state !== 'ENDED'" class="clock-side">
              <text class="tiny muted">{{ event.state === 'RUNNING' ? '离结束' : '离开始' }}</text>
              <CountDigits :seconds="left" dark />
            </view>
          </view>

          <view v-if="user.isLogin && event.state !== 'ENDED'" class="send-to small" role="button" @click="showAddress = true">
            <LineIcon name="pin" :size="16" />
            <text class="grow one-line">{{ address ? `抢到就送到：${address.name}，${address.detail}` : '先选好收货地址' }}</text>
            <LineIcon name="next" :size="13" />
          </view>

          <SeckillRow v-for="item in event.items" :key="item.id" :item="item" :state="event.state" @press="press(item)" />
        </template>
      </LoadView>
    </view>

    <AddressPicker :show="showAddress" :addresses="addresses" :selected-id="address?.id ?? null" @choose="(address = $event), (showAddress = false)" @close="showAddress = false" />
    <BuySheet :phase="buying.phase.value" :item="buying.item.value" :message="buying.message.value" :order-id="buying.orderId.value" @close="buying.close()" />
  </view>
</template>

<style scoped>
.sessions {
  display: flex;
  overflow-x: auto;
  gap: 8px;
  margin-bottom: 12px;
  scrollbar-width: none;
}

.session {
  display: flex;
  flex: 1 0 84px;
  flex-direction: column;
  align-items: center;
  padding: 7px 4px;
  background: var(--card);
  border: 1px solid var(--line);
  border-radius: 5px;
  color: var(--sub);
  line-height: 1.35;
  cursor: pointer;
}

.session.on {
  background: var(--ink);
  border-color: var(--ink);
  color: var(--yellow);
}

.session-time {
  font-size: 17px;
  font-weight: 700;
}

.clock {
  gap: 10px;
  margin-bottom: 10px;
}

.clock-side {
  display: flex;
  flex: none;
  align-items: center;
  gap: 7px;
}

.send-to {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 10px;
  padding: 8px 10px;
  background: var(--fill);
  border-radius: 4px;
  cursor: pointer;
}
</style>
