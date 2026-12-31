import request from '@/utils/request'

// 查询站点配置列表
export function listSiteConfig(query) {
  return request({
    url: '/system/siteConfig/list',
    method: 'get',
    params: query
  })
}

// 查询站点配置详细
export function getSiteConfig(id) {
  return request({
    url: '/system/siteConfig/' + id,
    method: 'get'
  })
}

// 获取当前（默认）生效的站点配置（官网/登录页/移动端动态读取品牌信息，匿名访问）
export function getActiveSiteConfig() {
  return request({
    url: '/system/siteConfig/active',
    method: 'get',
    headers: {
      isToken: false,
      noRelogin: true
    }
  })
}

// 获取当前（默认）生效的站点配置（后台管理使用，携带认证token）
export function getActiveSiteConfigAuth() {
  return request({
    url: '/system/siteConfig/active',
    method: 'get',
    headers: { noRelogin: true }
  })
}

// 新增站点配置
export function addSiteConfig(data) {
  return request({
    url: '/system/siteConfig',
    method: 'post',
    data: data
  })
}

// 修改站点配置
export function updateSiteConfig(data) {
  return request({
    url: '/system/siteConfig',
    method: 'put',
    data: data
  })
}

// 删除站点配置
export function delSiteConfig(ids) {
  return request({
    url: '/system/siteConfig/' + ids,
    method: 'delete'
  })
}
