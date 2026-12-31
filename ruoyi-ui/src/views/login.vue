<template>
  <div class="login-container">
    <div class="brand-header">
      <img :src="brandLogo" :alt="loginTitle" class="brand-logo" @error="logoFailed = true" />
      <div class="brand-title">{{ loginTitle }}</div>
      <div class="brand-divider"></div>
      <div class="brand-subtitle">{{ loginSubtitle }}</div>
    </div>

    <div class="login-box">
      <div class="login-visual-area">
        <div class="visual-card">
          <div class="monitor-frame">
            <div class="monitor-header">
              <span></span>
              <span></span>
              <span></span>
              <i></i>
            </div>
            <div class="monitor-body">
              <div class="monitor-sidebar">
                <i></i>
                <i></i>
                <i></i>
              </div>
              <div class="monitor-main">
                <div class="monitor-metrics">
                  <span></span>
                  <span></span>
                  <span></span>
                </div>
                <div class="warehouse-board">
                  <span></span>
                  <span></span>
                  <span></span>
                  <span></span>
                  <span></span>
                  <span></span>
                  <span></span>
                  <span></span>
                </div>
                <div class="monitor-bottom">
                  <div class="trend-line">
                    <i></i>
                    <i></i>
                    <i></i>
                    <i></i>
                  </div>
                  <div class="order-flow">
                    <span></span>
                    <span></span>
                    <span></span>
                  </div>
                </div>
              </div>
            </div>
          </div>
          <div class="monitor-stand"></div>
          <div class="ceramic-stack stack-left">
            <span></span>
            <span></span>
            <span></span>
          </div>
          <div class="ceramic-stack stack-right">
            <span></span>
            <span></span>
            <span></span>
          </div>
          <div class="visual-cube cube-one"></div>
          <div class="visual-cube cube-two"></div>
          <div class="visual-cube cube-three"></div>
        </div>
        <div class="visual-caption">
          <div class="caption-title">{{ loginCaption }}</div>
          <div class="caption-text">智能阅卷 · AI 精准评分 · 数据即时分析</div>
        </div>
      </div>

      <div class="login-form-area">
        <div class="login-panel">
          <div class="form-header">
            <div class="login-tabs">
              <span class="active">用户登录</span>
            </div>
          </div>

          <el-form ref="loginForm" :model="loginForm" :rules="loginRules" class="login-form" label-position="top">
            <el-form-item prop="username">
              <el-input
                v-model="loginForm.username"
                type="text"
                auto-complete="off"
                placeholder="请输入账号"
              >
                <svg-icon slot="prefix" icon-class="user" class="el-input__icon input-icon" />
              </el-input>
            </el-form-item>

            <el-form-item prop="password">
              <el-input
                v-model="loginForm.password"
                type="password"
                auto-complete="off"
                placeholder="请输入密码"
                show-password
                @keyup.enter.native="handleLogin"
              >
                <svg-icon slot="prefix" icon-class="password" class="el-input__icon input-icon" />
              </el-input>
            </el-form-item>

            <el-form-item prop="code" v-if="captchaEnabled" class="captcha-item">
              <div class="captcha-wrapper">
                <el-input
                  v-model="loginForm.code"
                  auto-complete="off"
                  placeholder="请输入验证码"
                  @keyup.enter.native="handleLogin"
                >
                  <svg-icon slot="prefix" icon-class="validCode" class="el-input__icon input-icon" />
                </el-input>
                <div class="login-code">
                  <img :src="codeUrl" @click="getCode" class="login-code-img" title="点击更换验证码"/>
                </div>
              </div>
            </el-form-item>

            <div class="form-actions">
              <el-checkbox v-model="loginForm.rememberMe">记住密码</el-checkbox>
            </div>

            <el-form-item class="submit-item">
              <button
                :disabled="loading"
                type="button"
                class="login-submit-btn"
                @click="handleLogin"
              >
                <span v-if="!loading">登 录</span>
                <span v-else>登录中...</span>
              </button>
            </el-form-item>

            <div class="go-official-wrapper">
              <a class="go-official-link" @click.prevent="goOfficial">前往官网</a>
            </div>
          </el-form>
        </div>
      </div>
    </div>

    <div class="el-login-footer">
      <span>{{ footerCopyright }}</span>
      <span class="footer-divider">|</span>
      <span>{{ footerSupport }}</span>
      <span v-if="footerPhone" class="footer-divider">|</span>
      <span v-if="footerPhone">{{ footerPhone }}</span>
    </div>
  </div>
