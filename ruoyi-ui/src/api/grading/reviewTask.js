import request from '@/utils/request'

// 查询阅卷任务列表
export function listReviewTask(query) {
  return request({
    url: '/grading/review/task/list',
    method: 'get',
    params: query
  })
}

// 提交阅卷分数
export function submitReviewScore(data) {
  return request({
    url: '/grading/review/task/submit',
    method: 'post',
    data: data
  })
}

// 仲裁打分
export function arbitrateReviewTask(data) {
  return request({
    url: '/grading/review/task/arbitrate',
    method: 'post',
    data: data
  })
}
