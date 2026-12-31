import request from '@/utils/request'

// 查询题目选项列表
export function listQuestionOption(query) {
  return request({
    url: '/grading/questionOption/list',
    method: 'get',
    params: query
  })
}

// 查询题目选项详细
export function getQuestionOption(optionId) {
  return request({
    url: '/grading/questionOption/' + optionId,
    method: 'get'
  })
}

// 新增题目选项
export function addQuestionOption(data) {
  return request({
    url: '/grading/questionOption',
    method: 'post',
    data: data
  })
}

// 修改题目选项
export function updateQuestionOption(data) {
  return request({
    url: '/grading/questionOption',
    method: 'put',
    data: data
  })
}

// 删除题目选项
export function delQuestionOption(optionId) {
  return request({
    url: '/grading/questionOption/' + optionId,
    method: 'delete'
  })
}
