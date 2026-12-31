import request from '@/utils/request'

// 查询试卷模板列表
export function listPaper(query) {
  return request({
    url: '/grading/paper/list',
    method: 'get',
    params: query
  })
}

// 查询试卷模板详细
export function getPaper(paperId) {
  return request({
    url: '/grading/paper/' + paperId,
    method: 'get'
  })
}

// 新增试卷模板
export function addPaper(data) {
  return request({
    url: '/grading/paper',
    method: 'post',
    data: data
  })
}

// 一键组卷聚合流程：一次提交考试/科目/考试科目/试卷，返回 paperId
export function composeFlowPaper(data) {
  return request({
    url: '/grading/paper/composeFlow',
    method: 'post',
    data: data
  })
}

// 修改试卷模板
export function updatePaper(data) {
  return request({
    url: '/grading/paper',
    method: 'put',
    data: data
  })
}

// 删除试卷模板
export function delPaper(paperId) {
  return request({
    url: '/grading/paper/' + paperId,
    method: 'delete'
  })
}

// 题库统计（智能组卷弹窗）
export function getBankStats(query) {
  return request({
    url: '/grading/paper/bankStats',
    method: 'get',
    params: query
  })
}

// 智能组卷
export function autoCompose(paperId, data) {
  return request({
    url: '/grading/paper/autoCompose/' + paperId,
    method: 'post',
    data: data
  })
}

// 预览试卷
export function previewPaper(paperId) {
  return request({
    url: '/grading/paper/preview/' + paperId,
    method: 'get'
  })
}

// 查询试卷绑定的年级
export function getPaperGrades(paperId) {
  return request({
    url: '/grading/paper/grades/' + paperId,
    method: 'get'
  })
}

// 保存试卷绑定的年级
export function bindPaperGrades(paperId, data) {
  return request({
    url: '/grading/paper/bindGrades/' + paperId,
    method: 'post',
    data: data
  })
}

// 组卷题库列表
export function listBankQuestions(query) {
  return request({
    url: '/grading/paper/bankList',
    method: 'get',
    params: query
  })
}

// 可选考试安排（卷头设置）
export function getPaperExamOptions(paperId) {
  return request({
    url: '/grading/paper/examOptions/' + paperId,
    method: 'get'
  })
}

// 查询组卷结构（卷头、大题、题目、选项）
export function getPaperStructure(paperId) {
  return request({
    url: '/grading/paper/structure/' + paperId,
    method: 'get'
  })
}

// 保存组卷结构
export function savePaperStructure(paperId, data) {
  return request({
    url: '/grading/paper/structure/' + paperId,
    method: 'put',
    data: data
  })
}

// 从题库添加题目到试卷
export function addBankQuestions(paperId, data) {
  return request({
    url: '/grading/paper/bankQuestions/' + paperId,
    method: 'post',
    data: data
  })
}

// 从试卷移除单题
export function removePaperQuestion(paperId, questionId) {
  return request({
    url: '/grading/paper/question/' + paperId + '/' + questionId,
    method: 'delete'
  })
}

// 修改试卷单题分值
export function updatePaperQuestionScore(paperId, questionId, score) {
  return request({
    url: '/grading/paper/score/' + paperId + '/' + questionId,
    method: 'put',
    data: { score }
  })
}

// 清空试卷题目与大题
export function clearPaperQuestions(paperId) {
  return request({
    url: '/grading/paper/questions/' + paperId,
    method: 'delete'
  })
}

// 导入试卷文件（PDF/Word）：新建试卷、写入题目与答案，并生成原卷预览图
export function importPaperFile(data) {
  return request({
    url: '/grading/paper/importFile',
    method: 'post',
    data: data,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// 原卷预览图（PDF直接渲染，Word先转换为PDF再按页渲染）
export function getPaperPreviewPages(paperId) {
  return request({
    url: '/grading/paper/previewPages/' + paperId,
    method: 'get'
  })
}

// 查询试卷自定义排版（按 试卷/答案卷 + A3/A4 存 HTML）
export function getPaperCustomLayout(paperId) {
  return request({
    url: '/grading/paper/customLayout/' + paperId,
    method: 'get'
  })
}

// 保存试卷自定义排版
export function savePaperCustomLayout(paperId, data) {
  return request({
    url: '/grading/paper/customLayout/' + paperId,
    method: 'put',
    data: data
  })
}

// 试卷结构模板列表
export function listPaperTemplates(query) {
  return request({
    url: '/grading/paperTemplate/list',
    method: 'get',
    params: query
  })
}

// 按学段 + 科目查询固定模板（含大题明细）
export function getPaperTemplateBySubject(stage, courseName) {
  return request({
    url: '/grading/paperTemplate/bySubject',
    method: 'get',
    params: { stage, courseName }
  })
}
