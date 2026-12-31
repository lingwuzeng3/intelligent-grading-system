import request from '@/utils/request'

// 查询授课关系列表
export function listClassCourse(query) {
  return request({
    url: '/grading/classCourse/list',
    method: 'get',
    params: query
  })
}

// 查询授课关系详细
export function getClassCourse(id) {
  return request({
    url: '/grading/classCourse/' + id,
    method: 'get'
  })
}

// 新增授课关系
export function addClassCourse(data) {
  return request({
    url: '/grading/classCourse',
    method: 'post',
    data: data
  })
}

// 修改授课关系
export function updateClassCourse(data) {
  return request({
    url: '/grading/classCourse',
    method: 'put',
    data: data
  })
}

// 删除授课关系
export function delClassCourse(id) {
  return request({
    url: '/grading/classCourse/' + id,
    method: 'delete'
  })
}
