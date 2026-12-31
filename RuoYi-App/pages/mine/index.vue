<template>
  <view class="mine-page">
    <view class="header">
      <view class="header__brand">
        <image v-if="avatar" class="header__avatar" :src="avatar" mode="aspectFill" @click="handleToAvatar"></image>
        <view v-else class="header__avatar header__avatar--empty" @click="handleToAvatar">
          <uni-icons type="person-filled" size="24" color="#ffffff"></uni-icons>
        </view>
        <view class="header__info" @click="handleToInfo">
          <view class="header__name">{{ displayName }}</view>
          <view class="header__role">{{ roleLabel }}</view>
        </view>
      </view>
      <view class="header__edit" @click="handleToInfo">个人信息</view>
    </view>

    <view class="stat-card">
      <view class="stat">
        <view class="stat__value">{{ home.pendingReview || 0 }}</view>
        <view class="stat__label">待阅份数</view>
      </view>
      <view class="stat">
        <view class="stat__value">{{ home.pendingRecheck || 0 }}</view>
        <view class="stat__label">待复核</view>
      </view>
      <view class="stat">
        <view class="stat__value">{{ home.classCount || 0 }}</view>
        <view class="stat__label">我的班级</view>
      </view>
    </view>

    <view class="menu-list">
      <view class="list-cell list-cell-arrow" @click="handleToInfo">
        <view class="menu-item-box">
          <view class="menu-icon-wrap"><uni-icons type="person" size="18" color="#1f6fb8"></uni-icons></view>
          <view>个人信息</view>
        </view>
      </view>
      <view class="list-cell list-cell-arrow" @click="handleToPwd">
        <view class="menu-item-box">
          <view class="menu-icon-wrap"><uni-icons type="locked" size="18" color="#168d78"></uni-icons></view>
          <view>修改密码</view>
        </view>
      </view>
      <view class="list-cell list-cell-arrow" @click="handleToSetting">
        <view class="menu-item-box">
          <view class="menu-icon-wrap"><uni-icons type="gear" size="18" color="#d9822b"></uni-icons></view>
          <view>应用设置</view>
        </view>
      </view>
      <view class="list-cell list-cell-arrow" @click="handleHelp">
        <view class="menu-item-box">
          <view class="menu-icon-wrap"><uni-icons type="help" size="18" color="#5667c4"></uni-icons></view>
          <view>常见问题</view>
        </view>
      </view>
      <view class="list-cell list-cell-arrow" @click="handleAbout">
        <view class="menu-item-box">
          <view class="menu-icon-wrap"><uni-icons type="info" size="18" color="#0a95c2"></uni-icons></view>
          <view>关于我们</view>
        </view>
      </view>
    </view>

    <view class="menu-list">
      <view class="list-cell list-cell-arrow list-cell--logout" @click="handleLogout">
        <view class="menu-item-box menu-item-box--logout">
          <view class="menu-icon-wrap"><uni-icons type="undo-filled" size="18" color="#d45d57"></uni-icons></view>
          <view>退出登录</view>
        </view>
      </view>
    </view>

    <view class="footer-tip">智能阅卷系统 · 教师端</view>
  </view>
</template>

<script>
import { getTeacherHome } from '@/api/grading'
import { removeToken } from '@/utils/auth'

