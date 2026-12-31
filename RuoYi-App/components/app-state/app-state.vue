<template>
  <view class="app-state">
    <view v-if="status === 'loading'" class="app-state__box">
      <view class="app-state__spinner"></view>
      <view class="app-state__text">{{ text || '加载中…' }}</view>
    </view>

    <view v-else-if="status === 'error'" class="app-state__box">
      <uni-icons type="info-filled" size="34" color="#c9d3df"></uni-icons>
      <view class="app-state__title">{{ text || '加载失败' }}</view>
      <view class="app-state__desc">请检查网络或稍后重试</view>
      <button class="app-state__btn" @click="$emit('retry')">重新加载</button>
    </view>

    <view v-else class="app-state__box">
      <uni-icons :type="icon" size="34" color="#c9d3df"></uni-icons>
      <view class="app-state__title">{{ text || '暂无数据' }}</view>
      <view v-if="desc" class="app-state__desc">{{ desc }}</view>
    </view>
  </view>
</template>

<script>
  export default {
    name: 'app-state',
    props: {
      // loading | empty | error
      status: {
        type: String,
        default: 'empty'
      },
      text: {
        type: String,
        default: ''
      },
      desc: {
        type: String,
        default: ''
      },
      icon: {
        type: String,
        default: 'list'
      }
    }
  }
</script>

<style lang="scss" scoped>
  .app-state {
    padding: 48px 24px;
  }

  .app-state__box {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 8px;
  }

  .app-state__spinner {
    width: 26px;
    height: 26px;
    border: 2px solid #dfe7f0;
    border-top-color: #1f6fb8;
    border-radius: 50%;
    animation: app-state-spin 0.8s linear infinite;
  }

  @keyframes app-state-spin {
    to {
      transform: rotate(360deg);
    }
  }

  .app-state__title {
    font-size: 14px;
    line-height: 20px;
    color: #6b7c90;
  }

  .app-state__desc {
    font-size: 12px;
    line-height: 18px;
    color: #9aa9bb;
    text-align: center;
  }

  .app-state__text {
    font-size: 12px;
    color: #8a98aa;
  }

  .app-state__btn {
    margin-top: 8px;
    height: 34px;
    line-height: 34px;
    padding: 0 22px;
    font-size: 13px;
    color: #1f6fb8;
    background: #eaf3fc;
    border: 1px solid #cfe3f6;
    border-radius: 8px;

    &::after {
      border: 0;
    }
  }
</style>