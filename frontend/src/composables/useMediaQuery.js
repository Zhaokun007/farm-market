import { onBeforeUnmount, onMounted, ref } from 'vue'

/**
 * 响应式断点工具：页面里用 compact 控制次要表格列是否显示。
 * 用 matchMedia 而不是监听 resize，减少无谓的重渲染。
 */
export function useMediaQuery(query) {
  const matches = ref(false)
  let media = null

  // 媒体查询变化时同步响应式结果。
  function update(event) {
    matches.value = event.matches
  }

  // 挂载时创建媒体查询监听并同步初始值。
  onMounted(() => {
    media = window.matchMedia(query)
    matches.value = media.matches
    media.addEventListener('change', update)
  })

  // 卸载时移除监听，避免内存泄漏。
  onBeforeUnmount(() => {
    media?.removeEventListener('change', update)
  })

  return matches
}
