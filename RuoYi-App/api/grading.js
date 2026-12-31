import request from '@/utils/request'

// 说明：/grading/app/* 为移动端专用接口（GradingAppController：home / analysis/classes / analysis/detail /
// review/recheck / review/arbitrate / sheet/detail / sheet/recognize / sheet/failed / sheet/bind / sheet/abnormal / students）
// 页面统一使用 hideErrorToast，失败时由页面显示"加载失败 + 重试"占位，避免弱网下层层弹 toast。
const silent = { hideErrorToast: true }

// 教师工作台（聚合接口：待办数、任务、动态）
export function getTeacherHome() {
  return request({
    url: '/grading/app/home',
    method: 'get',
    ...silent
  })
}

// 说明：/grading/app/review/* 与 /grading/app/sheet/* 已由 GradingAppController 实现，
// 阅卷类页面仍复用通用 CRUD 接口（listSheets / listDetails / listSubjective / updateSubjective）。

// 成绩分析：可选考试科目与班级
export function listAnalysisClasses(params) {
  return request({
    url: '/grading/app/analysis/classes',
    method: 'get',
    params: params,
    ...silent
  })
}

// 成绩分析：概览 + 分段 + 排名
export function getAnalysisDetail(params) {
  return request({
    url: '/grading/app/analysis/detail',
    method: 'get',
    params: params,
    ...silent
  })
}

/* ------------------------------------------------------------------
 * 以下为后端已实现、移动端可直接复用的接口
 * ------------------------------------------------------------------ */

// 拍照上传：按考号识别并建答题卡（已实现，见 OmrRecognitionController#scan）
export function scanCreateSheet(data) {
  return request({
    url: '/grading/omr/scan',
    method: 'post',
    data: data
  })
}

// 客观题识别判分（同步入口，移动端专用）
export function recognizeSheet(sheetId, params) {
  return request({
    url: '/grading/app/sheet/recognize/' + sheetId,
    method: 'post',
    params: params
  })
}

// 异步识别：立即返回，按 sheetId 轮询状态
export function recognizeSheetAsync(sheetId, params) {
  return request({
    url: '/grading/omr/recognizeAsync/' + sheetId,
    method: 'post',
    params: params
  })
}

// 识别状态：scanStatus 3 识别中 / 2 识别失败 / 1 已扫描
export function getRecognizeStatus(sheetId) {
  return request({
    url: '/grading/omr/status/' + sheetId,
    method: 'get',
    ...silent
  })
}

// 识别结果汇总（识别题数 / 答对数 / 客观题得分 / 失败原因）
export function getRecognizeResult(sheetId) {
  return request({
    url: '/grading/omr/result/' + sheetId,
    method: 'get',
    ...silent
  })
}

// 考试科目下拉（已实现，见 XdExamCourseController#list）
export function listExamCourse(params) {
  return request({
    url: '/grading/examCourse/list',
    method: 'get',
    params: params,
    ...silent
  })
}

// 班级下拉（已实现，见 XdClassController#list）
export function listClass(params) {
  return request({
    url: '/grading/class/list',
    method: 'get',
    params: params,
    ...silent
  })
}

// 考试科目列表（成绩分析页筛选用，后端已实现）
export function listExamCourses(params) {
  return request({
    url: '/grading/examCourse/list',
    method: 'get',
    params: params,
    ...silent
  })
}

// 成绩列表（成绩分析页数据源，后端已实现）
export function listExamScores(params) {
  return request({
    url: '/grading/examScore/list',
    method: 'get',
    params: params,
    ...silent
  })
}

// 答题卡识别明细（原图 + 逐题结果）
export function getSheet(sheetId) {
  return request({
    url: '/grading/app/sheet/detail/' + sheetId,
    method: 'get',
    ...silent
  })
}

// 答题卡列表（阅卷任务 / 扫描结果复用）
export function listSheets(params) {
  return request({
    url: '/grading/answerSheet/list',
    method: 'get',
    params: params,
    ...silent
  })
}

