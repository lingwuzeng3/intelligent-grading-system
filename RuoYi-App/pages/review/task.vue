<template>
  <view class="page">
    <view class="tabs">
      <view
        v-for="tab in tabs"
        :key="tab.value"
        class="tabs__item"
        :class="{ 'tabs__item--active': query.status === tab.value }"
        @click="switchTab(tab.value)"
      >{{ tab.label }}</view>
    </view>

    <view class="quick">
      <view class="quick__btn" @click="goSubjective">
        <uni-icons type="compose" size="16" color="#1f6fb8"></uni-icons>
        <text class="quick__text">主观题在线打分</text>
      </view>
      <view class="quick__btn quick__btn--warn" @click="goRecheck">
        <uni-icons type="flag" size="16" color="#d9822b"></uni-icons>
        <text class="quick__text quick__text--warn">复核与仲裁</text>
      </view>
      <view class="quick__btn quick__btn--danger" @click="goFailed">
        <uni-icons type="warning-filled" size="16" color="#d45d57"></uni-icons>
        <text class="quick__text quick__text--danger">异常卷</text>
      </view>
    </view>

    <view v-if="loading && !list.length" class="tip">加载中...</view>

    <view v-else-if="list.length" class="list">
      <view
        v-for="item in list"
        :key="item.taskId"
        class="card"
        @click="openGrade(item)"
      >
        <view class="card__head">
          <view class="card__title">{{ item.groupName || '未命名题组' }}</view>
          <view v-if="item.status === '1'" class="card__score">{{ formatScore(item.score) }} 分</view>
          <view v-else class="card__badge">待评</view>
        </view>
        <view class="card__row">
          <text class="card__label">匿名密号</text>
          <text class="card__value card__value--strong">{{ item.anonNo || '-' }}</text>
        </view>
        <view class="card__row">
          <text class="card__label">题组满分</text>
          <text class="card__value">{{ formatScore(item.fullScore) }} 分</text>
        </view>
        <view class="card__row">
          <text class="card__label">阅卷轮次</text>
          <text class="card__value">第 {{ item.reviewRound || 1 }} 轮</text>
        </view>
        <view class="card__foot" v-if="item.status !== '1'">
          <text class="card__hint">只显示本题组切割图</text>
          <view class="card__btn">去评阅</view>
        </view>
      </view>
      <view class="tip">{{ finished ? '没有更多了' : '上拉加载更多' }}</view>
    </view>

    <view v-else class="tip">暂无阅卷任务</view>
  </view>
</template>

