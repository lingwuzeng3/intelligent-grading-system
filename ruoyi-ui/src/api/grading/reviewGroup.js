import request from '@/utils/request'

// 查询阅卷题组列表
export function listReviewGroup(query) {
  return request({
    url: '/grading/review/group/list',
    method: 'get',
    params: query
  })
}

// 查询阅卷题组详细
export function getReviewGroup(groupId) {
  return request({
    url: '/grading/review/group/' + groupId,
    method: 'get'
  })
}

// 新增阅卷题组
export function addReviewGroup(data) {
  return request({
    url: '/grading/review/group',
    method: 'post',
    data: data
  })
}

// 修改阅卷题组
export function updateReviewGroup(data) {
  return request({
    url: '/grading/review/group',
    method: 'put',
    data: data
  })
}

// 删除阅卷题组
export function delReviewGroup(groupId) {
  return request({
    url: '/grading/review/group/' + groupId,
    method: 'delete'
  })
}

// 按题组配置生成阅卷任务
export function generateReviewTasks(groupId) {
  return request({
    url: '/grading/review/group/generate/' + groupId,
    method: 'post'
  })
}

// 题组阅卷进度
export function getReviewProgress(groupId) {
  return request({
    url: '/grading/review/progress/' + groupId,
    method: 'get'
  })
}