// 作答明细列表（识别核对）
export function listDetails(params) {
  return request({
    url: '/grading/answerDetail/list',
    method: 'get',
    params: params,
    ...silent
  })
}

// 主观题评分列表（复核队列）
export function listSubjective(params) {
  return request({
    url: '/grading/subjectiveScore/list',
    method: 'get',
    params: params,
    ...silent
  })
}

// 修改主观题评分（复核改分，需同时置 reviewStatus=1）
export function updateSubjective(data) {
  return request({
    url: '/grading/subjectiveScore',
    method: 'put',
    data: data
  })
}

// 主观题 AI 重评
export function aiScoreSubjective(subjectiveId) {
  return request({
    url: '/grading/subjectiveScore/aiScore/' + subjectiveId,
    method: 'post'
  })
}

// 拍照上传建卡（页面历史命名，等价于 scanCreateSheet）
export const scanSheet = scanCreateSheet

/* ------------------------------------------------------------------
 * 复核仲裁（数据源 xd_review_task，与 PC 端阅卷任务池共用结算逻辑）
 * ------------------------------------------------------------------ */

// 复核队列：type=arbiter 待仲裁 / diff 分差超限
export function listRecheckTasks(params) {
  return request({
    url: '/grading/app/review/recheck',
    method: 'get',
    params: params,
    ...silent
  })
}

// 仲裁打分（必须填写理由）
export function arbitrateTask(data) {
  return request({
    url: '/grading/app/review/arbitrate',
    method: 'post',
    data: data
  })
}

/* ------------------------------------------------------------------
 * 阅卷任务（数据源 xd_review_task，与 PC 端同一套任务与结算逻辑）
 * ------------------------------------------------------------------ */

// 待阅卷任务：只返回本人、非仲裁任务，含题组名、满分、匿名密号
export function listReviewTasks(params) {
  return request({
    url: '/grading/app/review/tasks',
    method: 'get',
    params: params,
    ...silent
  })
}

// 当前任务本题组的切割图（只返回该题组题号，不返回整张答题卡）
export function listReviewBlocks(taskId) {
  return request({
    url: '/grading/app/review/blocks',
    method: 'get',
    params: { taskId: taskId },
    ...silent
  })
}

// 提交阅卷分数（后端自动结算分差、推进轮次）
export function submitReviewScore(data) {
  return request({
    url: '/grading/app/review/submit',
    method: 'post',
    data: data
  })
}

/* ------------------------------------------------------------------
 * 识别核对 / 待认领
 * ------------------------------------------------------------------ */

// 异常答题卡队列：status=all|unmatched|abnormal
export function listFailedSheets(params) {
  return request({
    url: '/grading/app/sheet/failed',
    method: 'get',
    params: params,
    ...silent
  })
}

// 手工认领：把答题卡绑定到参考记录
export function bindSheet(data) {
  return request({
    url: '/grading/app/sheet/bind',
    method: 'post',
    data: data
  })
}

// 认领候选人搜索（限定该考试科目参考名单）
export function searchStudents(params) {
  return request({
    url: '/grading/app/students',
    method: 'get',
    params: params,
    ...silent
  })
}

// 标记缺考 / 空白 / 异常卷（移动端专用，登录即可调用）
export function markSheetAbnormal(data) {
  return request({
    url: '/grading/app/sheet/abnormal',
    method: 'post',
    data: data
  })
}

/* ------------------------------------------------------------------
 * 消息中心
 * ------------------------------------------------------------------ */

// 消息详情：notice-xxx 为系统公告，tasknotice-xxx 为阅卷任务分配通知
export function getNoticeDetail(noticeId) {
  return request({
    url: '/grading/app/notice/' + noticeId,
    method: 'get',
    ...silent
  })
}

// 删除通知：notice-xxx 为管理员删除公告，tasknotice-xxx 为删除本人任务通知
export function deleteAppNotice(noticeId) {
  return request({
    url: '/grading/app/notice/' + noticeId,
    method: 'delete'
  })
}