</template>

<script>
import { getCodeImg } from "@/api/login"
import Cookies from "js-cookie"
import { encrypt, decrypt } from '@/utils/jsencrypt'
import { loadSiteConfig, resolveLogo, defaultLogo } from '@/utils/siteConfig'

export default {
  name: "Login",
  data() {
    return {
      title: process.env.VUE_APP_TITLE,
      codeUrl: "",
      siteConfig: {},
      logoFailed: false,
      loginForm: {
        username: "",
        password: "",
        rememberMe: false,
        code: "",
        uuid: ""
      },
      loginRules: {
        username: [
          { required: true, trigger: "blur", message: "请输入您的账号" }
        ],
        password: [
          { required: true, trigger: "blur", message: "请输入您的密码" }
        ],
        // The backend can disable captcha. Keep the hidden field from blocking login.
        code: [{
          trigger: "change",
          validator: (rule, value, callback) => {
            if (this.captchaEnabled && !value) {
              callback(new Error("请输入验证码"))
            } else {
              callback()
            }
          }
        }]
      },
      loading: false,
      // 验证码开关
      captchaEnabled: false,
      redirect: undefined
    }
  },
  watch: {
    $route: {
      handler: function(route) {
        this.redirect = route.query && route.query.redirect
      },
      immediate: true
    }
  },
  computed: {
    brandLogo() {
      return this.logoFailed ? defaultLogo : resolveLogo(this.siteConfig)
    },
    loginTitle() {
      return this.siteConfig.loginTitle || this.siteConfig.siteName || "智能阅卷系统"
    },
    loginSubtitle() {
      return this.siteConfig.loginSubtitle || this.siteConfig.siteShortName || "智慧农业管理平台"
    },
    loginCaption() {
      return this.siteConfig.loginCaption || this.siteConfig.loginSubtitle || "智慧农业管理平台"
    },
    footerCopyright() {
      return this.siteConfig.loginFooterCopyright || "© 2026 智能阅卷系统"
    },
    footerSupport() {
      return this.siteConfig.loginFooterSupport || "技术支持：广州云岭数据服务有限公司"
    },
    footerPhone() {
      return this.siteConfig.loginFooterPhone || ""
    }
  },
  created() {
    this.getCookie()
    this.getCode()
    loadSiteConfig().then(config => {
      this.siteConfig = config || {}
    })
  },
  methods: {
    getCode() {
      getCodeImg().then(res => {
        this.captchaEnabled = res.captchaEnabled === undefined ? true : res.captchaEnabled
        if (this.captchaEnabled) {
          this.codeUrl = "data:image/gif;base64," + res.img
          this.loginForm.uuid = res.uuid
        }
      })
    },
    getCookie() {
      const username = Cookies.get("username")
      const password = Cookies.get("password")
      const rememberMe = Cookies.get('rememberMe')
      this.loginForm = {
        username: username === undefined ? this.loginForm.username : username,
        password: password === undefined ? this.loginForm.password : decrypt(password),
        rememberMe: rememberMe === undefined ? false : Boolean(rememberMe)
      }
    },
    handleLogin() {
      this.$refs.loginForm.validate(valid => {
        if (valid) {
          this.loading = true
          if (this.loginForm.rememberMe) {
            Cookies.set("username", this.loginForm.username, { expires: 30 })
            Cookies.set("password", encrypt(this.loginForm.password), { expires: 30 })
            Cookies.set('rememberMe', this.loginForm.rememberMe, { expires: 30 })
          } else {
            Cookies.remove("username")
            Cookies.remove("password")
            Cookies.remove('rememberMe')
          }
          this.$store.dispatch("Login", this.loginForm).then(() => {
            this.$router.push({ path: this.redirect || "/index" }).catch(()=>{})
          }).catch(() => {
            this.loading = false
            if (this.captchaEnabled) {
              this.getCode()
            }
          })
        }
      })
    },
    handleOauthLogin(type) {
      if (type === 'wechat') {
        this.$message.info('正在唤起微信安全登录三方授权...')
      } else if (type === 'phone') {
        this.$message.info('正在切换至手机短信验证码登录面板...')
      }
    },
    goOfficial() {
      this.$router.push({ path: '/pc' }).catch(() => {})
    }
  }
}
</script>

