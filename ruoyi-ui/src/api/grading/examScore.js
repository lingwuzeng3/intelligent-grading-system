import request from '@/utils/request'

// 查询成绩汇总列表
export function listExamScore(query) {
  return request({
    url: '/grading/examScore/list',
    method: 'get',
    params: query
  })
}

// 按考试科目重算全部学生成绩
export function recalcExamScore(examCourseId) {
  return request({
    url: '/grading/examScore/recalc/' + examCourseId,
    method: 'post'
  })
}

// 成绩统计分析（分数段、班级对比、排名分布、前十名）
export function getExamScoreStatistics(query) {
  return request({
    url: '/grading/examScore/statistics',
    method: 'get',
    params: query
  })
}

// 正答率报表（按题号与选项统计）
export function getAnswerRate(query) {
  return request({
    url: '/grading/answerDetail/rate',
    method: 'get',
    params: query
  })
}

// 查询成绩汇总详细
export function getExamScore(scoreId) {
  return request({
    url: '/grading/examScore/' + scoreId,
    method: 'get'
  })
}

// 新增成绩汇总
export function addExamScore(data) {
  return request({
    url: '/grading/examScore',
    method: 'post',
    data: data
  })
}

// 修改成绩汇总
export function updateExamScore(data) {
  return request({
    url: '/grading/examScore',
    method: 'put',
    data: data
  })
}

// 删除成绩汇总
export function delExamScore(scoreId) {
  return request({
    url: '/grading/examScore/' + scoreId,
    method: 'delete'
  })
}
