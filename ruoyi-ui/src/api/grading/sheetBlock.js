import request from '@/utils/request'

// 查询题块切割图列表
export function listSheetBlock(query) {
  return request({
    url: '/grading/sheetBlock/list',
    method: 'get',
    params: query
  })
}

// 切割单张答题卡的主观题题块
export function cutSheet(sheetId) {
  return request({
    url: '/grading/sheetBlock/cut/' + sheetId,
    method: 'post'
  })
}

// 批量切割某考试科目下的全部有效答题卡
export function cutExamCourse(examCourseId) {
  return request({
    url: '/grading/sheetBlock/cutCourse/' + examCourseId,
    method: 'post'
  })
}

// 为答题卡生成匿名密号
export function generateAnonNo(sheetId) {
  return request({
    url: '/grading/sheetBlock/anon/' + sheetId,
    method: 'post'
  })
}
