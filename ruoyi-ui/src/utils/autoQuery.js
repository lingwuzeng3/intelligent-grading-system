/**
 * 搜索区自动查询。
 *
 * 页面里的搜索条件绑定在 queryParams（以及 RuoYi 常见的日期区间变量 dateRange）上，
 * 这里统一监听它们的变化：输入框、下拉框、日期选择改动后自动触发 handleQuery，
 * 用户不需要再点「搜索」按钮。
 *
 * 为避免误触发，做以下限制：
 * 1. 忽略分页参数（pageNum/pageSize）与 params 容器，翻页和内部赋值不会触发查询；
 * 2. 变化后延迟 300ms 再查询，连续输入不会被拆成多次请求；
 * 3. 查询后短暂静默，避免 handleQuery 内部再改参数或重置日期时造成重复/循环查询。
 */
function signature(queryParams) {
  if (!queryParams) return ''
  const keys = Object.keys(queryParams)
    .filter(key => key !== 'pageNum' && key !== 'pageSize' && key !== 'params')
    .sort()
  return JSON.stringify(keys.map(key => queryParams[key]))
}

function schedule(vm) {
  if (!vm || typeof vm.handleQuery !== 'function') return
  clearTimeout(vm.__autoQueryTimer)
  vm.__autoQueryTimer = setTimeout(() => {
    if (typeof vm.handleQuery !== 'function') return
    // 这段时间内页面已经自己查过（例如点了「搜索」或「重置」），不再重复查询
    if (Date.now() < (vm.__autoQuerySuppressUntil || 0)) return
    vm.__autoQuerySuppressUntil = Date.now() + 500
    vm.handleQuery()
    vm.$nextTick(() => {
      vm.__autoQuerySignature = signature(vm.queryParams)
    })
  }, 300)
}

export default {
  install(Vue) {
    Vue.mixin({
      created() {
        if (typeof this.handleQuery !== 'function') return
        if (this.queryParams) {
          this.__autoQuerySignature = signature(this.queryParams)
          this.$watch(
            () => signature(this.queryParams),
            value => {
              if (value === this.__autoQuerySignature) return
              // 查询刚执行完的短时间内忽略变化，防止循环触发
              if (Date.now() < (this.__autoQuerySuppressUntil || 0)) {
                this.__autoQuerySignature = value
                return
              }
              this.__autoQuerySignature = value
              schedule(this)
            }
          )
        }
        // 日期区间是单独的变量（dateRange），同样支持选中后自动查询
        if (this.dateRange !== undefined) {
          this.$watch('dateRange', () => {
            if (Date.now() < (this.__autoQuerySuppressUntil || 0)) return
            schedule(this)
          })
        }
      },
      beforeDestroy() {
        clearTimeout(this.__autoQueryTimer)
      }
    })
  }
}
