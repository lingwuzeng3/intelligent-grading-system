import request from '@/utils/request'

// 查询年级信息列表
export function listGrade(query) {
  return request({
    url: '/grading/grade/list',
    method: 'get',
    params: query
  })
}

// 查询年级信息详细
export function getGrade(gradeId) {
  return request({
    url: '/grading/grade/' + gradeId,
    method: 'get'
  })
}

// 新增年级信息
export function addGrade(data) {
  return request({
    url: '/grading/grade',
    method: 'post',
    data: data
  })
}

// 修改年级信息
export function updateGrade(data) {
  return request({
    url: '/grading/grade',
    method: 'put',
    data: data
  })
}

// 删除年级信息
export function delGrade(gradeId) {
  return request({
    url: '/grading/grade/' + gradeId,
    method: 'delete'
  })
}
