import Vue from 'vue'
import App from './App'
import store from './store' // store
import plugins from './plugins' // plugins
import './permission' // permission
import { getDicts } from "@/api/system/dict/data"
import { bindEdgeBackGesture, enablePagePopGesture, unbindEdgeBackGesture } from '@/utils/popGesture'

Vue.use(plugins)

// 兼容低版本 WebView / 小程序基础库：Promise.prototype.finally
if (typeof Promise !== 'undefined' && !Promise.prototype.finally) {
  Promise.prototype.finally = function (callback) {
    const P = this.constructor
    return this.then(
      value => P.resolve(callback()).then(() => value),
      reason => P.resolve(callback()).then(() => { throw reason })
    )
  }
}

Vue.config.productionTip = false
Vue.prototype.$store = store
Vue.prototype.getDicts = getDicts

const APP_BROWSER_TITLE = '智能阅卷系统'

function setUnifiedBrowserTitle() {
  if (typeof document === 'undefined') return
  if (document.title !== APP_BROWSER_TITLE) {
    document.title = APP_BROWSER_TITLE
  }
}

Vue.mixin({
  onShow() {
    if (this.$mpType === 'app') return
    setUnifiedBrowserTitle()
    this.$nextTick(() => setUnifiedBrowserTitle())
    setTimeout(() => setUnifiedBrowserTitle(), 120)
    enablePagePopGesture()
    bindEdgeBackGesture(this)
  },
  onHide() {
    if (this.$mpType === 'app') return
    unbindEdgeBackGesture(this)
  },
  onUnload() {
    if (this.$mpType === 'app') return
    unbindEdgeBackGesture(this)
  }
})

App.mpType = 'app'

const app = new Vue({
  ...App
})

app.$mount()
