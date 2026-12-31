import Vue from 'vue'
import ViewModePagination from '@/utils/viewModePagination'
import AutoQuery from '@/utils/autoQuery'

import Cookies from 'js-cookie'

import Element from 'element-ui'
import './assets/styles/element-variables.scss'

import '@/assets/styles/index.scss' // global css
import '@/assets/styles/ruoyi.scss' // ruoyi css
import '@/assets/styles/business-detail.scss' // business detail dialogs
import App from './App'
import store from './store'
import router from './router'
import directive from './directive' // directive
import plugins from './plugins' // plugins
import { download } from '@/utils/request'

import './assets/icons' // icon
import './permission' // permission control
import { getDicts } from "@/api/system/dict/data"
import { getConfigKey } from "@/api/system/config"
import { parseTime, resetForm, addDateRange, selectDictLabel, selectDictLabels, handleTree } from "@/utils/ruoyi"
// 分页组件
import Pagination from "@/components/Pagination"
// 自定义表格工具组件
import RightToolbar from "@/components/RightToolbar"
// 文件上传组件
import FileUpload from "@/components/FileUpload"
// 图片上传组件
import ImageUpload from "@/components/ImageUpload"
// 图片预览组件
import ImagePreview from "@/components/ImagePreview"
// 字典标签组件
import DictTag from '@/components/DictTag'
// 字典数据组件
import DictData from '@/components/DictData'

// 全局方法挂载
Vue.prototype.getDicts = getDicts
Vue.prototype.getConfigKey = getConfigKey
Vue.prototype.parseTime = parseTime
Vue.prototype.resetForm = resetForm
Vue.prototype.addDateRange = addDateRange
Vue.prototype.selectDictLabel = selectDictLabel
Vue.prototype.selectDictLabels = selectDictLabels
Vue.prototype.download = download
Vue.prototype.handleTree = handleTree

// 全局组件挂载
Vue.component('DictTag', DictTag)
Vue.component('Pagination', Pagination)
Vue.component('RightToolbar', RightToolbar)
// 富文本组件依赖 quill（较大），改为异步加载，避免进入首屏包拖慢系统启动
Vue.component('Editor', () => import('@/components/Editor'))
Vue.component('FileUpload', FileUpload)
Vue.component('ImageUpload', ImageUpload)
Vue.component('ImagePreview', ImagePreview)

Vue.use(directive)
Vue.use(plugins)
DictData.install()

/**
 * If you don't want to use mock-server
 * you want to use MockJs for mock api
 * you can execute: mockXHR()
 *
 * Currently MockJs will be used in the production environment,
 * please remove it before going online! ! !
 */

Vue.use(Element, {
  size: Cookies.get('size') || 'medium' // set element-ui default size
})

if (Element.Dialog && Element.Dialog.props && Element.Dialog.props.closeOnClickModal) {
  Element.Dialog.props.closeOnClickModal.default = false
}

// 列表每行单行显示后，单元格内容可能被省略；鼠标悬浮时显示完整内容
// element-ui 内部会判断内容是否真正溢出，只有被省略时才会弹出提示
if (Element.TableColumn && Element.TableColumn.props && Element.TableColumn.props.showOverflowTooltip) {
  Element.TableColumn.props.showOverflowTooltip.default = true
}

// 表格列宽已按用户调好的尺寸固化在各页面 el-table-column 的 width 上，禁止再拖动改变
if (Element.TableColumn && Element.TableColumn.props && Element.TableColumn.props.resizable) {
  Element.TableColumn.props.resizable.default = false
}

// 全局启用双视图分页策略：表格 10 条/页，卡片 12 条/页
Vue.use(ViewModePagination)

// 全局启用搜索条件变化后自动查询，无需点击「搜索」按钮
Vue.use(AutoQuery)

Vue.config.productionTip = false

new Vue({
  el: '#app',
  router,
  store,
  render: h => h(App)
})
