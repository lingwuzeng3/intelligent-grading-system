import { getActiveSiteConfig } from '@/api/system/siteConfig'
import defaultLogo from '@/assets/logo/logo.png'

const baseUrl = process.env.VUE_APP_BASE_API || ''

/**
 * 品牌 Logo 统一开关。
 * 系统统一使用内置校徽（src/assets/logo/logo.png，即侧边栏那个绿色校徽），
 * 不再读取站点配置里上传的 logo/favicon —— 官网、登录页、侧边栏、顶部导航全部一致。
 * 站点配置中的 logo/favicon 字段仍保留在库里（配置页不受影响），
 * 以后要恢复「上传即生效」，把它改成 false 即可，其余逻辑不用动。
 */
const USE_BUILTIN_LOGO = true

let cachePromise = null

/**
 * 加载当前（默认）生效的站点品牌配置（结果缓存，成功后各端共用）
 * @param {boolean} force 是否强制重新拉取
 * @returns {Promise<object>} 站点配置对象，失败或为空时返回 {}
 */
export function loadSiteConfig(force = false) {
  if (cachePromise && !force) return cachePromise
  cachePromise = getActiveSiteConfig()
    .then(res => {
      const d = res && res.data
      return d || {}
    })
    .catch(() => ({}))
  return cachePromise
}

/**
 * 解析 Logo 地址
 * 规则：
 *   1. http(s) 开头 → 直接返回完整 URL
 *   2. / 开头（如 /profile/xxx.png）→ 拼接 baseURL 后返回（确保前后端分离部署时可访问）
 *   3. 空值或其他 → 回退到默认 logo
 * @param {object} config 站点配置对象
 */
export function resolveLogo(config) {
  if (USE_BUILTIN_LOGO) return defaultLogo
  const value = (config && (config.logo || config.favicon)) || ''
  if (!value) return defaultLogo
  // 完整 URL（http/https 或 // 开头的协议相对路径）直接返回
  if (/^(https?:)?\/\//i.test(value)) return value
  // / 开头的相对路径（如 /profile/...），拼接 baseURL
  if (/^\//.test(value)) {
    // 如果已经带了 baseUrl 前缀就直接返回
    if (baseUrl && value.indexOf(baseUrl) === 0) return value
    return baseUrl + value
  }
  // 其他情况（如纯文件名），也拼接 baseUrl + /profile/
  return defaultLogo
}

export { defaultLogo }
