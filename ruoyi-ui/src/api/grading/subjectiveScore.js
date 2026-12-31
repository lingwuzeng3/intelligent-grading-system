import request from '@/utils/request'

// 查询主观题评分列表
export function listSubjectiveScore(query) {
  return request({
    url: '/grading/subjectiveScore/list',
    method: 'get',
    params: query
  })
}

// 查询主观题评分详细
export function getSubjectiveScore(subjectiveId) {
  return request({
    url: '/grading/subjectiveScore/' + subjectiveId,
    method: 'get'
  })
}

// 新增主观题评分
export function addSubjectiveScore(data) {
  return request({
    url: '/grading/subjectiveScore',
    method: 'post',
    data: data
  })
}

// 修改主观题评分
export function updateSubjectiveScore(data) {
  return request({
    url: '/grading/subjectiveScore',
    method: 'put',
    data: data
  })
}

// 删除主观题评分
export function delSubjectiveScore(subjectiveId) {
  return request({
    url: '/grading/subjectiveScore/' + subjectiveId,
    method: 'delete'
  })
}

// 对指定主观题记录重新执行 AI 评阅
export function aiScoreSubjectiveScore(subjectiveId) {
  return request({
    url: '/grading/subjectiveScore/aiScore/' + subjectiveId,
    method: 'post'
  })
}
