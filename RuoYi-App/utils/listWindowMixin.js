import { listWindowSize, readListWindowConfig } from '@/utils/listWindow'

// 列表页面通用混入：分页窗口与"加载更多"提示
export default {
  data() {
    return {
      listWindowConfig: readListWindowConfig(),
      listWindowTip: '',
      listPageNum: 1,
      listFinished: false
    }
  },
  computed: {
    listWindowLimit() {
      return listWindowSize(this.listWindowConfig)
    }
  },
  methods: {
    // 触底：未加载完时提示点击继续加载
    handleListWindowReachBottom() {
      if (this.listFinished) {
        this.listWindowTip = ''
        return
      }
      this.listWindowTip = ''
    },
    // 追加数据后调用，判断是否还有更多
    updateListWindowTip(loaded, total) {
      const totalNum = Number(total) || 0
      this.listFinished = totalNum > 0 && Number(loaded) >= totalNum
      this.listWindowTip = ''
    }
  }
}
