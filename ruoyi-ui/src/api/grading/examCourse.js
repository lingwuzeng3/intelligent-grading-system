import request from '@/utils/request'

// 查询考试科目列表
export function listExamCourse(query) {
  return request({
    url: '/grading/examCourse/list',
    method: 'get',
    params: query
  })
}

// 查询考试科目详细
export function getExamCourse(examCourseId) {
  return request({
    url: '/grading/examCourse/' + examCourseId,
    method: 'get'
  })
}

// 新增考试科目
export function addExamCourse(data) {
  return request({
    url: '/grading/examCourse',
    method: 'post',
    data: data
  })
}

// 修改考试科目
export function updateExamCourse(data) {
  return request({
    url: '/grading/examCourse',
    method: 'put',
    data: data
  })
}

// 删除考试科目
export function delExamCourse(examCourseId) {
  return request({
    url: '/grading/examCourse/' + examCourseId,
    method: 'delete'
  })
}
