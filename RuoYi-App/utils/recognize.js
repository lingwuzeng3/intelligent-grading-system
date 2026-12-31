import { recognizeSheetAsync, getRecognizeStatus, getRecognizeResult } from '@/api/grading'

const wait = ms => new Promise(resolve => setTimeout(resolve, ms))

/**
 * 提交异步识别并轮询到结束
 *
 * @param {Number} sheetId      答题卡ID
 * @param {Object} params       { examCourseId }，未关联参考记录时用于自动匹配
 * @param {Object} options      { interval=1500, maxTimes=80 }
 * @returns {Promise<Object>}   识别结果汇总（recognizedCount / correctCount / objectiveScore / absent / warnings）
 */
export function recognizeAndWait(sheetId, params = {}, options = {}) {
  const interval = options.interval || 1500
  const maxTimes = options.maxTimes || 80

  return recognizeSheetAsync(sheetId, params)
    .then(() => pollStatus(sheetId, interval, maxTimes))
    .catch(() => {
      // 提交失败：若实际已在识别中（重复点击或其它端已提交），继续轮询状态
      return getRecognizeStatus(sheetId)
        .catch(() => null)
        .then(res => {
          const status = (res && res.data) || {}
          if (status.scanStatus === '3') {
            return pollStatus(sheetId, interval, maxTimes)
          }
          return Promise.reject(new Error('提交识别失败，请稍后重试'))
        })
    })
}

function pollStatus(sheetId, interval, maxTimes) {
  let times = 0
  let errors = 0

  const step = () => {
    if (times >= maxTimes) {
      return Promise.reject(new Error('识别超时，请稍后在列表中查看状态'))
    }
    times += 1
    return wait(interval)
      .then(() => getRecognizeStatus(sheetId).catch(() => null))
      .then(res => {
        // 弱网下状态查询失败不立即中断，连续 3 次失败才报错
        if (!res) {
          errors += 1
          if (errors >= 3) {
            return Promise.reject(new Error('识别状态查询失败，请稍后重试'))
          }
          return step()
        }
        errors = 0
        const status = res.data || {}
        if (status.scanStatus === '3') {
          return step()
        }
        if (status.scanStatus === '2') {
          return Promise.reject(new Error(status.abnormalRemark || '识别失败，请人工核对答题卡'))
        }
        return getRecognizeResult(sheetId)
          .then(result => (result && result.data) || {})
          .catch(() => ({}))
      })
  }

  return step()
}
