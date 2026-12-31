<template>
  <view class="page">
    <view class="head">
      <view class="head__row">
        <text class="head__label">答题卡</text>
        <text class="head__value">{{ sheet.anonNo || sheet.studentName || sheet.studentNo || '—' }}</text>
      </view>
      <view class="head__row">
        <text class="head__label">扫描状态</text>
        <text class="head__value" :class="{ 'head__value--danger': sheet.scanStatus === '2' }">{{ scanLabel(sheet.scanStatus) }}</text>
      </view>
      <view class="head__row" v-if="sheet.abnormalRemark">
        <text class="head__label">异常说明</text>
        <text class="head__value head__value--danger">{{ sheet.abnormalRemark }}</text>
      </view>
      <view class="head__row">
        <text class="head__label">识别题数</text>
        <text class="head__value">{{ list.length }}</text>
      </view>
      <view class="head__row">
        <text class="head__label">客观题得分</text>
        <text class="head__value">{{ objectiveScore }}</text>
      </view>
      <view class="head__actions">
        <button class="btn" size="mini" :loading="loading" @click="load">刷新</button>
        <button class="btn btn--primary" size="mini" :loading="recognizing" @click="handleRecognize">重新识别</button>
      </view>
    </view>

    <view v-if="loading" class="tip">加载中...</view>

    <view v-else-if="list.length" class="list">
      <view v-for="item in list" :key="item.detailId" class="item">
        <view class="item__head">
          <view class="item__no">第 {{ item.questionNo }} 题</view>
          <view class="item__flag" :class="item.isCorrect === '1' ? 'item__flag--ok' : 'item__flag--bad'">
            {{ item.isCorrect === '1' ? '正确' : '错误' }}
          </view>
        </view>
        <view class="item__row">
          <text class="item__label">学生答案</text>
          <text class="item__value">{{ item.answer || '（空）' }}</text>
        </view>
        <view class="item__row">
          <text class="item__label">本题得分</text>
          <text class="item__value">{{ item.score === null || item.score === undefined ? '-' : item.score }}</text>
        </view>
        <view class="item__row" v-if="item.confidence !== null && item.confidence !== undefined">
          <text class="item__label">识别置信度</text>
          <text class="item__value">{{ item.confidence }}</text>
        </view>
      </view>
    </view>

    <view v-else class="tip">暂无作答明细，请先执行识别</view>
  </view>
</template>

<script>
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
      objectiveScore() {
        const sum = this.list.reduce((total, item) => total + (Number(item.score) || 0), 0)
        return Math.round(sum * 100) / 100
      },
      scanLabel(status) {
        return { '0': '未扫描', '1': '已扫描', '2': '识别失败', '3': '识别中' }[String(status)] || '-'
      }
    },
    onLoad(options) {
      this.sheetId = options.sheetId
      this.load()
    },
    methods: {
      load() {
        if (!this.sheetId) return
        this.loading = true
        getSheet(this.sheetId).then(res => {
          const data = (res && res.data) || {}
          this.sheet = data.sheet || {}
          this.list = (data.details || []).sort((a, b) => Number(a.questionNo) - Number(b.questionNo))
        }).finally(() => {
          this.loading = false
        })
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

  .head {
    background: #ffffff;
    border-radius: 16rpx;
    padding: 24rpx;
    margin-bottom: 20rpx;
  }

  .head__row {
    display: flex;
    justify-content: space-between;
    padding: 8rpx 0;
    font-size: 28rpx;
  }

  .head__label {
    color: #909399;
  }

  .head__value {
    color: #303133;
    font-weight: 600;
  }

  .head__value--danger {
    color: #d9534f;
    font-weight: 400;
  }

  .head__actions {
    display: flex;
    gap: 20rpx;
    margin-top: 16rpx;
  }

  .btn {
    flex: 1;
    margin: 0;
  }

  .btn--primary {
    background: #1f6fb8;
    color: #ffffff;
  }

  .item {
    background: #ffffff;
    border-radius: 16rpx;
    padding: 24rpx;
    margin-bottom: 16rpx;
  }

  .item__head {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 12rpx;
  }

  .item__no {
    font-size: 30rpx;
    font-weight: 600;
    color: #303133;
  }

  .item__flag {
    font-size: 24rpx;
    padding: 4rpx 16rpx;
    border-radius: 20rpx;
  }

  .item__flag--ok {
    color: #2e9e5b;
    background: #e8f7ee;
  }

  .item__flag--bad {
    color: #d9534f;
    background: #fdeaea;
  }

  .item__row {
    display: flex;
    justify-content: space-between;
    padding: 6rpx 0;
    font-size: 26rpx;
  }

  .item__label {
    color: #909399;
  }

  .item__value {
    color: #303133;
  }

  .tip {
    text-align: center;
    color: #909399;
    font-size: 26rpx;
    padding: 40rpx 0;
  }
</style>
