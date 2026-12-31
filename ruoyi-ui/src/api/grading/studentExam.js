import request from '@/utils/request'

// 查询学生参考记录列表
export function listStudentExam(query) {
  return request({
    url: '/grading/studentExam/list',
    method: 'get',
    params: query
  })
}

// 查询学生参考记录详细
export function getStudentExam(stuExamId) {
  return request({
    url: '/grading/studentExam/' + stuExamId,
    method: 'get'
  })
}

// 新增学生参考记录
export function addStudentExam(data) {
  return request({
    url: '/grading/studentExam',
    method: 'post',
    data: data
  })
}

// 修改学生参考记录
export function updateStudentExam(data) {
  return request({
    url: '/grading/studentExam',
    method: 'put',
    data: data
  })
}

// 删除学生参考记录
export function delStudentExam(stuExamId) {
  return request({
    url: '/grading/studentExam/' + stuExamId,
    method: 'delete'
  })
}
