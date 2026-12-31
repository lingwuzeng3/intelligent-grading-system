const ALARM_LEVEL_TEXT = {
  1: '一级',
  2: '二级',
  3: '三级',
  high: '一级',
  middle: '二级',
  medium: '二级',
  low: '三级',
  HIGH: '一级',
  MIDDLE: '二级',
  MEDIUM: '二级',
  LOW: '三级',
  warning: '二级',
  danger: '一级',
  normal: '三级',
  一级: '一级',
  二级: '二级',
  三级: '三级'
}

const STATUS_TEXT = {
  0: '正常',
  1: '停用',
  normal: '正常',
  disabled: '停用',
  enable: '正常',
  enabled: '正常',
  disable: '停用',
  NORMAL: '正常',
  DISABLED: '停用',
  ENABLE: '正常',
  ENABLED: '正常',
  DISABLE: '停用',
  正常: '正常',
  停用: '停用'
}

export function alarmLevelText(value) {
  if (value === null || value === undefined || value === '') return ''
  return ALARM_LEVEL_TEXT[value] || String(value)
}

export function statusText(value) {
  if (value === null || value === undefined || value === '') return ''
  return STATUS_TEXT[value] || String(value)
}

export function statusTagType(value) {
  const text = statusText(value)
  if (text === '正常') return 'success'
  if (text === '停用') return 'danger'
  return 'info'
}
