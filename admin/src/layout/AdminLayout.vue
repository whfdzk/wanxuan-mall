<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import BrandMark from '@/components/BrandMark.vue'
import { confirmDanger } from '@/composables/useAction'
import { useUserStore } from '@/stores/user'
import { isUnder, SECTIONS } from './menu'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const section = computed(() => SECTIONS.find((item) => item.pages.some((page) => isUnder(route.path, page.path))))

async function logout() {
  if (!(await confirmDanger('退出登录', '退出后要重新输入账号密码。', '退出'))) return
  await userStore.logout()
  await router.replace('/login')
}
</script>

<template>
  <div class="layout">
    <header class="top">
      <RouterLink to="/dashboard" class="brand">
        <BrandMark :size="30" />
        <strong>万选</strong>
      </RouterLink>
      <nav aria-label="主菜单">
        <RouterLink
          v-for="item in SECTIONS"
          :key="item.text"
          :to="item.pages[0].path"
          class="entry"
          :class="{ 'gj-tag': item === section, active: item === section }"
        >
          {{ item.text }}
        </RouterLink>
      </nav>
      <span class="spacer" />
      <el-dropdown trigger="click">
        <button type="button" class="user">
          {{ userStore.user?.nickname ?? '管理员' }}
          <span class="num muted">{{ userStore.user?.phone }}</span>
        </button>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item @click="logout">退出登录</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </header>

    <main class="content">
      <div class="title-row">
        <h1>{{ route.meta.title }}</h1>
        <p class="muted">{{ route.meta.hint }}</p>
        <span class="spacer" />
        <nav v-if="section && section.pages.length > 1" class="tabs" :aria-label="`${section.text}里的页面`">
          <RouterLink
            v-for="page in section.pages"
            :key="page.path"
            :to="page.path"
            :class="{ on: isUnder(route.path, page.path) }"
          >
            {{ page.text }}
          </RouterLink>
        </nav>
      </div>
      <RouterView />
    </main>
  </div>
</template>

<style scoped>
.layout {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.top {
  display: flex;
  flex: none;
  align-items: center;
  gap: 40px;
  height: 58px;
  padding: 0 28px;
  background: var(--gj-surface);
  border-bottom: 1px solid var(--gj-ink);
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  color: inherit;
  text-decoration: none;
}

.brand strong {
  font-size: 19px;
  letter-spacing: 2px;
}

.top nav {
  display: flex;
  gap: 6px;
}

/* 选中和没选中占一样宽，切换时旁边的菜单不会跳 */
.entry {
  padding: 0 16px 0 24px;
  color: var(--gj-sub);
  font-size: 15px;
  line-height: 32px;
  text-decoration: none;
}

.entry:hover {
  color: var(--gj-ink);
}

.entry.active {
  color: var(--gj-ink);
  font-weight: 600;
  background: var(--gj-yellow);
  clip-path: polygon(9px 0, 100% 0, 100% 100%, 0 100%, 0 9px);
}

.entry.active::before {
  left: 9px;
  width: 6px;
  height: 6px;
}

.user {
  padding: 4px 8px;
  color: var(--gj-text);
  font-size: 13px;
  background: none;
  border: 0;
  cursor: pointer;
}

.user:hover {
  background: var(--gj-bg);
}

.content {
  flex: 1;
  padding: 22px 28px 32px;
  overflow-y: auto;
}

.title-row {
  display: flex;
  align-items: baseline;
  gap: 12px;
  margin-bottom: 16px;
}

.title-row h1 {
  font-size: 22px;
  font-weight: 600;
  line-height: 1.4;
}

.title-row p {
  font-size: 13px;
}

.tabs {
  display: flex;
  gap: 24px;
}

.tabs a {
  padding-bottom: 4px;
  color: var(--gj-sub);
  text-decoration: none;
  border-bottom: 2px solid transparent;
}

.tabs a:hover {
  color: var(--gj-ink);
}

.tabs a.on {
  color: var(--gj-ink);
  font-weight: 600;
  border-bottom-color: var(--gj-ink);
}
</style>
