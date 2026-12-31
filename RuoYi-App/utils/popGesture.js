const EDGE_WIDTH = 28
const MIN_DISTANCE = 72
const MAX_VERTICAL_DISTANCE = 48
const MAX_DURATION = 700

let backLock = false

export function enablePagePopGesture() {
  // #ifdef APP-PLUS
  if (typeof plus === 'undefined' || !plus.webview) return
  const webview = plus.webview.currentWebview && plus.webview.currentWebview()
  if (!webview || !webview.setStyle) return
  const pages = currentPages()
  webview.setStyle({ popGesture: pages.length > 1 ? 'close' : 'none' })
  // #endif
}

export function bindEdgeBackGesture(vm) {
  if (!vm || typeof document === 'undefined') return
  if (isIosAppPlus()) return
  unbindEdgeBackGesture(vm)

  const state = {
    active: false,
    startX: 0,
    startY: 0,
    startTime: 0
  }

  const touchstart = event => {
    const pages = currentPages()
    if (pages.length <= 1 || isEditableTarget(event.target)) return
    const touch = firstTouch(event)
    if (!touch || touch.clientX > EDGE_WIDTH) return
    state.active = true
    state.startX = touch.clientX
    state.startY = touch.clientY
    state.startTime = Date.now()
  }

  const touchend = event => {
    if (!state.active) return
    const touch = firstChangedTouch(event)
    const distanceX = touch ? touch.clientX - state.startX : 0
    const distanceY = touch ? touch.clientY - state.startY : 0
    const duration = Date.now() - state.startTime
    state.active = false

    if (
      distanceX >= MIN_DISTANCE &&
      Math.abs(distanceY) <= MAX_VERTICAL_DISTANCE &&
      distanceX > Math.abs(distanceY) * 1.6 &&
      duration <= MAX_DURATION
    ) {
      navigateBackOnce()
    }
  }

  const touchcancel = () => {
    state.active = false
  }

  document.addEventListener('touchstart', touchstart, { passive: true })
  document.addEventListener('touchend', touchend, { passive: true })
  document.addEventListener('touchcancel', touchcancel, { passive: true })
  vm.__edgeBackGesture = { touchstart, touchend, touchcancel }
}

export function unbindEdgeBackGesture(vm) {
  if (!vm || !vm.__edgeBackGesture || typeof document === 'undefined') return
  const handlers = vm.__edgeBackGesture
  document.removeEventListener('touchstart', handlers.touchstart)
  document.removeEventListener('touchend', handlers.touchend)
  document.removeEventListener('touchcancel', handlers.touchcancel)
  vm.__edgeBackGesture = null
}

function navigateBackOnce() {
  if (backLock || currentPages().length <= 1) return
  backLock = true
  uni.navigateBack({
    delta: 1,
    complete: () => {
      setTimeout(() => {
        backLock = false
      }, 350)
    }
  })
}

function currentPages() {
  return typeof getCurrentPages === 'function' ? getCurrentPages() : []
}

function firstTouch(event) {
  return event && event.touches && event.touches[0]
}

function firstChangedTouch(event) {
  return event && event.changedTouches && event.changedTouches[0]
}

function isEditableTarget(target) {
  if (!target) return false
  const tagName = String(target.tagName || '').toLowerCase()
  if (['input', 'textarea', 'select'].includes(tagName)) return true
  return !!(target.closest && target.closest('input, textarea, select'))
}

function isIosAppPlus() {
  return typeof plus !== 'undefined' && plus.os && /ios/i.test(String(plus.os.name || ''))
}
