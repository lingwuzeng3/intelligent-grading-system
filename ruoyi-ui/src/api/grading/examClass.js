import request from '@/utils/request'

// 查询参考班级列表
export function listExamClass(query) {
  return request({
    url: '/grading/examClass/list',
    method: 'get',
    params: query
  })
}

// 查询参考班级详细
export function getExamClass(examClassId) {
  return request({
    url: '/grading/examClass/' + examClassId,
    method: 'get'
  })
}

// 新增参考班级
export function addExamClass(data) {
  return request({
    url: '/grading/examClass',
    method: 'post',
    data: data
  })
}

// 修改参考班级
export function updateExamClass(data) {
  return request({
    url: '/grading/examClass',
    method: 'put',
    data: data
  })
}

// 删除参考班级
export function delExamClass(examClassId) {
  return request({
    url: '/grading/examClass/' + examClassId,
    method: 'delete'
  })
}
