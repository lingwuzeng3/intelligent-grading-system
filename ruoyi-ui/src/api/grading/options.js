import request from '@/utils/request'

// 查询复核人下拉选项
export function listReviewerOptions() {
  return request({
    url: '/grading/options/reviewers',
    method: 'get'
  })
}

// 查询阅卷/仲裁教师下拉选项（来源：教师表）
export function listTeacherOptions() {
  return request({
    url: '/grading/options/teachers',
    method: 'get'
  })
}
