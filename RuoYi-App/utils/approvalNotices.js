// 消息页待办状态（本地缓存 + 预留服务端接口）
export const NOTICE_STATE_STORAGE_KEY = 'app_notice_state_cache'
const READ_KEYS_STORAGE_KEY = 'app_notice_read_keys'

// 阅卷业务待办
export const NOTICE_DEFS = [
  { key: 'recheck', title: '主观题待复核', icon: 'compose', path: '/pages/review/recheck' },
  { key: 'scanFailed', title: '识别异常答题卡', icon: 'camera', path: '/pages/review/task' }
]

export function buildApprovalNoticeItems(state, readKeys) {
  const data = state || {}
  const read = Array.isArray(readKeys) ? readKeys : []
  const items = []
  NOTICE_DEFS.forEach(def => {
    const count = Number(data[def.key] || 0)
    if (!count) return
    items.push({
      readKey: def.key,
      icon: def.icon,
      title: def.title,
      count: count,
      read: read.indexOf(def.key) > -1,
      path: def.path
    })
  })
  return items
}

export function hasApprovalNoticeState(state) {
  const data = state || {}
  return NOTICE_DEFS.some(def => Number(data[def.key] || 0) > 0)
}

// 服务端待办接口未接入时返回空状态
export function fetchApprovalNoticeStates() {
  return Promise.resolve({})
}

export function readApprovalNoticeStateCache() {
  try {
    const cache = uni.getStorageSync(NOTICE_STATE_STORAGE_KEY)
    return cache && typeof cache === 'object' ? cache : {}
  } catch (e) {
    return {}
  }
}

export function writeApprovalNoticeStateCache(state) {
  const next = state && typeof state === 'object' ? state : {}
  try {
    uni.setStorageSync(NOTICE_STATE_STORAGE_KEY, next)
  } catch (e) {
    // 忽略缓存写入失败
  }
  return next
}

export function readApprovalNoticeKeys() {
  try {
    const keys = uni.getStorageSync(READ_KEYS_STORAGE_KEY)
    return Array.isArray(keys) ? keys : []
  } catch (e) {
    return []
  }
}

export function writeApprovalNoticeKeys(keys) {
  const next = Array.isArray(keys) ? keys : []
  try {
    uni.setStorageSync(READ_KEYS_STORAGE_KEY, next)
  } catch (e) {
    // 忽略缓存写入失败
  }
  return next
}
