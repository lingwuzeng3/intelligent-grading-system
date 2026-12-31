import request from '@/utils/request'

// 查询题目信息列表
export function listQuestion(query) {
  return request({
    url: '/grading/question/list',
    method: 'get',
    params: query
  })
}

// 查询题目信息详细
export function getQuestion(questionId) {
  return request({
    url: '/grading/question/' + questionId,
    method: 'get'
  })
}

// 新增题目信息
export function addQuestion(data) {
  return request({
    url: '/grading/question',
    method: 'post',
    data: data
  })
}

// 录入阅读理解：一篇文章 + 多道小题一次保存
export function composeReading(data) {
  return request({
    url: '/grading/question/composeReading',
    method: 'post',
    data: data
  })
}

// 修改题目信息
export function updateQuestion(data) {
  return request({
    url: '/grading/question',
    method: 'put',
    data: data
  })
}

// 删除题目信息
export function delQuestion(questionId) {
  return request({
    url: '/grading/question/' + questionId,
    method: 'delete'
  })
}

// 直接配答案：客观题（单选/多选）同步选项的正确标记，扫描判分只认这个
export function saveQuestionAnswer(questionId, answer) {
  return request({
    url: '/grading/question/answer',
    method: 'put',
    data: { questionId: questionId, answer: answer }
  })
}

// 解析试卷文件（.docx / .pdf）：返回题目初稿，不入库
export function parseQuestionDocument(formData) {
  return request({
    url: '/grading/question/parseDocument',
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// 导入试卷文件：把确认后的题目初稿批量写入试卷
export function importQuestionDocument(data) {
  return request({
    url: '/grading/question/importDocument',
    method: 'post',
    data: data
  })
}
