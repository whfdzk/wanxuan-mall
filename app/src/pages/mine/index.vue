<script setup lang="ts">
import { onShow } from '@dcloudio/uni-app'
import AppButton from '@/components/AppButton.vue'
import LineIcon, { type IconName } from '@/components/LineIcon.vue'
import { useCartStore } from '@/stores/cart'
import { useUserStore } from '@/stores/user'
import { go, goLogin } from '@/utils/nav'
import { confirmBox } from '@/utils/ui'

const user = useUserStore()
const cart = useCartStore()

const ORDERS: { name: string; icon: IconName; status: string }[] = [
  { name: '待付款', icon: 'wallet', status: 'UNPAID' },
  { name: '待发货', icon: 'parcel', status: 'PAID' },
  { name: '待收货', icon: 'truck', status: 'SHIPPED' },
  { name: '全部', icon: 'receipt', status: '' },
]

const ENTRIES: { name: string; tip: string; icon: IconName; path: string }[] = [
  { name: '我的券', tip: '结算时自动挑最省的', icon: 'coupon', path: '/pages/coupons/mine' },
  { name: '领券中心', tip: '看看还有什么能领', icon: 'star', path: '/pages/coupons/index' },
  { name: '秒杀专场', tip: '每人每件限一件', icon: 'bolt', path: '/pages/seckill/index' },
  { name: 'AI 导购', tip: '说需求，帮你找', icon: 'chat', path: '/pages/guide/index' },
  { name: '收货地址', tip: '', icon: 'pin', path: '/pages/address/index' },
]

onShow(() => {
  user.restore()
  cart.showBadge()
})

async function logout() {
  if (await confirmBox('退出登录', '订单和购物车都还在，下次登录能看到。', '退出')) await user.logout()
}
</script>

<template>
  <view class="wrap">
    <view class="who">
      <view class="who-pic"><LineIcon name="basket" :size="30" /></view>
      <view v-if="user.isLogin" class="grow">
        <view class="who-name one-line">{{ user.user?.nickname || '万选的客人' }}</view>
        <view class="muted small mono">{{ user.user?.phone }}</view>
      </view>
      <template v-else>
        <view class="grow who-name">还没登录</view>
        <AppButton small @press="goLogin()">登录或注册</AppButton>
      </template>
    </view>

    <view class="card">
      <view class="my-orders">
        <view v-for="o in ORDERS" :key="o.name" class="my-order" role="button" @click="go('/pages/orders/index', { status: o.status })">
          <LineIcon :name="o.icon" :size="25" /><text class="small">{{ o.name }}</text>
        </view>
      </view>
    </view>

    <view class="card entries">
      <view v-for="e in ENTRIES" :key="e.name" class="entry" role="button" @click="go(e.path)">
        <LineIcon :name="e.icon" :size="21" />
        <text>{{ e.name }}</text>
        <text class="grow muted small entry-tip">{{ e.tip }}</text>
        <LineIcon name="next" :size="15" />
      </view>
    </view>

    <AppButton v-if="user.isLogin" kind="text" @press="logout"><LineIcon name="exit" :size="17" />退出登录</AppButton>
    <view class="about muted tiny">万选是教学演示项目，商品、品牌、价格都是编的，付款也是模拟的。</view>
  </view>
</template>

<style scoped>
.who {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px 4px 20px;
}

.who-pic {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 60px;
  height: 60px;
  background: var(--yellow);
  border: 2px solid var(--ink);
  border-radius: 50%;
}

.who-name {
  font-size: 20px;
  font-weight: 700;
}

.my-orders {
  display: flex;
}

.my-order {
  display: flex;
  flex: 1;
  flex-direction: column;
  align-items: center;
  gap: 5px;
  padding: 6px 0;
  cursor: pointer;
}

.entries {
  padding: 2px 14px;
}

.entry {
  display: flex;
  align-items: center;
  gap: 11px;
  height: 54px;
  border-bottom: 1px solid var(--line);
  cursor: pointer;
}

.entry:last-child {
  border-bottom: none;
}

.entry-tip {
  text-align: right;
}

.about {
  margin-top: 16px;
  text-align: center;
}
</style>
