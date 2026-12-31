import request from '@/utils/request'

// 查询答题卡列表
export function listAnswerSheet(query) {
  return request({
    url: '/grading/answerSheet/list',
    method: 'get',
    params: query
  })
}

// 查询答题卡详细
export function getAnswerSheet(sheetId) {
  return request({
    url: '/grading/answerSheet/' + sheetId,
    method: 'get'
  })
}

// 新增答题卡
export function addAnswerSheet(data) {
  return request({
    url: '/grading/answerSheet',
    method: 'post',
    data: data
  })
}

// 修改答题卡
export function updateAnswerSheet(data) {
  return request({
    url: '/grading/answerSheet',
    method: 'put',
    data: data
  })
}

// 删除答题卡
export function delAnswerSheet(sheetId) {
  return request({
    url: '/grading/answerSheet/' + sheetId,
    method: 'delete'
  })
}

// 识别答题卡客观题（OMR 涂点判读并自动判分）
export function recognizeAnswerSheet(sheetId, examCourseId) {
  return request({
    url: '/grading/omr/recognize/' + sheetId,
    method: 'post',
    params: { examCourseId }
  })
}

// 异步识别：立即返回，前端按 sheetId 轮询状态
export function recognizeAnswerSheetAsync(sheetId, examCourseId) {
  return request({
    url: '/grading/omr/recognizeAsync/' + sheetId,
    method: 'post',
    params: { examCourseId }
  })
}

// 识别状态（scanStatus: 3 识别中 / 2 识别失败 / 1 已扫描）
export function getRecognizeStatus(sheetId) {
  return request({
    url: '/grading/omr/status/' + sheetId,
    method: 'get'
  })
}

// 识别结果汇总（识别题数、答对数、客观题得分、失败原因）
export function getRecognizeResult(sheetId) {
  return request({
    url: '/grading/omr/result/' + sheetId,
    method: 'get'
  })
}

// 按答题卡上的考号/条码自动匹配参考记录与学生
export function matchAnswerSheet(sheetId, examCourseId) {
  return request({
    url: '/grading/omr/match/' + sheetId,
    method: 'post',
    params: { examCourseId }
  })
}

// 扫描上传：按照片识别考号匹配学生并建答题卡
export function scanCreateSheet(data) {
  return request({
    url: '/grading/omr/scan',
    method: 'post',
    data: data
  })
}

// 批量标记异常卷（0正常 1缺考 2空白 3多涂 4错页 5重复卷 6模糊）
export function markAnswerSheetAbnormal(sheetIds, abnormalType, remark) {
  return request({
    url: '/grading/answerSheet/abnormal',
    method: 'put',
    data: { sheetIds, abnormalType, remark }
  })
}
