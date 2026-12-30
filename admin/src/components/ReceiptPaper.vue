<script setup lang="ts">
/** 小票的纸：上下两边是撕开的锯齿，里面用打印机的等宽字 */
defineProps<{ title?: string; note?: string }>()
</script>

<template>
  <article class="receipt-paper-root">
    <div class="inner">
      <header v-if="title">
        <strong>{{ title }}</strong>
        <span v-if="note">{{ note }}</span>
      </header>
      <slot />
    </div>
  </article>
</template>

<style scoped>
/* 阴影要用 filter：box-shadow 只认方框，不会跟着锯齿走 */
.receipt-paper-root {
  padding: 7px 0;
  font-family: var(--gj-font-receipt);
  font-size: 13px;
  line-height: 1.7;
  filter: drop-shadow(0 1px 3px rgb(29 29 31 / 16%));
}

.receipt-paper-root::before,
.receipt-paper-root::after {
  display: block;
  height: 7px;
  margin-top: -7px;
  background: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='14' height='7'%3E%3Cpath d='M0 7L7 0l7 7z' fill='%23fff'/%3E%3C/svg%3E")
    repeat-x;
  content: '';
}

.receipt-paper-root::after {
  margin-top: 0;
  margin-bottom: -7px;
  transform: scaleY(-1);
}

.inner {
  padding: 16px 20px 18px;
  background: #ffffff;
}

header {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-bottom: 12px;
  padding-bottom: 12px;
  border-bottom: 1px dashed #b5b4ac;
}

header strong {
  font-size: 16px;
  letter-spacing: 4px;
}

header span {
  color: var(--gj-sub);
  font-size: 12px;
}
</style>
