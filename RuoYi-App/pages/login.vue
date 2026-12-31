<template>
  <view class="login-page">
    <view class="login-shell">
      <view class="logo-content">
        <view class="logo-wrapper">
          <image class="login-logo" :src="loginLogo" mode="aspectFit"></image>
        </view>
        <text class="title">{{ loginTitle }}</text>
        <text class="subtitle">高效 · 智能 · 可靠</text>
      </view>

      <view class="login-card">
        <view class="login-field-note">账号</view>
        <view class="input-item">
          <view class="iconfont icon-user icon"></view>
          <input
            v-model="loginForm.username"
            class="input"
            type="text"
            placeholder="请输入您的账号"
            maxlength="30"
            confirm-type="next"
            @confirm="focusPassword"
          />
        </view>

        <view class="login-field-note login-field-note--spaced">密码</view>
        <view class="input-item">
          <view class="iconfont icon-password icon"></view>
          <input
            ref="passwordInput"
            v-model="loginForm.password"
            type="password"
            class="input"
            placeholder="请输入您的密码"
            maxlength="20"
            :confirm-type="captchaEnabled ? 'next' : 'done'"
            @confirm="captchaEnabled ? focusCode() : handleLogin()"
          />
        </view>

        <template v-if="captchaEnabled">
          <view class="login-field-note login-field-note--spaced">验证码</view>
          <view class="input-item input-item--captcha">
            <view class="iconfont icon-code icon"></view>
            <input
              ref="codeInput"
              v-model="loginForm.code"
              type="number"
              class="input"
              placeholder="请输入您的验证码"
              maxlength="4"
              confirm-type="done"
              @confirm="handleLogin"
            />
            <view class="login-code" @click.stop="getCode">
              <image :src="codeUrl" class="login-code-img"></image>
            </view>
          </view>
        </template>

        <view class="action-btn">
          <button @click="handleLogin" class="login-btn">登 录</button>
        </view>

        <view class="xieyi text-center">
          <text class="text-grey1">登录即代表同意</text>
          <text @click="handleUserAgrement" class="text-blue">《用户协议》</text>
          <text @click="handlePrivacy" class="text-blue">《隐私协议》</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script>
  import { getCodeImg } from '@/api/login'
  import { getToken } from '@/utils/auth'

  export default {
    data() {
      return {
        codeUrl: "",
        captchaEnabled: true,
        // 教师账号由学校管理员在 PC 端创建，移动端不提供注册
        globalConfig: getApp().globalData.config,
        loginForm: {
          username: "",
          password: "",
          code: "",
          uuid: ""
        }
      }
    },
    created() {
      this.getCode()
    },
    computed: {
      appInfo() {
        const cfg = this.globalConfig || (getApp().globalData && getApp().globalData.config) || {}
        return cfg.appInfo || {}
      },
      // 与 PC 登录页一致：标题/Logo 取自应用配置，避免展示为空
      loginTitle() {
        return this.appInfo.name || '智能阅卷系统'
      },
      loginLogo() {
        return this.appInfo.logo || '/static/logo.png'
      }
    },
    onLoad() {
      //#ifdef H5
      if (getToken()) {
        this.$tab.reLaunch('/pages/index')
      }
      //#endif
    },
    methods: {
      focusPassword() {
        this.$refs.passwordInput && this.$refs.passwordInput.focus && this.$refs.passwordInput.focus()
      },
      focusCode() {
        this.$refs.codeInput && this.$refs.codeInput.focus && this.$refs.codeInput.focus()
      },
      // 隐私协议
      handlePrivacy() {
        const agreements = this.appInfo.agreements || []
        this.openAgreement(agreements[0] || { title: '隐私协议', content: '暂无协议内容' })
      },
      // 用户协议
      handleUserAgrement() {
        const agreements = this.appInfo.agreements || []
        this.openAgreement(agreements[1] || { title: '用户协议', content: '暂无协议内容' })
      },
      openAgreement(site) {
        const title = encodeURIComponent(site.title || '协议')
        const content = encodeURIComponent(site.content || '')
        this.$tab.navigateTo(`/pages/common/textview/index?title=${title}&content=${content}`)
      },
      // 获取图形验证码
      getCode() {
        getCodeImg().then(res => {
          this.captchaEnabled = res.captchaEnabled === undefined ? true : res.captchaEnabled
          if (this.captchaEnabled) {
            this.codeUrl = 'data:image/gif;base64,' + res.img
            this.loginForm.uuid = res.uuid
          }
        })
      },
      // 登录方法
      async handleLogin() {
        if (this.loginForm.username === "") {
          this.$modal.msgError("请输入您的账号")
        } else if (this.loginForm.password === "") {
          this.$modal.msgError("请输入您的密码")
        } else if (this.loginForm.code === "" && this.captchaEnabled) {
          this.$modal.msgError("请输入您的验证码")
        } else {
          this.$modal.loading("登录中...")
          this.pwdLogin()
        }
      },
      // 密码登录
      async pwdLogin() {
        this.$store.dispatch('Login', this.loginForm).then(() => {
          this.$modal.closeLoading()
          this.loginSuccess()
        }).catch(() => {
          if (this.captchaEnabled) {
            this.getCode()
          }
        })
      },
      // 登录成功后，处理函数
      loginSuccess(result) {
        // 设置用户信息
        this.$store.dispatch('GetInfo').then(res => {
          this.$tab.reLaunch('/pages/index')
        })
      }
    }
  }
