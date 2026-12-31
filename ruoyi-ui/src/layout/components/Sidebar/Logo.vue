<template>
  <div class="sidebar-logo-container" :class="{'collapse':collapse}">
    <transition name="sidebarLogoFade">
      <router-link v-if="collapse" key="collapse" class="sidebar-logo-link" to="/">
        <img v-if="logo" :src="logo" class="sidebar-logo" @error="onLogoError" />
        <h1 v-else class="sidebar-title" :title="title" :style="{ color: sideTheme === 'theme-dark' && navType !== 3 ? variables.logoTitleColor : variables.logoLightTitleColor }">{{ title }} </h1>
      </router-link>
      <router-link v-else key="expand" class="sidebar-logo-link" to="/">
        <img v-if="logo" :src="logo" class="sidebar-logo" @error="onLogoError" />
        <h1 class="sidebar-title" :title="title" :style="{ color: sideTheme === 'theme-dark' && navType !== 3 ? variables.logoTitleColor : variables.logoLightTitleColor }" v-html="titleHtml"></h1>
      </router-link>
    </transition>
  </div>
</template>

<script>
import variables from '@/assets/styles/variables.scss'
import { loadSiteConfig, resolveLogo, defaultLogo } from '@/utils/siteConfig'

export default {
  name: 'SidebarLogo',
  props: {
    collapse: {
      type: Boolean,
      required: true
    }
  },
  computed: {
    variables() {
      return variables
    },
    sideTheme() {
      return this.$store.state.settings.sideTheme
    },
    navType() {
      return this.$store.state.settings.navType
    },
    logo() {
      // 站点配置的 logo 加载失败后，回退为默认 logo
      return this.logoFailed ? defaultLogo : resolveLogo(this.siteConfig)
    },
    title() {
      return this.siteConfig.loginTitle || this.siteConfig.siteName || this.titleFallback
    },
    titleHtml() {
      // 若为产品名则在"周期"后换行，通用名称则正常显示
      return this.title.includes('周期') ? this.title.replace('周期', '周期<br/>') : this.title
    }
  },
  data() {
    return {
      titleFallback: process.env.VUE_APP_TITLE,
      siteConfig: {},
      logoFailed: false
    }
  },
  created() {
    loadSiteConfig().then(config => {
      this.siteConfig = config || {}
    })
  },
  methods: {
    // 站点配置里的 logo 地址失效时，回退为默认 logo
    onLogoError() {
      this.logoFailed = true
    }
  }
}
</script>

<style lang="scss" scoped>
.sidebarLogoFade-enter-active {
  transition: opacity 1.5s;
}

.sidebarLogoFade-enter,
.sidebarLogoFade-leave-to {
  opacity: 0;
}

.sidebar-logo-container {
  position: relative;
  height: 58px;
  line-height: normal;
  background: transparent;
  text-align: center;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0 8px;

  & .sidebar-logo-link {
    height: 100%;
    width: 100%;
    /* !important 用于覆盖全局规则 "#app .sidebar-container a { display: inline-block }"，
       否则 flex 失效会导致 logo 与文字退化成基线对齐（视觉上像底对齐） */
    display: flex !important;
    align-items: center;
    justify-content: center;
    gap: 9px;

    & .sidebar-logo {
      width: 34px;
      height: 34px;
      /* border-box 保证 padding 不撑大外框，与标题行盒严格等高、中心线重合 */
      box-sizing: border-box;
      flex-shrink: 0;
      margin-right: 0;
      border-radius: 7px;
      object-fit: contain;
      background: #fff;
      padding: 2px;
      box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
    }

    & .sidebar-title {
      /* 与 logo 等高并垂直居中，保证文字与 logo 在同一条水平中心线 */
      display: inline-flex;
      align-items: center;
      min-height: 34px;
      margin: 0;
      color: #fff;
      font-weight: 700;
      line-height: 1.2;
      font-size: 17px;
      letter-spacing: 0.5px;
      font-family: Avenir, Helvetica Neue, Arial, Helvetica, sans-serif;
      max-width: none;
      word-break: normal;
      text-align: center;
      white-space: normal;
    }
  }

  &.collapse {
    height: 58px;
    line-height: 58px;
    padding: 0;

    .sidebar-logo {
      margin-right: 0px;
    }

    .sidebar-title {
      display: none;
    }
  }
}
</style>