export default {
  data() {
    return {
      home: {}
    }
  },
  computed: {
    avatar() {
      return this.$store.state.user.avatar
    },
    name() {
      return this.$store.state.user.name
    },
    displayName() {
      return this.name || '点击登录'
    },
    roles() {
      const roles = this.$store.state.user.roles || []
      return Array.isArray(roles) ? roles : [roles].filter(Boolean)
    },
    isAdmin() {
      return this.roles.indexOf('admin') > -1
    },
    roleLabel() {
      if (!this.name) return '请登录后使用系统'
      if (this.isAdmin) return '系统管理员'
      if (this.roles.indexOf('teacher') > -1 || this.roles.indexOf('grading_teacher') > -1) return '阅卷教师'
      return '教师'
    }
  },
  onShow() {
    getTeacherHome()
      .then(res => {
        this.home = (res && res.data) || {}
      })
      .catch(() => {
        this.home = {}
      })
  },
  methods: {
    handleToInfo() {
      if (!this.name) {
        this.handleToLogin()
        return
      }
      this.$tab.navigateTo('/pages/mine/info/index')
    },
    handleToAvatar() {
      if (!this.name) {
        this.handleToLogin()
        return
      }
      this.$tab.navigateTo('/pages/mine/avatar/index')
    },
    handleToPwd() {
      this.$tab.navigateTo('/pages/mine/pwd/index')
    },
    handleToSetting() {
      this.$tab.navigateTo('/pages/mine/setting/index')
    },
    handleHelp() {
      this.$tab.navigateTo('/pages/mine/help/index')
    },
    handleAbout() {
      this.$tab.navigateTo('/pages/mine/about/index')
    },
    handleToLogin() {
      this.$tab.reLaunch('/pages/login')
    },
    handleLogout() {
      // 未登录时也应清理残留登录态，避免登录页判定为已登录而直接跳回首页
      if (!this.name) {
        this.forceLogout()
        return
      }
      this.$modal.confirm('您确定退出登录吗？').then(() => {
        Promise.resolve(this.$store.dispatch('LogOut')).catch(() => {}).then(() => {
          this.forceLogout()
        })
      }).catch(() => {})
    },
    // 兜底清理：即使 store 未清干净，也强制移除本地 token 再回登录页
    forceLogout() {
      removeToken()
      try {
        this.$store.commit('SET_TOKEN', '')
        this.$store.commit('SET_ROLES', [])
        this.$store.commit('SET_PERMISSIONS', [])
      } catch (e) {}
      uni.reLaunch({
        url: '/pages/login',
        fail: () => {
          uni.redirectTo({ url: '/pages/login' })
        }
      })
    }
  }
}
</script>

<style lang="scss" scoped>
page {
  background: #f4f6fa;
}

.mine-page {
  min-height: 100vh;
  padding-bottom: calc(16px + env(safe-area-inset-bottom));
  background: #f4f6fa;
}

.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: calc(18px + env(safe-area-inset-top)) 16px 34px;
  background: linear-gradient(135deg, #12395b 0%, #1f6fb8 62%, #3aa894 120%);
  color: #ffffff;
}

.header__brand {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}

.header__avatar {
  width: 52px;
  height: 52px;
  border-radius: 50%;
  border: 2px solid rgba(255, 255, 255, 0.5);
}

.header__avatar--empty {
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.18);
}

.header__info {
  min-width: 0;
}

.header__name {
  font-size: 19px;
  line-height: 25px;
  font-weight: 700;
}

.header__role {
  margin-top: 2px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.8);
}

.header__edit {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.86);
}

.stat-card {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  margin: -20px 12px 0;
  padding: 14px 0;
  border-radius: 12px;
  background: #ffffff;
  box-shadow: 0 4px 14px rgba(24, 60, 96, 0.08);
}

.stat {
  text-align: center;
}

.stat + .stat {
  border-left: 1px solid #eef2f7;
}

.stat__value {
  font-size: 20px;
  font-weight: 700;
  color: #1f6fb8;
}

.stat__label {
  margin-top: 2px;
  font-size: 11px;
  color: #7a8ca3;
}

.menu-list {
  margin: 12px 12px 0;
  border-radius: 12px;
  overflow: hidden;
  background: #ffffff;
  box-shadow: 0 2px 10px rgba(24, 60, 96, 0.05);
}

.menu-icon-wrap {
  width: 26px;
  height: 26px;
  margin-right: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.list-cell--logout {
  color: #d45d57 !important;
}

.menu-item-box--logout {
  color: #d45d57 !important;
  font-weight: 600;
}

.footer-tip {
  margin-top: 22px;
  text-align: center;
  font-size: 11px;
  color: #b3bfcd;
}
</style>