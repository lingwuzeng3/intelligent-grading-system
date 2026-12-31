import request from '@/utils/request'

// 查询学生作答汇总（一个学生一张答题卡一行，含该科目全部答案）
export function getAnswerSummary(query) {
  return request({
    url: '/grading/answerDetail/summary',
    method: 'get',
    params: query
  })
}

// 查询作答明细列表
export function listAnswerDetail(query) {
  return request({
    url: '/grading/answerDetail/list',
    method: 'get',
    params: query
  })
}

// 查询作答明细详细
export function getAnswerDetail(detailId) {
  return request({
    url: '/grading/answerDetail/' + detailId,
    method: 'get'
  })
}

// 新增作答明细
export function addAnswerDetail(data) {
  return request({
    url: '/grading/answerDetail',
    method: 'post',
    data: data
  })
}

// 修改作答明细
export function updateAnswerDetail(data) {
  return request({
    url: '/grading/answerDetail',
    method: 'put',
    data: data
  })
}

// 删除作答明细
export function delAnswerDetail(detailId) {
  return request({
    url: '/grading/answerDetail/' + detailId,
    method: 'delete'
  })
}
