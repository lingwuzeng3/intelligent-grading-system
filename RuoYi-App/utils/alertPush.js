// 应用内消息推送（本地缓存实现，不依赖第三方推送服务）
const STORAGE_KEY = 'app_pushed_alerts'

export function readPushedAlerts() {
  try {
    const list = uni.getStorageSync(STORAGE_KEY)
    return Array.isArray(list) ? list : []
  } catch (e) {
    return []
  }
}

export function pushAlert(alert) {
  if (!alert) return
  const list = readPushedAlerts()
  list.unshift({ ...alert, id: alert.id || Date.now() })
  try {
    uni.setStorageSync(STORAGE_KEY, list.slice(0, 50))
  } catch (e) {
    // 忽略缓存写入失败
  }
  uni.$emit('agriculture-alert', alert)
}

export function clearPushedAlerts() {
  try {
    uni.removeStorageSync(STORAGE_KEY)
  } catch (e) {
    // 忽略缓存清理失败
  }
  uni.$emit('agriculture-alert')
}

// 登录后启动推送：当前为本地实现，无需保活
export function startAlertPush() {}

// 退出登录时停止推送
export function stopAlertPush() {
  clearPushedAlerts()
}
