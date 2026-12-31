import request from '@/utils/request'

// 查询科目信息列表
export function listCourse(query) {
  return request({
    url: '/grading/course/list',
    method: 'get',
    params: query
  })
}

// 查询科目信息详细
export function getCourse(courseId) {
  return request({
    url: '/grading/course/' + courseId,
    method: 'get'
  })
}

// 新增科目信息
export function addCourse(data) {
  return request({
    url: '/grading/course',
    method: 'post',
    data: data
  })
}

// 修改科目信息
export function updateCourse(data) {
  return request({
    url: '/grading/course',
    method: 'put',
    data: data
  })
}

// 删除科目信息
export function delCourse(courseId) {
  return request({
    url: '/grading/course/' + courseId,
    method: 'delete'
  })
}
