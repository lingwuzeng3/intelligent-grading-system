<template>
  <div id="app">
    <router-view />
    <theme-picker />
  </div>
</template>

<script>
import ThemePicker from "@/components/ThemePicker"

export default {
  name: "App",
  components: { ThemePicker },
  mounted() {
    // 浏览器缩放比例/窗口尺寸变化时，强制刷新所有 el-table 布局，
    // 修复缩放后表格宽度停留在旧值、右侧出现大片空白的问题
    window.addEventListener("resize", this.handleViewportResize)
  },
  beforeDestroy() {
    window.removeEventListener("resize", this.handleViewportResize)
  },
  methods: {
    handleViewportResize() {
      clearTimeout(this._tableLayoutTimer)
      this._tableLayoutTimer = setTimeout(() => {
        this.refreshAllTables(this)
      }, 150)
    },
    /** 递归找到所有 ElTable 组件并重新布局 */
    refreshAllTables(vm) {
      vm.$children.forEach(child => {
        if (child.$options && child.$options.componentName === "ElTable" && typeof child.doLayout === "function") {
          child.doLayout()
        }
        if (child.$children && child.$children.length) {
          this.refreshAllTables(child)
        }
      })
    }
  }
}
</script>
<style scoped>
#app .theme-picker {
  display: none;
}
</style>