<script>
  import { listReviewTasks } from '@/api/grading'

  // 每次启动只自动续评一次，避免从阅卷页返回列表时又被弹回去
  let autoResumed = false

  export default {
    data() {
      return {
        tabs: [
          { label: '待评', value: '0' },
          { label: '已完成', value: '1' }
        ],
        query: { pageNum: 1, pageSize: 15, status: '0' },
        list: [],
        total: 0,
        loading: false,
        finished: false
      }
    },
    onShow() {
      this.refresh()
      this.tryResume()
    },
    onPullDownRefresh() {
      this.refresh()
    },
    onReachBottom() {
      if (this.finished || this.loading) return
      this.query.pageNum += 1
      this.load()
    },
    methods: {
      /** 进入主观题在线打分 */
      goSubjective() {
        uni.navigateTo({ url: '/pages/review/subjective' })
      },
      /** 进入复核与仲裁 */
      goRecheck() {
        uni.navigateTo({ url: '/pages/review/recheck' })
      },
      /** 进入异常卷 / 识别失败处理 */
      goFailed() {
        uni.navigateTo({ url: '/pages/scan/result?status=abnormal' })
      },
      refresh() {
        this.query.pageNum = 1
        this.finished = false
        this.list = []
        this.load()
      },
      /** 上次没评完的任务，下次打开直接跳回阅卷页继续评 */
      tryResume() {
        if (autoResumed) return
        autoResumed = true
        const saved = uni.getStorageSync('review_last')
        if (!saved || !saved.taskId) return
        listReviewTasks({ pageNum: 1, pageSize: 200, status: '0' }).then(res => {
          const rows = res.rows || []
          const item = rows.find(row => String(row.taskId) === String(saved.taskId))
          if (!item) {
            // 该任务已完成或已不在待评队列，丢弃断点
            uni.removeStorageSync('review_last')
            return
          }
          if (this.query.status !== '0') {
            this.query.status = '0'
            this.refresh()
          }
          this.openGrade(item)
        }).catch(() => {})
      },
      load() {
        if (this.loading) return
        this.loading = true
        listReviewTasks(this.query).then(res => {
          const rows = res.rows || []
          this.total = Number(res.total || 0)
          const list = rows.map(row => Object.assign({}, row, {
            status: this.query.status
          }))
          this.list = this.query.pageNum === 1 ? list : this.list.concat(list)
          this.finished = this.list.length >= this.total
        }).finally(() => {
          this.loading = false
          uni.stopPullDownRefresh()
        })
      },
      switchTab(value) {
        this.query.status = value
        this.refresh()
      },
      openGrade(item) {
        const url = '/pages/review/grade?taskId=' + item.taskId +
          '&groupId=' + item.groupId +
          '&sheetId=' + item.sheetId +
          '&anonNo=' + encodeURIComponent(item.anonNo || '') +
          '&groupName=' + encodeURIComponent(item.groupName || '') +
          '&fullScore=' + (item.fullScore === null || item.fullScore === undefined ? '' : item.fullScore) +
          '&reviewRound=' + (item.reviewRound || 1) +
          '&score=' + (item.score === null || item.score === undefined ? '' : item.score) +
          '&readonly=' + (item.status === '1' ? '1' : '0')
        uni.navigateTo({ url: url })
      },
      formatScore(score) {
        return score === null || score === undefined || score === '' ? '-' : score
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

  .tabs {
    display: flex;
    background: #ffffff;
    border-radius: 16rpx;
    padding: 8rpx;
    margin-bottom: 20rpx;
  }

  .tabs__item {
    flex: 1;
    text-align: center;
    padding: 16rpx 0;
    font-size: 28rpx;
    color: #606266;
    border-radius: 12rpx;
  }

  .tabs__item--active {
    background: #1f6fb8;
    color: #ffffff;
  }

  .quick {
    display: flex;
    gap: 16rpx;
    margin-bottom: 20rpx;
  }

  .quick__btn {
    flex: 1;
    display: flex;
    align-items: center;
    justify-content: center;
    height: 76rpx;
    background: #eaf3fc;
    border-radius: 16rpx;
  }

  .quick__btn--warn {
    background: #fdf3e5;
  }

  .quick__btn--danger {
    background: #fdeceb;
  }

  .quick__text {
    margin-left: 10rpx;
    font-size: 27rpx;
    color: #1f6fb8;
    font-weight: 600;
  }

  .quick__text--warn {
    color: #d9822b;
  }

  .quick__text--danger {
    color: #d45d57;
  }

  .card {
    background: #ffffff;
    border-radius: 16rpx;
    padding: 24rpx;
    margin-bottom: 20rpx;
  }

  .card__head {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 12rpx;
  }

  .card__title {
    font-size: 32rpx;
    font-weight: 600;
    color: #303133;
  }

  .card__score {
    font-size: 30rpx;
    color: #1f6fb8;
    font-weight: 600;
  }

  .card__badge {
    padding: 4rpx 16rpx;
    border-radius: 999rpx;
    background: #eaf3fc;
    color: #1f6fb8;
    font-size: 24rpx;
  }

  .card__row {
    display: flex;
    justify-content: space-between;
    padding: 8rpx 0;
    font-size: 26rpx;
  }

  .card__label {
    color: #909399;
  }

  .card__value {
    color: #303133;
  }

  .card__value--strong {
    font-weight: 600;
    letter-spacing: 1rpx;
  }

  .card__foot {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-top: 16rpx;
    padding-top: 16rpx;
    border-top: 1rpx solid #f0f2f5;
  }

  .card__hint {
    font-size: 24rpx;
    color: #909399;
  }

  .card__btn {
    padding: 10rpx 28rpx;
    background: #1f6fb8;
    color: #ffffff;
    border-radius: 999rpx;
    font-size: 26rpx;
  }

  .tip {
    text-align: center;
    color: #909399;
    font-size: 26rpx;
    padding: 40rpx 0;
  }
</style>
