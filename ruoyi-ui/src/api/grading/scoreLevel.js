import request from '@/utils/request'

// 查询成绩等级配置列表
export function listScoreLevel(query) {
  return request({
    url: '/grading/scoreLevel/list',
    method: 'get',
    params: query
  })
}

// 查询成绩等级配置详细
export function getScoreLevel(levelId) {
  return request({
    url: '/grading/scoreLevel/' + levelId,
    method: 'get'
  })
}

// 新增成绩等级配置
export function addScoreLevel(data) {
  return request({
    url: '/grading/scoreLevel',
    method: 'post',
    data: data
  })
}

// 修改成绩等级配置
export function updateScoreLevel(data) {
  return request({
    url: '/grading/scoreLevel',
    method: 'put',
    data: data
  })
}

// 删除成绩等级配置
export function delScoreLevel(levelId) {
  return request({
    url: '/grading/scoreLevel/' + levelId,
    method: 'delete'
  })
}

// 成绩等级分布统计
export function getLevelDistribution(query) {
  return request({
    url: '/grading/scoreLevel/distribution',
    method: 'get',
    params: query
  })
}
