import request from '@/utils/request'

// 查询答题卡模板列表
export function listOmrTemplate(query) {
  return request({
    url: '/grading/omrTemplate/list',
    method: 'get',
    params: query
  })
}

// 查询答题卡模板详细
export function getOmrTemplate(templateId) {
  return request({
    url: '/grading/omrTemplate/' + templateId,
    method: 'get'
  })
}

// 新增答题卡模板
export function addOmrTemplate(data) {
  return request({
    url: '/grading/omrTemplate',
    method: 'post',
    data: data
  })
}

// 修改答题卡模板
export function updateOmrTemplate(data) {
  return request({
    url: '/grading/omrTemplate',
    method: 'put',
    data: data
  })
}

// 删除答题卡模板
export function delOmrTemplate(templateId) {
  return request({
    url: '/grading/omrTemplate/' + templateId,
    method: 'delete'
  })
}

// 批量标定辅助：在空白样图上自动识别每个题块的选项区，返回收紧后的坐标
export function detectOmrOptions(data) {
  return request({
    url: '/grading/omrTemplate/detectOptions',
    method: 'post',
    data: data
  })
}