</script>

<style lang="scss" scoped>
  /* 页面背景由 .login-page 控制；scoped 内的 page 选择器不生效，故移除 */

  .login-page {
    min-height: 100vh;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: calc(48px + env(safe-area-inset-top)) 24px calc(32px + env(safe-area-inset-bottom));
    position: relative;
    overflow: hidden;
    background: linear-gradient(180deg, #eaf3fd 0%, #f6faff 46%, #ffffff 100%);
  }

  /* 主体区 */
  .login-shell {
    width: 100%;
    max-width: 400px;
    position: relative;
    z-index: 1;
    transform: translateY(-16px);
  }

  /* Logo 区域 */
  .logo-content {
    display: flex;
    flex-direction: column;
    align-items: center;
    margin-bottom: 32px;
  }

  .logo-wrapper {
    width: 80px;
    height: 80px;
    border-radius: 20px;
    background: #ffffff;
    box-shadow: 0 8px 24px rgba(31, 111, 184, 0.12);
    display: flex;
    align-items: center;
    justify-content: center;
  }

  .login-logo {
    width: 52px;
    height: 52px;
    border: 0;
    border-radius: 0;
    background: transparent;
  }

  .title {
    margin-top: 18px;
    color: #1e293b;
    font-size: 22px;
    line-height: 32px;
    font-weight: 700;
    letter-spacing: 1px;
  }

  .subtitle {
    margin-top: 6px;
    color: #94a3b8;
    font-size: 13px;
    line-height: 18px;
    letter-spacing: 2px;
  }

  /* 表单区域 - 无卡片框，与背景融合 */
  .login-card {
    width: 100%;
    padding: 0;
    background: transparent;
  }

  /* 字段标签 */
  .login-field-note {
    margin: 0 0 8px 4px;
    color: #475569;
    font-size: 14px;
    line-height: 20px;
    font-weight: 600;
    text-align: left;
  }

  .login-field-note--spaced {
    margin-top: 20px;
  }

  /* 输入区 */
  .input-item {
    width: 100%;
    height: 48px;
    margin-bottom: 4px;
    display: flex;
    align-items: center;
    border: 1px solid #dde4ed;
    border-radius: 10px;
    background: #ffffff;
    transition: border-color 0.2s, box-shadow 0.2s;
    overflow: hidden;

    &:focus-within {
      border-color: #60a5fa;
      box-shadow: 0 0 0 4px rgba(96, 165, 250, 0.1);
    }

    .icon {
      flex: 0 0 auto;
      margin-left: 14px;
      color: #b0bec5;
      font-size: 18px;
      transition: color 0.2s;
    }

    &:focus-within .icon {
      color: #60a5fa;
    }

    .input {
      flex: 1 1 auto;
      min-width: 0;
      width: auto;
      padding: 0 14px;
      color: #1e293b;
      font-size: 15px;
      line-height: 22px;
      text-align: left;
      height: 100%;
    }
  }

  /* 验证码 */
  .input-item--captcha {
    padding-right: 0;
  }

  .login-code {
    flex: 0 0 108px;
    width: 108px;
    height: 40px;
    margin-right: 4px;
    display: flex;
    align-items: center;
    justify-content: center;
    border-left: 1px solid #dde4ed;

    .login-code-img {
      width: 100px;
      height: 36px;
      border-radius: 6px;
      object-fit: contain;
    }
  }

  /* 按钮 */
  .action-btn {
    margin-top: 28px;
  }

  .login-btn {
    width: 100%;
    height: 48px;
    line-height: 48px;
    border: none;
    border-radius: 10px !important;
    background: linear-gradient(135deg, #2b80c9 0%, #1f6fb8 100%) !important;
    color: #ffffff !important;
    font-size: 16px;
    font-weight: 600;
    letter-spacing: 4px;
    box-shadow: 0 4px 16px rgba(31, 111, 184, 0.25);
    transition: transform 0.15s, box-shadow 0.15s;

    &::after {
      border: none;
    }

    &:active {
      transform: scale(0.97);
      box-shadow: 0 2px 8px rgba(31, 111, 184, 0.3);
    }
  }

  /* 底部链接 */
  .reg {
    margin-top: 20px;
    font-size: 13px;
  }

  .xieyi {
    margin-top: 16px;
    color: #acb8c4;
    font-size: 12px;
    line-height: 20px;
  }

  /* 文本色 */
  .text-grey1 {
    color: #acb8c4;
  }

  .text-blue {
    color: #5a9fd4;
  }

  .text-center {
    text-align: center;
  }
</style>
