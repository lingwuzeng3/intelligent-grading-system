// 列表滑动加载窗口配置（本地偏好设置）
const STORAGE_KEY = 'app_list_window_config'
const DEFAULT_CONFIG = { mode: 'custom', size: 10 }

export const LIST_WINDOW_OPTIONS = [
  { mode: 'custom', label: '自定义' },
  { mode: 'infinite', label: '无限显示' }
]

function normalize(config) {
  const data = config || {}
  const mode = data.mode === 'infinite' ? 'infinite' : 'custom'
  let size = Number(data.size)
  if (!size || size < 1) size = DEFAULT_CONFIG.size
  return { mode, size }
}

export function readListWindowConfig() {
  try {
    return normalize(uni.getStorageSync(STORAGE_KEY))
  } catch (e) {
    return { ...DEFAULT_CONFIG }
  }
}

export function writeListWindowConfig(config) {
  const next = normalize(config)
  try {
    uni.setStorageSync(STORAGE_KEY, next)
  } catch (e) {
    // 忽略缓存写入失败
  }
  return next
}

export function listWindowSummary(config) {
  const data = normalize(config)
  return data.mode === 'infinite' ? '无限显示' : `每次 ${data.size} 条`
}

// 每次加载条数：0 表示无限加载
export function listWindowSize(config) {
  const data = normalize(config)
  return data.mode === 'infinite' ? 0 : data.size
}
