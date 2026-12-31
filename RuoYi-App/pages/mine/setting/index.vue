<template>
  <view class="setting-page">
    <view class="section-title">基础设置</view>
    <view class="menu-list">
      <view class="list-cell list-cell-arrow" @click="handleToPwd">
        <view class="menu-item-box">
          <view class="menu-icon-wrap"><uni-icons type="locked" size="18" color="#1f6fb8"></uni-icons></view>
          <view>修改密码</view>
        </view>
      </view>
      <view class="list-cell list-cell-arrow" @click="handleToUpgrade">
        <view class="menu-item-box">
          <view class="menu-icon-wrap"><uni-icons type="refresh" size="18" color="#168d78"></uni-icons></view>
          <view>检查更新</view>
          <view class="menu-value">v{{ version }}</view>
        </view>
      </view>
      <view class="list-cell list-cell-arrow" @click="handleCleanCache">
        <view class="menu-item-box">
          <view class="menu-icon-wrap"><uni-icons type="trash" size="18" color="#d45d57"></uni-icons></view>
          <view>清理缓存</view>
          <view class="menu-value">{{ cacheSize }}</view>
        </view>
      </view>
    </view>
  </view>
</template>

<script>
import config from '@/config'

// 只清理业务缓存，保留登录态
const CACHE_KEYS = ['notice_read_ids']

export default {
  data() {
    return {
      version: config.appInfo.version,
      cacheSize: ''
    }
  },
  onShow() {
    this.refreshCacheSize()
  },
  methods: {
    handleToPwd() {
      this.$tab.navigateTo('/pages/mine/pwd/index')
    },
    handleToUpgrade() {
      this.$modal.showToast('当前已是最新版本')
    },
    draftKeys() {
      try {
        const info = uni.getStorageInfoSync()
        const keys = Array.isArray(info.keys) ? info.keys.map(String) : []
        return keys.filter(key => /^review_draft_/.test(key))
      } catch (e) {
        return []
      }
    },
    refreshCacheSize() {
      const count = CACHE_KEYS.length + this.draftKeys().length
      try {
        const info = uni.getStorageInfoSync()
        this.cacheSize = count ? `${count} 项 · ${info.currentSize}KB` : `${info.currentSize}KB`
      } catch (e) {
        this.cacheSize = ''
      }
    },
    handleCleanCache() {
      this.$modal.confirm('您确认清理本地缓存？未提交的打分草稿会被删除。').then(() => {
        this.$modal.loading('正在清理')
        CACHE_KEYS.forEach(key => {
          try {
            uni.removeStorageSync(key)
          } catch (e) {}
        })
        this.draftKeys().forEach(key => {
          try {
            uni.removeStorageSync(key)
          } catch (e) {}
        })
        this.refreshCacheSize()
        this.$modal.closeLoading()
        this.$modal.showToast('已清理缓存')
      })
    }
  }
}
</script>

<style lang="scss" scoped>
page {
  background: #f4f6fa;
}

.setting-page {
  min-height: 100vh;
  padding: 4px 0 18px;
  background: #f4f6fa;
}

.section-title {
  margin: 14px 16px 8px;
  font-size: 13px;
  font-weight: 600;
  color: #6b7c90;
}

.menu-list {
  margin: 0 12px;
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

.menu-value {
  margin-left: auto;
  padding-right: 14px;
  max-width: 170px;
  font-size: 12px;
  color: #8a98aa;
}
</style>