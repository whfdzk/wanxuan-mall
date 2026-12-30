<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { fetchVersions, setVersion } from '@/api/versions'
import type { ModuleKey, ModuleVersion, VersionNo } from '@/api/types'
import EmptyHint from '@/components/EmptyHint.vue'
import { confirmDanger, useAction } from '@/composables/useAction'
import { useLoader } from '@/composables/useLoader'

const { data: modules, loading, error, load } = useLoader(fetchVersions)
onMounted(load)

const VERSIONS: VersionNo[] = [1, 2, 3]
const NEWEST: VersionNo = 3

/** 换完去哪里能看出差别 */
const WHERE: Record<ModuleKey, { text: string; to: string }> = {
  seckill: { text: '秒杀看板', to: '/seckill-board' },
  search: { text: '试搜', to: '/search' },
  spec: { text: '用户端的商品列表和详情', to: '' },
  price: { text: '优惠试算', to: '/price-try' },
  order: { text: '订单关单', to: '/orders' },
}

const { run } = useAction()
/** 正在切换的那个模块，只让它自己转圈 */
const switching = ref<ModuleKey | null>(null)

async function change(item: ModuleVersion, version: VersionNo) {
  if (item.version === version || switching.value) return
  const message =
    version === NEWEST
      ? `“${item.name}”换回第三版，马上生效。`
      : `“${item.name}”换到第 ${version} 版。前两版是留着做对比的，有已知的问题，用完记得换回第三版。`
  if (!(await confirmDanger('切换版本', message, `换到第 ${version} 版`))) return
  switching.value = item.module
  await run(async () => {
    await setVersion(item.module, version)
    return `${item.name}已换到第 ${version} 版`
  })
  await load()
  switching.value = null
}
</script>

<template>
  <section v-if="error && !modules" class="sheet">
    <EmptyHint error title="版本没有加载出来" :detail="error" @retry="load" />
  </section>
  <section v-else v-loading="loading && !modules" class="sheet versions">
    <table>
      <thead>
        <tr>
          <th>功能</th>
          <th v-for="version in VERSIONS" :key="version">第 {{ version }} 版</th>
          <th>换完去看</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="item in modules ?? []" :key="item.module" v-loading="switching === item.module">
          <th scope="row">
            {{ item.name }}
            <small v-if="item.version !== NEWEST" class="danger">现在用的不是第三版</small>
          </th>
          <td v-for="version in VERSIONS" :key="version">
            <button
              type="button"
              :aria-pressed="item.version === version"
              :class="{ 'gj-tag': item.version === version, on: item.version === version }"
              @click="change(item, version)"
            >
              {{ item.titles[version - 1] }}
            </button>
          </td>
          <td class="where">
            <RouterLink v-if="WHERE[item.module]?.to" :to="WHERE[item.module].to">{{ WHERE[item.module].text }}</RouterLink>
            <span v-else class="muted">{{ WHERE[item.module]?.text }}</span>
          </td>
        </tr>
      </tbody>
    </table>
    <p class="muted small note">黄色价签是正在用的。点别的格子就换，马上生效，不用重启；后端重启后会回到配置文件里写的版本。</p>
  </section>
</template>

<style scoped>
.versions {
  min-height: 320px;
  padding: 8px 20px 16px;
}

table {
  width: 100%;
  border-spacing: 0;
  table-layout: fixed;
}

thead th {
  padding: 10px 0;
  color: var(--gj-sub);
  font-size: 12px;
  font-weight: 500;
  text-align: left;
  border-bottom: 1px solid var(--gj-ink);
}

thead th:first-child,
thead th:last-child {
  width: 160px;
}

tbody th,
td {
  padding: 14px 16px 14px 0;
  text-align: left;
  border-bottom: 1px solid var(--gj-mute);
}

tbody th {
  font-size: 15px;
  font-weight: 600;
}

tbody small {
  display: block;
  font-size: 12px;
  font-weight: 400;
}

button {
  width: 100%;
  min-height: 60px;
  padding: 10px 14px;
  color: var(--gj-sub);
  font-size: 13px;
  line-height: 1.5;
  text-align: left;
  white-space: normal;
  background: var(--gj-bg);
  border: 0;
  cursor: pointer;
}

button:hover {
  color: var(--gj-ink);
  background: var(--gj-mute);
}

button.on {
  padding-left: 32px;
  color: var(--gj-ink);
  font-weight: 600;
  background: var(--gj-yellow);
  clip-path: polygon(14px 0, 100% 0, 100% 100%, 0 100%, 0 14px);
  cursor: default;
}

button.on::before {
  left: 12px;
  width: 8px;
  height: 8px;
}

.where a {
  color: var(--gj-ink);
}

.note {
  margin-top: 14px;
}
</style>
