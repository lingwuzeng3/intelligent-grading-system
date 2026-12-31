/**
 * 统一解析资源（图片/文件）访问地址。
 *
 * 规则：
 * 1. /profile/... 直接返回相对路径，由 Nginx 的 /profile/ 静态映射直接提供，
 *    不拼业务接口前缀，避免走 Java 后端或产生 /igs-api/profile/... 这类不存在的路径。
 * 2. http(s):// 绝对地址：若是本机（localhost/127.0.0.1）或当前站点域名下的 /profile/...，
 *    统一去掉协议和域名，返回相对路径，避免环境变化后地址失效。
 * 3. 其它绝对地址（外链/CDN）原样返回。
 * 4. 其余相对地址（如后端动态生成的图片接口）拼上业务接口前缀 baseApi。
 */
export function resolveAssetUrl(url, baseApi) {
  if (!url) return ''
  const value = String(url).trim()

  if (value.startsWith('/profile/')) {
    return value
  }

  if (/^https?:\/\//i.test(value)) {
    try {
      const parsed = new URL(value)
      const host = parsed.hostname.toLowerCase()
      const currentHost = window.location.hostname.toLowerCase()
      const isLocalHost = host === 'localhost' || host === '127.0.0.1'
      if ((isLocalHost || host === currentHost) && parsed.pathname.startsWith('/profile/')) {
        return parsed.pathname + parsed.search + parsed.hash
      }
    } catch (e) {
      return value
    }
    return value
  }

  return (baseApi || '') + value
}
