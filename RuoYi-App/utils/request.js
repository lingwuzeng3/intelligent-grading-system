import store from '@/store'
import config from '@/config'
import { getToken } from '@/utils/auth'
import errorCode from '@/utils/errorCode'
import { toast, showConfirm, tansParams } from '@/utils/common'

let timeout = 10000
const baseUrl = config.baseUrl

const request = config => {
  const hideErrorToast = config.hideErrorToast === true
  // 是否需要设置 token
  const isToken = (config.headers || {}).isToken === false
  config.header = config.header || {}
  if (getToken() && !isToken) {
    config.header['Authorization'] = 'Bearer ' + getToken()
  }
  // get请求映射params参数
  if (config.params) {
    let url = config.url + '?' + tansParams(config.params)
    url = url.slice(0, -1)
    config.url = url
  }
  return new Promise((resolve, reject) => {
    uni.request({
        method: config.method || 'get',
        timeout: config.timeout ||  timeout,
        url: config.baseUrl || baseUrl + config.url,
        data: config.data,
        header: config.header,
        dataType: 'json'
      }).then(response => {
        let [error, res] = response
        if (error) {
          if (hideErrorToast) {
            reject(error)
            return
          }
          toast('接口连接异常')
          reject('接口连接异常')
          return
        }
        const code = res.data.code || 200
        const msg = errorCode[code] || res.data.msg || errorCode['default']
        if (code === 401) {
          showConfirm('您的登录状态已过期，是否重新登录？').then(res => {
            if (res.confirm) {
              store.dispatch('LogOut').then(res => {
                uni.reLaunch({ url: '/pages/login' })
              })
            }
          })
          reject('您的登录状态已过期，请重新登录。')
        } else if (code === 500) {
          if (hideErrorToast) {
            reject('500')
            return
          }
          toast(msg)
          reject('500')
        } else if (code !== 200) {
          if (hideErrorToast) {
            reject(code)
            return
          }
          toast(msg)
          reject(code)
        }
        resolve(res.data)
      })
      .catch(error => {
        let { message } = error
        if (message === 'Network Error') {
          message = '接口连接异常'
        } else if (message.includes('timeout')) {
          message = '接口请求超时'
        } else if (message.includes('Request failed with status code')) {
          message = '接口' + message.slice(-3) + '异常'
        }
        if (hideErrorToast) {
          reject(error)
          return
        }
        toast(message)
        reject(error)
      })
  })
}

export default request