<style rel="stylesheet/scss" lang="scss" scoped>
.login-container {
  position: relative;
  display: flex;
  height: 100vh;
  min-height: 100vh;
  width: 100%;
  align-items: center;
  box-sizing: border-box;
  /* 96 / 1080 这类视口下也能一屏放下，不出现纵向滚动条 */
  padding: 48px 0 56px;
  flex-direction: column;
  gap: 20px;
  justify-content: center;
  overflow: hidden;
  background:
    radial-gradient(circle at 22% 12%, rgba(255, 255, 255, 0.32) 0, rgba(255, 255, 255, 0) 28%),
    radial-gradient(circle at 78% 20%, rgba(97, 184, 240, 0.28) 0, rgba(97, 184, 240, 0) 30%),
    linear-gradient(180deg, #2f97e8 0%, #1f78d4 48%, #135fbd 100%),
    linear-gradient(90deg, rgba(255, 255, 255, 0.09) 1px, transparent 1px),
    linear-gradient(0deg, rgba(255, 255, 255, 0.08) 1px, transparent 1px);
  background-size: auto, auto, auto, 92px 92px, 92px 92px;
  color: #0f2f55;
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
}

.login-container::before {
  content: "";
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: 46%;
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0) 0%, rgba(9, 70, 158, 0.24) 100%),
    repeating-linear-gradient(90deg, rgba(255, 255, 255, 0.12) 0 2px, transparent 2px 84px);
  opacity: 0.72;
  pointer-events: none;
}

.login-container::after {
  content: "";
  position: absolute;
  left: -5%;
  right: -5%;
  bottom: -54px;
  height: 180px;
  background: linear-gradient(90deg, rgba(255, 255, 255, 0.1), rgba(1, 71, 166, 0.26));
  transform: skewY(-3deg);
  pointer-events: none;
}

.brand-header {
  position: relative;
  z-index: 2;
  display: flex;
  flex: 0 0 auto;
  width: 1320px;
  max-width: calc(100% - 160px);
  box-sizing: border-box;
  padding-right: 500px;
  align-items: center;
  color: #ffffff;
  white-space: nowrap;
}

.brand-logo {
  width: 52px;
  height: 52px;
  margin-right: 16px;
  padding: 4px;
  border: 1px solid rgba(255, 255, 255, 0.72);
  border-radius: 13px;
  background: rgba(255, 255, 255, 0.94);
  object-fit: contain;
  box-shadow: 0 14px 30px rgba(0, 70, 158, 0.2);
}

.brand-title {
  font-size: 30px;
  font-weight: 700;
  text-shadow: 0 4px 18px rgba(8, 69, 150, 0.24);
}

.brand-divider {
  width: 1px;
  height: 28px;
  margin: 0 16px;
  background: rgba(255, 255, 255, 0.55);
}

.brand-subtitle {
  font-size: 19px;
  font-weight: 500;
  color: rgba(255, 255, 255, 0.95);
  text-shadow: 0 4px 18px rgba(8, 69, 150, 0.2);
}

