import request from '@/utils/request'

// 获取系统概览统计数据（无需登录）
export function getSystemStats() {
  return request({
    url: '/public/stats',
    method: 'get',
    headers: {
      isToken: false,
      noRelogin: true
    }
  })
}
