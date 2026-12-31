import request from '@/utils/request'

// 查询参数列表
export function listConfig(query) {
  return request({
    url: '/system/config/list',
    method: 'get',
    params: query
  })
}

// 查询参数详细
export function getConfig(configId) {
  return request({
    url: '/system/config/' + configId,
    method: 'get'
  })
}

// 根据参数键名查询参数值
export function getConfigKey(configKey, config = {}) {
  return request({
    url: '/system/config/configKey/' + configKey,
    method: 'get'
    , ...config
  })
}

export const CONFIG_CHANGED_EVENT = 'ruoyi:config-changed'

function notifyConfigChanged(payload) {
  if (typeof window !== 'undefined') {
    window.dispatchEvent(new CustomEvent(CONFIG_CHANGED_EVENT, { detail: payload || {} }))
  }
  return payload
}

// 新增参数配置
export function addConfig(data) {
  return request({
    url: '/system/config',
    method: 'post',
    data: data
  }).then(res => {
    notifyConfigChanged({ configKey: data && data.configKey, configValue: data && data.configValue, action: 'add' })
    return res
  })
}

// 修改参数配置
export function updateConfig(data) {
  return request({
    url: '/system/config',
    method: 'put',
    data: data
  }).then(res => {
    notifyConfigChanged({ configKey: data && data.configKey, configValue: data && data.configValue, action: 'update' })
    return res
  })
}

// 删除参数配置
export function delConfig(configId) {
  return request({
    url: '/system/config/' + configId,
    method: 'delete'
  }).then(res => {
    notifyConfigChanged({ configId, action: 'delete' })
    return res
  })
}

// 刷新参数缓存
export function refreshCache() {
  return request({
    url: '/system/config/refreshCache',
    method: 'delete'
  }).then(res => {
    notifyConfigChanged({ action: 'refreshCache' })
    return res
  })
}
