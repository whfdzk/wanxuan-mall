<script setup lang="ts">
const props = withDefaults(
  defineProps<{
    /** main 黄底主按钮，dark 黑底，plain 描边，text 只有字 */
    kind?: 'main' | 'dark' | 'plain' | 'text'
    small?: boolean
    disabled?: boolean
    /** 正在提交：点了没反应，防止连点两下提交两次 */
    busy?: boolean
    busyText?: string
  }>(),
  { kind: 'main', small: false, disabled: false, busy: false, busyText: '稍等…' },
)

// 事件名故意不叫 click 或 tap：这两个是浏览器和框架自己的事件名，
// 用在自定义组件上会混在一起，父组件收到的可能是鼠标事件，或者一次点击响应两次。
const emit = defineEmits<{ press: [] }>()

function onPress() {
  if (!props.disabled && !props.busy) emit('press')
}
</script>

<template>
  <button class="app-btn" :class="[kind, { small, off: disabled || busy }]" :disabled="disabled || busy" @click.stop="onPress">
    <template v-if="busy">{{ busyText }}</template>
    <slot v-else />
  </button>
</template>

<style scoped>
.app-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
  height: 46px;
  margin: 0;
  padding: 0 20px;
  border: 1.5px solid transparent;
  border-radius: 5px;
  font-size: 16px;
  font-weight: 700;
  line-height: 1;
  white-space: nowrap;
}

.app-btn.small {
  height: 34px;
  padding: 0 13px;
  border-radius: 4px;
  font-size: 14px;
}

.app-btn.main {
  background: var(--yellow);
  color: var(--ink);
}

.app-btn.main:active {
  background: var(--yellow-deep);
}

.app-btn.dark {
  background: var(--ink);
  color: #fff;
}

.app-btn.dark:active {
  background: #3a3a3d;
}

.app-btn.plain {
  background: var(--card);
  border-color: var(--ink);
  color: var(--ink);
}

.app-btn.plain:active {
  background: var(--fill);
}

.app-btn.text {
  background: transparent;
  color: var(--sub);
  font-weight: 400;
}

.app-btn.off,
.app-btn.off:active {
  background: #e6e5de;
  border-color: transparent;
  color: #85847c;
}
</style>
