import Cookies from 'js-cookie'

const TokenKey = 'Admin-Token'
export const AUTH_TOKEN_CHANGED_EVENT = 'ruoyi:auth-token-changed'

export function getToken() {
  return Cookies.get(TokenKey)
}

export function setToken(token) {
  const days = Number(process.env.VUE_APP_TOKEN_EXPIRE_DAYS || 30)
  const result = Cookies.set(TokenKey, token, { expires: Number.isFinite(days) && days > 0 ? days : 30 })
  window.dispatchEvent(new CustomEvent(AUTH_TOKEN_CHANGED_EVENT, { detail: { hasToken: !!token } }))
  return result
}

export function removeToken() {
  const result = Cookies.remove(TokenKey)
  window.dispatchEvent(new CustomEvent(AUTH_TOKEN_CHANGED_EVENT, { detail: { hasToken: false } }))
  return result
}
