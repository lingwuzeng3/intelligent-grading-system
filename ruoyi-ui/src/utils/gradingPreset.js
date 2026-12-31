/**
 * 年级 + 科目的默认满分与考试时长（分钟）
 *
 * 高中：新高考「3+1+2」，文化总分 750
 * 初中（初一/初二/初三）：按省定中考分值；初一口径与中考一致
 *
 * 供「考试科目」「一键组卷」等页面共用，避免默认值散落在各页面。
 */

export const STAGE_PRESETS = {
  gaokao: {
    '语文': { score: 150, minutes: 150 },
    '数学': { score: 150, minutes: 120 },
    '外语': { score: 150, minutes: 120 },
    '英语': { score: 150, minutes: 120 },
    '物理': { score: 100, minutes: 75 },
    '历史': { score: 100, minutes: 75 },
    '化学': { score: 100, minutes: 75 },
    '生物学': { score: 100, minutes: 75 },
    '生物': { score: 100, minutes: 75 },
    '思想政治': { score: 100, minutes: 75 },
    '政治': { score: 100, minutes: 75 },
    // 高中「道德与法治」即政治，单科 100 分、75 分钟（不要落到初中合卷的 80 分/150 分钟）
    '道德与法治': { score: 100, minutes: 75 },
    '地理': { score: 100, minutes: 75 }
  },
  chuzhong3: {
    '语文': { score: 120, minutes: 150 },
    '数学': { score: 120, minutes: 120 },
    '英语': { score: 120, minutes: 120 },
    '外语': { score: 120, minutes: 120 },
    // 物理 85（卷面80+实验5）、化学 75（卷面70+实验5），同场分卷合计 150 分钟
    '物理': { score: 85, minutes: 150 },
    '化学': { score: 75, minutes: 150 },
    // 道德与法治 80、历史 80，合卷 150 分钟（开卷）
    '道德与法治': { score: 80, minutes: 150 },
    '历史': { score: 80, minutes: 150 }
  },
  chuzhong2: {
    // 地理 50、生物 55（卷面50+实验5），合卷 100 分钟
    '地理': { score: 50, minutes: 100 },
    '生物': { score: 55, minutes: 100 },
    '生物学': { score: 55, minutes: 100 }
  }
}

// 初一/初二口径与中考一致：主科（语文、数学、英语、物理、化学、道法、历史）按初三表；
// 地理/生物不在初三表里，回退初二表
const STAGE_FALLBACKS = {
  chuzhong3: ['chuzhong2'],
  chuzhong2: ['chuzhong3']
}

// 初中合卷/同场：科目 → 与它同场的那一科
const CHUZHONG_COMBINED = {
  '物理': '化学',
  '化学': '物理',
  '道德与法治': '历史',
  '政治': '历史',
  '历史': '道德与法治',
  '地理': '生物',
  '生物': '地理',
  '生物学': '地理'
}

/** 去掉「语文（新高考）」这类后缀 */
export function normalizeCourseName(name) {
  return String(name || '').replace(/[（(].*?[）)]/g, '').trim()
}

/** 按年级名称判定学段：gaokao / chuzhong3 / chuzhong2，无法识别返回 '' */
export function resolveStageKey(gradeName) {
  const name = String(gradeName || '')
  if (!name) return ''
  if (/初一|七年级/.test(name)) return 'chuzhong3'
  if (/初二|八年级/.test(name)) return 'chuzhong2'
  if (/初三|九年级/.test(name)) return 'chuzhong3'
  if (/高/.test(name)) return 'gaokao'
  return ''
}

/** 查找「年级 + 科目」的默认分值/时长，未配置返回 null */
export function findCoursePreset(gradeName, courseName) {
  const stage = resolveStageKey(gradeName)
  if (!stage) return null
  const name = normalizeCourseName(courseName)
  if (!name) return null
  const stages = [stage].concat(STAGE_FALLBACKS[stage] || [])
  for (let i = 0; i < stages.length; i++) {
    const presets = STAGE_PRESETS[stages[i]] || {}
    if (presets[name]) return presets[name]
    const key = Object.keys(presets).find(k => name.indexOf(k) >= 0 || k.indexOf(name) >= 0)
    if (key) return presets[key]
  }
  return null
}

/** 初中合卷配对：返回同场的另一科名称，高中或非合卷科目返回 '' */
export function combinedPartner(gradeName, courseName) {
  const stage = resolveStageKey(gradeName)
  if (!stage || stage.indexOf('chuzhong') !== 0) return ''
  return CHUZHONG_COMBINED[normalizeCourseName(courseName)] || ''
}

/** 及格分默认值：满分的 60% */
export function passScoreOf(score) {
  const value = parseFloat(score)
  return isNaN(value) ? '' : Math.round(value * 0.6 * 100) / 100
}
