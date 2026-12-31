import request from '@/utils/request'

// 考试科目维度扫描进度
export function getScanCourseProgress() {
  return request({
    url: '/grading/scan/courseProgress',
    method: 'get'
  })
}

// 某考试科目下按班级统计扫描进度
export function getScanClassProgress(examCourseId) {
  return request({
    url: '/grading/scan/classProgress',
    method: 'get',
    params: { examCourseId }
  })
}

// 某考试科目下按学生下钻
export function getScanStudentProgress(query) {
  return request({
    url: '/grading/scan/studentProgress',
    method: 'get',
    params: query
  })
}

// 异常卷队列：未匹配考号 / 重号 / 识别失败
export function listAbnormalSheets(query) {
  return request({
    url: '/grading/scan/abnormal',
    method: 'get',
    params: query
  })
}

// 人工绑定候选人（按考试科目参考名单搜索）
export function listBindCandidates(query) {
  return request({
    url: '/grading/app/students',
    method: 'get',
    params: query
  })
}

// 人工绑定答题卡与考生
export function bindSheet(data) {
  return request({
    url: '/grading/app/sheet/bind',
    method: 'post',
    data: data
  })
}
