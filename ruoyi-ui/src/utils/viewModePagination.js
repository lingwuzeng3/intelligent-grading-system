/**
 * 双视图页面统一分页策略
 * 表格视图：每页 10 条
 * 卡片/列表视图：每页 12 条
 * 通过全局 mixin 监听 viewMode，切换视图时自动调整每页条数并重新加载。
 * 说明：仅处理 'table' / 'list' 两种标准视图，不影响 soil3d（surface/underground）等特殊页面。
 */
const viewModePagination = {
  watch: {
    viewMode(newMode, oldMode) {
      if (newMode === oldMode) return
      // 仅处理表格/卡片两种标准视图
      if (newMode !== 'list' && newMode !== 'table') return
      const targetSize = newMode === 'list' ? 12 : 10
      const qp = this.queryParams
      if (qp && qp.pageSize !== targetSize) {
        qp.pageSize = targetSize
        qp.pageNum = 1
        if (typeof this.getList === 'function') this.getList()
      }
    }
  }
}

export default {
  install(Vue) {
    Vue.mixin(viewModePagination)
  }
}
