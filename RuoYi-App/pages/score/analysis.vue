<template>
  <view class="page">
    <view class="panel">
      <picker mode="selector" :range="courseNames" :value="courseIndex + 1" @change="onCourseChange">
        <view class="picker">{{ courseIndex >= 0 ? courseNames[courseIndex + 1] : '全部考试科目' }}</view>
      </picker>
    </view>

    <view class="stats">
      <view class="stats__item">
        <view class="stats__num">{{ detail.total || 0 }}</view>
        <view class="stats__label">学生数</view>
      </view>
      <view class="stats__item">
        <view class="stats__num">{{ detail.avgScore === undefined ? '-' : detail.avgScore }}</view>
        <view class="stats__label">平均分</view>
      </view>
      <view class="stats__item">
        <view class="stats__num">{{ detail.maxScore === undefined ? '-' : detail.maxScore }}</view>
        <view class="stats__label">最高分</view>
      </view>
      <view class="stats__item">
        <view class="stats__num">{{ passRateText }}</view>
        <view class="stats__label">及格率</view>
      </view>
    </view>

    <view v-if="buckets.length" class="levels">
      <view v-for="item in buckets" :key="item.level" class="levels__item">
        <view class="levels__name">{{ item.level }}</view>
        <view class="levels__count">{{ item.count }} 人</view>
        <view class="levels__rate">{{ rateText(item.rate) }}</view>
      </view>
    </view>

    <view v-if="loading && !ranking.length" class="tip">加载中...</view>

    <view v-else-if="ranking.length" class="list">
      <view v-for="item in ranking" :key="item.scoreId" class="row">
        <view class="row__main">
          <view class="row__title">{{ item.studentName || ('学号 ' + (item.studentNo || item.studentId)) }}</view>
          <view class="row__desc">{{ item.studentNo ? item.studentNo + ' · ' : '' }}{{ item.className || '未分班' }}</view>
        </view>
        <view class="row__right">
          <view class="row__score">{{ formatScore(item.totalScore) }}</view>
          <view class="row__rank">第 {{ item.rank }} 名 · {{ item.level || '-' }}</view>
        </view>
      </view>
      <view class="tip">共 {{ ranking.length }} 条（最多展示前 50 名）</view>
    </view>

    <view v-else class="tip">暂无成绩数据</view>
  </view>
</template>

<script>
  import { getAnalysisDetail, listAnalysisClasses } from '@/api/grading'

  export default {
    data() {
      return {
        courses: [],
        courseIndex: -1,
        detail: {},
        buckets: [],
        ranking: [],
        loading: false
      }
    },
    computed: {
      courseNames() {
        return ['全部考试科目'].concat(
          this.courses.map(item => item.examCourseName || ('考试科目 ' + item.examCourseId))
        )
      },
      passRateText() {
        return this.rateText(this.detail.passRate)
      }
    },
    onShow() {
      if (!this.courses.length) this.loadCourses()
      this.refresh()
    },
    onPullDownRefresh() {
      this.refresh()
    },
    methods: {
      loadCourses() {
        listAnalysisClasses().then(res => {
          const data = res.data || {}
          this.courses = data.examCourses || []
        })
      },
      onCourseChange(e) {
        this.courseIndex = Number(e.detail.value) - 1
        this.refresh()
      },
      refresh() {
        this.load()
      },
      load() {
        if (this.loading) return
        this.loading = true
        const params = {}
        if (this.courseIndex >= 0 && this.courses[this.courseIndex]) {
          params.examCourseId = this.courses[this.courseIndex].examCourseId
        }
        getAnalysisDetail(params).then(res => {
          const data = res.data || {}
          this.detail = data
          this.buckets = data.buckets || []
          this.ranking = data.ranking || []
        }).finally(() => {
          this.loading = false
          uni.stopPullDownRefresh()
        })
      },
      /** 后端返回 0~1 小数，展示为百分比 */
      rateText(rate) {
        if (rate === null || rate === undefined || rate === '') return '-'
        return Math.round(Number(rate) * 1000) / 10 + '%'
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

  .panel {
    background: #ffffff;
    border-radius: 16rpx;
    padding: 20rpx;
    margin-bottom: 20rpx;
  }

  .picker {
    height: 72rpx;
    line-height: 72rpx;
    padding: 0 20rpx;
    background: #f5f7fa;
    border-radius: 12rpx;
    font-size: 28rpx;
    color: #303133;
  }

  .stats {
    display: flex;
    background: #ffffff;
    border-radius: 16rpx;
    padding: 28rpx 0;
    margin-bottom: 20rpx;
  }

  .stats__item {
    flex: 1;
    text-align: center;
  }

  .stats__num {
    font-size: 36rpx;
    font-weight: 600;
    color: #1f6fb8;
  }

  .stats__label {
    margin-top: 6rpx;
    font-size: 24rpx;
    color: #909399;
  }

  .levels {
    display: flex;
    background: #ffffff;
    border-radius: 16rpx;
    padding: 24rpx 12rpx;
    margin-bottom: 20rpx;
  }

  .levels__item {
    flex: 1;
    text-align: center;
  }

  .levels__name {
    font-size: 28rpx;
    font-weight: 600;
    color: #303133;
  }

  .levels__count {
    margin-top: 6rpx;
    font-size: 26rpx;
    color: #1f6fb8;
  }

  .levels__rate {
    margin-top: 4rpx;
    font-size: 22rpx;
    color: #909399;
  }

  .list {
    background: #ffffff;
    border-radius: 16rpx;
    padding: 8rpx 24rpx;
  }

  .row {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 20rpx 0;
    border-bottom: 1rpx solid #f0f2f5;
  }

  .row:last-child {
    border-bottom: none;
  }

  .row__title {
    font-size: 28rpx;
    color: #303133;
  }

  .row__desc {
    margin-top: 6rpx;
    font-size: 24rpx;
    color: #909399;
  }

  .row__right {
    text-align: right;
  }

  .row__score {
    font-size: 32rpx;
    font-weight: 600;
    color: #1f6fb8;
  }

  .row__rank {
    margin-top: 4rpx;
    font-size: 22rpx;
    color: #909399;
  }

  .tip {
    text-align: center;
    color: #909399;
    font-size: 26rpx;
    padding: 40rpx 0;
  }
</style>
