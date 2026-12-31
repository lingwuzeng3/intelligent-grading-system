import request from '@/utils/request'

// 查询考试分析列表
export function listExamAnalysis(query) {
  return request({
    url: '/grading/examAnalysis/list',
    method: 'get',
    params: query
  })
}

// 查询考试分析详细
export function getExamAnalysis(analysisId) {
  return request({
    url: '/grading/examAnalysis/' + analysisId,
    method: 'get'
  })
}

// 新增考试分析
export function addExamAnalysis(data) {
  return request({
    url: '/grading/examAnalysis',
    method: 'post',
    data: data
  })
}

// 修改考试分析
export function updateExamAnalysis(data) {
  return request({
    url: '/grading/examAnalysis',
    method: 'put',
    data: data
  })
}

// 删除考试分析
export function delExamAnalysis(analysisId) {
  return request({
    url: '/grading/examAnalysis/' + analysisId,
    method: 'delete'
  })
}

// 按考试科目从成绩汇总生成班级分析
export function generateExamAnalysis(examCourseId) {
  return request({
    url: '/grading/examAnalysis/generate/' + examCourseId,
    method: 'post'
  })
}
