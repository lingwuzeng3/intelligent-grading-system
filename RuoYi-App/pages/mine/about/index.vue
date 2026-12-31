<template>
  <view class="about-page">
    <view class="brand">
      <image class="brand__logo" src="/static/logo.png" mode="aspectFill"></image>
      <view class="brand__name">智能阅卷系统</view>
      <view class="brand__desc">教师端 · 在线阅卷与成绩查看</view>
    </view>

    <view class="menu-list">
      <view class="list-cell">
        <view class="menu-item-box">
          <view>版本信息</view>
          <view class="menu-value">v{{ version }}</view>
        </view>
      </view>
      <view class="list-cell">
        <view class="menu-item-box">
          <view>移动端定位</view>
          <view class="menu-value">阅卷 / 采集 / 看数</view>
        </view>
      </view>
      <view class="list-cell">
        <view class="menu-item-box">
          <view>核心功能</view>
          <view class="menu-value">在线打分 / 拍照上传 / 成绩分析</view>
        </view>
      </view>
      <view class="list-cell">
        <view class="menu-item-box">
          <view>数据来源</view>
          <view class="menu-value">学校阅卷平台</view>
        </view>
      </view>
    </view>

    <view class="copyright">
      <view>仅限授权教师使用</view>
      <view>Copyright &copy; 2026 智能阅卷系统</view>
    </view>
  </view>
</template>

<script>
export default {
  data() {
    return {
      version: getApp().globalData.config.appInfo.version
    }
  }
}
</script>

<style lang="scss" scoped>
page {
  background: #f4f6fa;
}

.about-page {
  min-height: 100vh;
  padding: 6px 0 24px;
  background: #f4f6fa;
}

.brand {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 28px 0 20px;
}

.brand__logo {
  width: 64px;
  height: 64px;
  border-radius: 14px;
  box-shadow: 0 6px 18px rgba(31, 111, 184, 0.2);
}

.brand__name {
  margin-top: 10px;
  font-size: 17px;
  font-weight: 700;
  color: #1d2b3d;
}

.brand__desc {
  margin-top: 4px;
  font-size: 12px;
  color: #8a98aa;
}

.menu-list {
  margin: 0 12px;
  border-radius: 12px;
  overflow: hidden;
  background: #ffffff;
  box-shadow: 0 2px 10px rgba(24, 60, 96, 0.05);
}

.menu-value {
  margin-left: auto;
  max-width: 62%;
  font-size: 12px;
  color: #8a98aa;
  text-align: right;
}

.copyright {
  margin-top: 26px;
  text-align: center;
  font-size: 11px;
  line-height: 20px;
  color: #b3bfcd;
}
</style>