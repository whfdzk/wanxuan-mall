<script setup lang="ts">
import { useUserStore } from '@/stores/user'
import { goLogin } from '@/utils/nav'
import AppButton from './AppButton.vue'
import LoadView from './LoadView.vue'

// 要登录才能看的内容用它包住。没登录时不发请求，只给一个登录按钮
defineProps<{ tip: string }>()
const user = useUserStore()
</script>

<template>
  <slot v-if="user.isLogin" />
  <LoadView v-else empty :empty-text="tip">
    <template #action><AppButton @press="goLogin()">去登录</AppButton></template>
  </LoadView>
</template>
