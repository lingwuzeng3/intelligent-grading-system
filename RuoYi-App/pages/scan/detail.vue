<template>
  <view class="page">
    <view v-if="!sheetId" class="tip">请从「识别核对」或「阅卷任务」选择一张答题卡查看</view>

    <block v-else>
      <view class="image-card" v-if="imageUrl">
        <image :src="imageUrl" mode="widthFix" class="image-card__img" @click="previewImage"></image>
      </view>

      <view class="info">
        <view class="info__row">
          <text class="info__label">学生</text>
          <text class="info__value">{{ sheet.studentName || '未绑定学生' }}<text v-if="sheet.studentNo">（{{ sheet.studentNo }}）</text></text>
        </view>
        <view class="info__row">
          <text class="info__label">扫描状态</text>
          <text class="info__value" :class="{ 'info__value--danger': sheet.scanStatus === '2' }">{{ scanLabel(sheet.scanStatus) }}</text>
        </view>
        <view class="info__row" v-if="sheet.abnormalRemark">
          <text class="info__label">异常说明</text>
          <text class="info__value info__value--danger">{{ sheet.abnormalRemark }}</text>
        </view>
      </view>

      <view class="summary">
        <view class="summary__item">
          <view class="summary__num">{{ list.length }}</view>
          <view class="summary__label">识别题数</view>
        </view>
        <view class="summary__item">
          <view class="summary__num">{{ correctCount }}</view>
          <view class="summary__label">答对</view>
        </view>
        <view class="summary__item">
          <view class="summary__num">{{ totalScore }}</view>
          <view class="summary__label">客观题得分</view>
        </view>
      </view>

      <view class="actions">
        <button class="btn" size="mini" :loading="loading" @click="load">刷新</button>
        <button class="btn btn--primary" size="mini" :loading="recognizing" @click="handleRecognize">重新识别</button>
      </view>

      <view v-if="loading" class="tip">加载中...</view>

      <view v-else-if="list.length" class="list">
        <view v-for="item in list" :key="item.detailId" class="row">
          <view class="row__no">{{ item.questionNo }}</view>
          <view class="row__answer">{{ item.answer || '（空）' }}</view>
          <view class="row__flag" :class="item.isCorrect === '1' ? 'row__flag--ok' : 'row__flag--bad'">
            {{ item.isCorrect === '1' ? '对' : '错' }}
          </view>
          <view class="row__score">{{ item.score === null || item.score === undefined ? '-' : item.score }}</view>
        </view>
      </view>

      <view v-else class="tip">暂无识别结果</view>
    </block>
  </view>
</template>

<script>
  import config from '@/config'
  import { getSheet } from '@/api/grading'
  import { recognizeAndWait } from '@/utils/recognize'

  export default {
    data() {
      return {
        sheetId: null,
        sheet: {},
        list: [],
        loading: false,
        recognizing: false
      }
    },
    computed: {
      imageUrl() {
        const url = this.sheet.imageUrl
        if (!url) return ''
        return /^https?:/i.test(url) ? url : config.baseUrl + url
      },
      correctCount() {
        return this.list.filter(item => item.isCorrect === '1').length
      },
      scanLabel(status) {
        return { '0': '未扫描', '1': '已扫描', '2': '识别失败', '3': '识别中' }[String(status)] || '-'
      },
      totalScore() {
        const sum = this.list.reduce((total, item) => total + (Number(item.score) || 0), 0)
        return Math.round(sum * 100) / 100
      }
    },
    onLoad(options) {
      this.sheetId = options.sheetId || null
      if (this.sheetId) {
        this.load()
      }
    },
    methods: {
      load() {
        this.loading = true
        getSheet(this.sheetId).then(res => {
          const data = (res && res.data) || {}
          this.sheet = data.sheet || {}
          this.list = (data.details || []).sort((a, b) => Number(a.questionNo) - Number(b.questionNo))
        }).finally(() => {
          this.loading = false
        })
      },
      previewImage() {
        if (!this.imageUrl) return
        uni.previewImage({ urls: [this.imageUrl], current: this.imageUrl })
      },
      handleRecognize() {
        if (!this.sheet.studentId) {
          uni.showToast({ title: '请先认领学生后再识别', icon: 'none' })
          return
        }
        this.recognizing = true
        recognizeAndWait(this.sheetId).then(res => {
          uni.showToast({ title: '识别 ' + (res.recognizedCount || 0) + ' 题', icon: 'none' })
          this.load()
        }).catch(err => {
          const msg = err && err.message ? err.message : '识别失败，请稍后重试'
          uni.showToast({ title: msg, icon: 'none' })
          this.load()
        }).finally(() => {
          this.recognizing = false
        })
      }
    }
  }
</script>

<style scoped>
  .page {
    min-height: 100vh;
    background: #f5f7fa;
    padding: 24rpx;
    box-sizing: border-box;
  }

  .image-card {
    background: #ffffff;
    border-radius: 16rpx;
    padding: 12rpx;
    margin-bottom: 20rpx;
  }

  .image-card__img {
    width: 100%;
    border-radius: 12rpx;
  }

  .summary {
    display: flex;
    background: #ffffff;
    border-radius: 16rpx;
    padding: 28rpx 0;
  }

  .info {
    background: #ffffff;
    border-radius: 16rpx;
    padding: 8rpx 24rpx;
    margin-bottom: 20rpx;
  }

  .info__row {
    display: flex;
    align-items: flex-start;
    padding: 16rpx 0;
    border-bottom: 1rpx solid #f0f2f5;
    font-size: 27rpx;
  }

  .info__row:last-child {
    border-bottom: none;
  }

  .info__label {
    flex: 0 0 140rpx;
    color: #909399;
  }

  .info__value {
    flex: 1;
    color: #303133;
  }

  .info__value--danger {
    color: #d9534f;
  }

  .summary__item {
    flex: 1;
    text-align: center;
  }

  .summary__num {
    font-size: 40rpx;
    font-weight: 600;
    color: #1f6fb8;
  }

  .summary__label {
    margin-top: 6rpx;
    font-size: 24rpx;
    color: #909399;
  }

  .actions {
    display: flex;
    gap: 20rpx;
    margin: 20rpx 0;
  }

  .btn {
    flex: 1;
    margin: 0;
  }

  .btn--primary {
    background: #1f6fb8;
    color: #ffffff;
  }

  .list {
    background: #ffffff;
    border-radius: 16rpx;
    padding: 8rpx 24rpx;
  }

  .row {
    display: flex;
    align-items: center;
    padding: 18rpx 0;
    border-bottom: 1rpx solid #f0f2f5;
    font-size: 27rpx;
  }

  .row:last-child {
    border-bottom: none;
  }

  .row__no {
    flex: 0 0 90rpx;
    color: #909399;
  }

  .row__answer {
    flex: 1;
    color: #303133;
  }

  .row__flag {
    flex: 0 0 60rpx;
    text-align: center;
    font-size: 24rpx;
  }

  .row__flag--ok {
    color: #2e9e5b;
  }

  .row__flag--bad {
    color: #d9534f;
  }

  .row__score {
    flex: 0 0 80rpx;
    text-align: right;
    color: #303133;
  }

  .tip {
    text-align: center;
    color: #909399;
    font-size: 26rpx;
    padding: 60rpx 20rpx;
    line-height: 1.6;
  }
</style>