.login-box {
  position: relative;
  z-index: 2;
  display: flex;
  flex: 0 0 auto;
  width: 1320px;
  max-width: calc(100% - 160px);
  /* 高度跟随视口收缩，避免 1080p 以下撑出滚动条 */
  min-height: clamp(520px, 60vh, 640px);
  margin-top: 0;
  overflow: hidden;
  border: 1px solid rgba(214, 236, 255, 0.96);
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.98);
  box-shadow:
    0 30px 84px rgba(0, 66, 151, 0.24),
    0 0 0 8px rgba(255, 255, 255, 0.16),
    inset 0 1px 0 rgba(255, 255, 255, 0.88);
}

.login-visual-area {
  position: relative;
  flex: 1 1 auto;
  min-width: 0;
  display: flex;
  padding: 0;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  background:
    linear-gradient(115deg, rgba(255, 255, 255, 0.9) 0%, rgba(255, 255, 255, 0.44) 44%, rgba(232, 247, 255, 0.9) 100%),
    radial-gradient(circle at 42% 28%, rgba(255, 255, 255, 0.98) 0, rgba(255, 255, 255, 0) 32%),
    linear-gradient(135deg, #fbfdff 0%, #e8f6ff 48%, #dff1ff 100%),
    linear-gradient(90deg, rgba(68, 153, 238, 0.08) 1px, transparent 1px),
    linear-gradient(0deg, rgba(68, 153, 238, 0.07) 1px, transparent 1px);
  background-size: auto, auto, auto, 48px 48px, 48px 48px;
}

.login-visual-area::before {
  content: "";
  position: absolute;
  inset: 0;
  background:
    radial-gradient(circle at 20% 18%, rgba(56, 189, 248, 0.2), transparent 30%),
    radial-gradient(circle at 78% 68%, rgba(34, 120, 232, 0.14), transparent 28%),
    linear-gradient(110deg, rgba(255, 255, 255, 0.58) 0%, rgba(61, 151, 239, 0.12) 100%);
  pointer-events: none;
}

.login-visual-area::after {
  content: "";
  position: absolute;
  top: 0;
  right: 0;
  bottom: 0;
  width: 52px;
  background:
    linear-gradient(90deg, rgba(255, 255, 255, 0), rgba(255, 255, 255, 0.92)),
    linear-gradient(180deg, rgba(61, 151, 239, 0.04), rgba(255, 255, 255, 0));
  pointer-events: none;
}

.visual-card {
  position: relative;
  z-index: 1;
  width: 680px;
  max-width: 100%;
  height: 420px;
  margin: 4px auto 0;
  transform: none;
}

.monitor-frame {
  position: absolute;
  left: 50%;
  top: 18px;
  z-index: 3;
  box-sizing: border-box;
  width: 624px;
  height: 338px;
  padding: 16px;
  border: 1px solid rgba(88, 153, 223, 0.3);
  border-radius: 26px;
  background: linear-gradient(145deg, #ffffff 0%, #eef8ff 46%, #d9efff 100%);
  box-shadow:
    0 30px 70px rgba(50, 126, 208, 0.22),
    inset 0 1px 0 rgba(255, 255, 255, 0.95);
  transform: translateX(-50%) translateZ(0);
}

.monitor-frame::before {
  content: "";
  position: absolute;
  inset: 10px;
  border-radius: 20px;
  border: 1px solid rgba(87, 162, 232, 0.16);
  pointer-events: none;
}

.monitor-header {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  height: 34px;
  padding: 0 12px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.72);
}

.monitor-header span {
  width: 9px;
  height: 9px;
  margin-right: 7px;
  border-radius: 50%;
  background: #5cc9d9;
}

.monitor-header span:nth-child(2) {
  background: #8ecbff;
}

.monitor-header span:nth-child(3) {
  background: #f5c866;
}

.monitor-header i {
  flex: 1;
  height: 10px;
  margin-left: 16px;
  border-radius: 999px;
  background: linear-gradient(90deg, #2e8cea 0 86px, #b9dcff 86px 260px, transparent 260px);
}

.monitor-body {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: 76px 1fr;
  gap: 16px;
  height: 250px;
  margin-top: 16px;
}

.monitor-sidebar {
  display: flex;
  flex-direction: column;
  gap: 13px;
  padding: 16px;
  border-radius: 16px;
  background: rgba(234, 247, 255, 0.9);
}

.monitor-sidebar i {
  height: 42px;
  border-radius: 12px;
  background:
    linear-gradient(90deg, rgba(255, 255, 255, 0.72) 0 20px, transparent 20px),
    linear-gradient(135deg, #6fd7d7 0%, #55aaf5 100%);
  box-shadow: 0 10px 18px rgba(62, 151, 225, 0.12);
}

.monitor-main {
  display: grid;
  grid-template-rows: 58px 1fr 86px;
  gap: 14px;
}

.monitor-metrics {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.monitor-metrics span {
  border: 1px solid rgba(88, 153, 223, 0.16);
  border-radius: 14px;
  background:
    linear-gradient(180deg, rgba(37, 133, 230, 0.14) 0 10px, transparent 10px),
    linear-gradient(90deg, rgba(88, 191, 213, 0.22) 0 42%, rgba(255, 255, 255, 0.78) 42%);
  background-position: 14px 12px, 14px 32px;
  background-size: calc(100% - 28px) 10px, calc(100% - 28px) 8px;
  background-repeat: no-repeat;
}

.warehouse-board {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 10px;
  padding: 13px;
  border: 1px solid rgba(88, 153, 223, 0.16);
  border-radius: 16px;
  background:
    linear-gradient(90deg, rgba(21, 124, 221, 0.08) 1px, transparent 1px),
    linear-gradient(0deg, rgba(21, 124, 221, 0.07) 1px, transparent 1px),
    rgba(255, 255, 255, 0.56);
  background-size: 34px 34px, 34px 34px, auto;
}

.warehouse-board span {
  border: 1px solid rgba(88, 153, 223, 0.14);
  border-radius: 10px;
  background:
    linear-gradient(90deg, rgba(255, 255, 255, 0.78) 0 16px, transparent 16px),
    linear-gradient(180deg, #e9f7ff 0%, #cfe9ff 100%);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.8);
}

.monitor-bottom {
  display: grid;
  grid-template-columns: 1.15fr 0.85fr;
  gap: 14px;
}

.trend-line,
.order-flow {
  border: 1px solid rgba(88, 153, 223, 0.16);
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.62);
}

.trend-line {
  position: relative;
  display: flex;
  align-items: flex-end;
  gap: 12px;
  padding: 16px 18px;
}

.trend-line::before {
  content: "";
  position: absolute;
  left: 18px;
  right: 18px;
  top: 20px;
  height: 38px;
  border-bottom: 2px solid rgba(34, 136, 232, 0.2);
  border-left: 2px solid rgba(34, 136, 232, 0.12);
}

.trend-line i {
  position: relative;
  z-index: 1;
  flex: 1;
  border-radius: 999px 999px 6px 6px;
  background: linear-gradient(180deg, #3499ee 0%, #6adbd1 100%);
}

.trend-line i:nth-child(1) { height: 28px; opacity: 0.55; }
.trend-line i:nth-child(2) { height: 44px; opacity: 0.72; }
.trend-line i:nth-child(3) { height: 34px; opacity: 0.62; }
.trend-line i:nth-child(4) { height: 56px; }

.order-flow {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 11px;
  padding: 0 14px;
}

.order-flow span {
  width: 42px;
  height: 42px;
  border-radius: 14px;
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.72) 0 13px, transparent 13px),
    linear-gradient(135deg, #5bcbe1 0%, #3c9af0 100%);
  box-shadow: 0 12px 20px rgba(62, 151, 225, 0.14);
}

.monitor-stand {
  position: absolute;
  left: 50%;
  bottom: 14px;
  z-index: 2;
  width: 230px;
  height: 54px;
  transform: translateX(-50%);
  background:
    linear-gradient(180deg, rgba(75, 154, 225, 0.18) 0 28px, transparent 28px),
    linear-gradient(90deg, transparent 0 34px, rgba(82, 160, 235, 0.24) 34px 196px, transparent 196px);
  border-bottom: 10px solid rgba(74, 154, 224, 0.18);
  border-radius: 0 0 999px 999px;
}

.ceramic-stack {
  position: absolute;
  z-index: 4;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.ceramic-stack span {
  display: block;
  width: 82px;
  height: 16px;
  border-radius: 5px;
  background: linear-gradient(90deg, #ffffff 0%, #d9efff 100%);
  border: 1px solid rgba(82, 160, 235, 0.18);
  box-shadow: 0 10px 20px rgba(62, 151, 225, 0.1);
}

.stack-left {
  left: 12px;
  bottom: 86px;
}

.stack-right {
  right: 10px;
  bottom: 88px;
}

.visual-cube {
  position: absolute;
  z-index: 3;
  width: 58px;
  height: 58px;
  border-radius: 14px;
  background: linear-gradient(135deg, #52d6d0 0%, #4da6f5 100%);
  box-shadow: 0 20px 36px rgba(47, 130, 210, 0.16);
}

.cube-one {
  left: 132px;
  top: 62px;
}

.cube-two {
  right: 106px;
  bottom: 128px;
  width: 42px;
  height: 42px;
  background: linear-gradient(135deg, #ffd36f 0%, #54aafa 100%);
}

.cube-three {
  left: 220px;
  bottom: 114px;
  width: 34px;
  height: 34px;
  background: linear-gradient(135deg, #71e2c6 0%, #95bcff 100%);
}

.visual-caption {
  position: relative;
  z-index: 1;
  margin-top: 18px;
  text-align: center;
}

.caption-title {
  font-size: 26px;
  font-weight: 700;
  color: #0f4786;
}

.caption-text {
  margin-top: 10px;
  color: #6f88a6;
  font-size: 14px;
}

.login-form-area {
  flex: 0 0 500px;
  display: flex;
  align-items: stretch;
  justify-content: center;
  padding: 0 46px;
  border-left: 1px solid rgba(203, 226, 248, 0.7);
  background:
    linear-gradient(90deg, rgba(246, 251, 255, 0.96) 0%, #ffffff 18%, #fbfdff 100%);
  box-shadow: -16px 0 34px rgba(180, 218, 247, 0.2);
}

.login-panel {
  display: flex;
  width: 100%;
  min-height: 100%;
  margin: 0;
  padding: 76px 0 78px;
  box-sizing: border-box;
  flex-direction: column;
  justify-content: flex-start;
}

.form-header {
  margin-bottom: 44px;
}

.login-tabs {
  display: flex;
  justify-content: center;
  font-size: 17px;
  font-weight: 600;
  color: #6f7b8b;
}

.login-tabs span {
  position: relative;
  padding-bottom: 12px;
}

.login-tabs .active {
  color: #1476d4;
}

.login-tabs .active::after {
  content: "";
  position: absolute;
  left: 50%;
  bottom: 0;
  width: 42px;
  height: 3px;
  transform: translateX(-50%);
  border-radius: 999px;
  background: linear-gradient(90deg, #1476d4, #3b9cec);
}

.login-form {
  display: flex;
  flex: 1;
  flex-direction: column;

  ::v-deep .el-form-item {
    margin-bottom: 34px;
  }

  ::v-deep .el-input input {
    height: 54px;
    line-height: 54px;
    padding-left: 42px;
    border: 1px solid #dae8f6;
    border-radius: 6px;
    background: #ffffff;
    color: #24364d;
    font-size: 14px;
  }

  ::v-deep .el-input input:focus {
    border-color: #247bd3;
    box-shadow: 0 0 0 3px rgba(36, 123, 211, 0.1);
  }

  ::v-deep .el-input__prefix {
    left: 14px;
    display: flex;
    align-items: center;
  }
}

.input-icon {
  font-size: 16px;
  color: #75879d;
}

.captcha-wrapper {
  display: flex;
  gap: 10px;
  align-items: center;

  .el-input {
    flex: 1;
  }
}

.login-code {
  width: 110px;
  height: 54px;
  overflow: hidden;
  border: 1px solid #dae8f6;
  border-radius: 6px;
  background: #f7fbff;
  cursor: pointer;
}


.login-code-img {
  width: 100%;
  height: 100%;
  cursor: pointer;
  /* 加个圆角让它好看点 */
  border-radius: 4px;
  /* 如果没图，加个浅灰背景占位 */
  background-color: #f0f2f5;
  /* 强制 object-fit 防止变形 */
  object-fit: cover;
}

.form-actions {
  display: flex;
  justify-content: flex-start;
  margin: 0 0 34px;

  ::v-deep .el-checkbox__label {
    color: #6f7b8b;
    font-size: 13px;
  }

  ::v-deep .el-checkbox__input.is-checked .el-checkbox__inner {
    background-color: #1476d4;
    border-color: #1476d4;
  }
}

.submit-item {
  width: 100%;
  margin-top: auto;
  margin-bottom: 0 !important;
}

.login-submit-btn {
  width: 100%;
  height: 58px;
  border: 0;
  border-radius: 6px;
  background: linear-gradient(90deg, #1476d4 0%, #3898ed 100%);
  color: #ffffff;
  font-size: 16px;
  font-weight: 700;
  cursor: pointer;
  box-shadow: 0 14px 28px rgba(20, 118, 212, 0.24);
  transition: transform 0.18s ease, box-shadow 0.18s ease;
}

.login-submit-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 18px 34px rgba(20, 118, 212, 0.3);
}

.login-submit-btn:disabled {
  background: #b9c7d8;
  box-shadow: none;
  cursor: not-allowed;
  transform: none;
}

.go-official-wrapper {
  display: flex;
  justify-content: center;
  margin-top: 16px;
}

.go-official-link {
  color: #1476d4;
  font-size: 14px;
  text-decoration: none;
  cursor: pointer;
  transition: color 0.2s;
}

.go-official-link:hover {
  color: #3898ed;
  text-decoration: underline;
}

.el-login-footer {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 44px;
  z-index: 2;
  display: flex;
  align-items: center;
  justify-content: center;
  color: rgba(255, 255, 255, 0.94);
  font-size: 13px;
}

.el-login-footer::before {
  content: "";
  position: absolute;
  top: -24px;
  left: 50%;
  width: 360px;
  height: 1px;
  transform: translateX(-50%);
  background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.5), transparent);
}

.footer-divider {
  margin: 0 12px;
  color: rgba(255, 255, 255, 0.56);
}

/* 矮屏（笔记本 / 缩放 125%）下压缩留白与插画，保证一屏放下、不出现滚动条 */
@media (max-height: 780px) {
  .login-container {
    padding: 18px 0 26px;
    gap: 12px;
  }

  .login-box {
    min-height: 460px;
  }

  .visual-card {
    height: 340px;
    margin: -16px auto 0;
    transform: scale(0.8);
    transform-origin: center center;
  }

  .brand-logo {
    width: 42px;
    height: 42px;
    margin-right: 12px;
  }

  .brand-title {
    font-size: 24px;
  }

  .brand-subtitle {
    font-size: 16px;
  }

  .el-login-footer {
    bottom: 14px;
  }
}

@media (max-width: 980px) {
  .login-container {
    padding: 38px 0 72px;
    gap: 22px;
  }

  .brand-header {
    justify-content: center;
    width: calc(100vw - 32px);
    max-width: calc(100vw - 32px);
    padding-right: 0;
  }

  .brand-title {
    font-size: 22px;
  }

  .brand-divider,
  .brand-subtitle {
    display: none;
  }

  .login-box {
    width: calc(100vw - 32px);
    max-width: calc(100vw - 32px);
    min-height: 0;
    margin-top: 0;
  }

  .login-visual-area {
    display: none;
  }

  .login-form-area {
    flex: 1 1 auto;
    padding: 38px 26px;
  }

  .login-panel {
    min-height: auto;
    padding: 0;
  }

  .el-login-footer {
    bottom: 20px;
    padding: 0 16px;
    flex-wrap: wrap;
    gap: 4px;
  }
}
</style>
