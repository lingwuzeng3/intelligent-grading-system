const PHONE_FIELD_RE = /(phone|mobile|tel|phonenumber|\u624b\u673a\u53f7\u7801|\u624b\u673a|\u8054\u7cfb\u7535\u8bdd|\u7535\u8bdd)/i
const PHONE_NUMBER_RE = /(?:\+?86[-\s]?)?1[3-9]\d[-\s]?\d{4}[-\s]?\d{4}|0\d{2,3}[-\s]?\d{7,8}|(?:400|800)[-\s]?\d{3}[-\s]?\d{4}|[2-9]\d{6,7}/

export function normalizePhoneNumber(value) {
  const text = String(value || '').trim()
  if (!text) return ''
  const match = text.match(PHONE_NUMBER_RE)
  if (!match) return ''
  return match[0].replace(/[\s-]/g, '').replace(/^\+?86/, '')
}

export function isPhoneLikeField(key = '', label = '', value = '') {
  const fieldText = `${key || ''} ${label || ''}`
  return PHONE_FIELD_RE.test(fieldText) && !!normalizePhoneNumber(value)
}

export function dialPhone(value) {
  const phoneNumber = normalizePhoneNumber(value)
  if (!phoneNumber) {
    showPhoneToast('\u5f53\u524d\u6682\u65e0\u53ef\u62e8\u6253\u53f7\u7801')
    return false
  }

  if (typeof uni !== 'undefined' && uni.makePhoneCall) {
    uni.makePhoneCall({
      phoneNumber,
      fail: err => {
        const message = String(err && err.errMsg ? err.errMsg : '')
        if (/cancel/i.test(message)) return
        if (!dialByLink(phoneNumber)) showPhoneToast('\u5f53\u524d\u73af\u5883\u65e0\u6cd5\u62e8\u53f7')
      }
    })
    return true
  }

  if (dialByLink(phoneNumber)) return true
  showPhoneToast('\u5f53\u524d\u73af\u5883\u65e0\u6cd5\u62e8\u53f7')
  return false
}

function dialByLink(phoneNumber) {
  if (typeof window !== 'undefined' && window.location) {
    window.location.href = `tel:${phoneNumber}`
    return true
  }
  return false
}

function showPhoneToast(title) {
  if (typeof uni !== 'undefined' && uni.showToast) {
    uni.showToast({ title, icon: 'none' })
  }
}
