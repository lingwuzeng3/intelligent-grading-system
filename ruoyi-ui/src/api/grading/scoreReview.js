import request from '@/utils/request'

// 查询评分复核记录列表
export function listScoreReview(query) {
  return request({
    url: '/grading/scoreReview/list',
    method: 'get',
    params: query
  })
}

// 查询评分复核记录详细
export function getScoreReview(reviewId) {
  return request({
    url: '/grading/scoreReview/' + reviewId,
    method: 'get'
  })
}

// 新增评分复核记录
export function addScoreReview(data) {
  return request({
    url: '/grading/scoreReview',
    method: 'post',
    data: data
  })
}

// 修改评分复核记录
export function updateScoreReview(data) {
  return request({
    url: '/grading/scoreReview',
    method: 'put',
    data: data
  })
}

// 删除评分复核记录
export function delScoreReview(reviewId) {
  return request({
    url: '/grading/scoreReview/' + reviewId,
    method: 'delete'
  })
}
