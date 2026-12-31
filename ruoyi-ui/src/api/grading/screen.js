import request from '@/utils/request'

/**
 * 数字大屏总览数据
 *
 * 返回结构：
 *   summary           核心指标（考试/学生/教师/班级/答题卡/成绩/均分…）
 *   levelDistribution 成绩等级分布
 *   classAvg          各班级平均分
 *   courseAvg         各科目平均分
 *   reviewStatus      主观题复核状态分布
 *   examType          考试类型分布
 *   recentExams       最近考试
 *   scanStatus        答题卡扫描状态分布
 *   recentSheets      最近扫描记录
 *   teacherWorkload   阅卷教师工作量
 *   examTrend         近 6 场考试趋势
 */
export function getScreenOverview() {
  return request({
    url: '/grading/screen/overview',
    method: 'get'
  })
}
