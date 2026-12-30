<script setup lang="ts">
import type { Address } from '@/types/user'
import { go } from '@/utils/nav'
import AppButton from './AppButton.vue'
import BaseSheet from './BaseSheet.vue'
import LineIcon from './LineIcon.vue'

/** 选收货地址的面板，结算和秒杀都用 */
defineProps<{ show: boolean; addresses: Address[]; selectedId: number | null }>()
const emit = defineEmits<{ close: []; choose: [address: Address] }>()
</script>

<template>
  <BaseSheet :show="show" title="送到哪儿" @close="emit('close')">
    <view v-if="!addresses.length" class="muted">还没有地址，先添一个。</view>
    <view v-for="a in addresses" :key="a.id" class="addr-one" role="button" @click="emit('choose', a)">
      <view class="grow">
        <view class="strong">{{ a.name }} {{ a.phone }}</view>
        <view class="muted small">{{ a.detail }}</view>
      </view>
      <LineIcon v-if="a.id === selectedId" name="check" />
    </view>
    <template #footer>
      <AppButton class="grow" kind="plain" @press="go('/pages/address/edit')">新增地址</AppButton>
    </template>
  </BaseSheet>
</template>

<style scoped>
.addr-one {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px solid var(--line);
  cursor: pointer;
}
</style>
