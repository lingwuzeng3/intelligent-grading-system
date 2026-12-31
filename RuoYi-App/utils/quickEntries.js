// 工作台快捷入口显示数量配置（本地偏好设置）
const STORAGE_KEY = 'app_quick_entry_limit'
const DEFAULT_CONFIG = { mode: 'infinite', size: 4 }

function normalize(config) {
  const data = config || {}
  const mode = data.mode === 'custom' ? 'custom' : 'infinite'
  let size = Number(data.size)
  if (!size || size < 1) size = DEFAULT_CONFIG.size
  return { mode, size }
}

export function readQuickEntryLimitConfig() {
  try {
    return normalize(uni.getStorageSync(STORAGE_KEY))
  } catch (e) {
    return { ...DEFAULT_CONFIG }
  }
}

export function writeQuickEntryLimitConfig(config) {
  const next = normalize(config)
  try {
    uni.setStorageSync(STORAGE_KEY, next)
  } catch (e) {
    // 忽略缓存写入失败
  }
  return next
}

export function quickEntryLimitSummary(config) {
  const data = normalize(config)
  return data.mode === 'custom' ? `显示 ${data.size} 个` : '全部显示'
}

// 重置业务分组配置：恢复默认快捷入口数量
export function resetBusinessGroupConfig() {
  try {
    uni.removeStorageSync(STORAGE_KEY)
  } catch (e) {
    // 忽略缓存清理失败
  }
  return { ...DEFAULT_CONFIG }
}

// 按配置裁剪快捷入口
export function applyQuickEntryLimit(list, config) {
  const data = normalize(config)
  const source = Array.isArray(list) ? list : []
  return data.mode === 'custom' ? source.slice(0, data.size) : source
}
