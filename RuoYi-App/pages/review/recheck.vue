<template>
  <view class="page">
    <view class="tabs">
      <view
        class="tabs__item"
        :class="{ 'tabs__item--active': type === 'arbiter' }"
        @click="switchTab('arbiter')"
      >待仲裁</view>
      <view
        class="tabs__item"
        :class="{ 'tabs__item--active': type === 'diff' }"
        @click="switchTab('diff')"
      >分差超限</view>
      <view
        class="tabs__item"
        :class="{ 'tabs__item--active': type === 'ai' }"
        @click="switchTab('ai')"
      >AI 待复核</view>
    </view>

    <view v-if="loading && !list.length" class="tip">加载中...</view>

    <view v-else-if="list.length" class="list">
      <view v-for="item in list" :key="item.key" class="card">
        <block v-if="type === 'ai'">
          <view class="card__head">
            <view class="card__title">第 {{ item.questionNo || '-' }} 题</view>
            <view class="card__badge card__badge--info">AI 待复核</view>
          </view>
          <view class="card__row">
            <text class="card__label">学号</text>
            <text class="card__value">{{ item.studentNo || '-' }}</text>
          </view>
          <view class="card__row">
            <text class="card__label">AI 评分</text>
            <text class="card__value">{{ formatScore(item.aiScore) }}</text>
          </view>
          <view class="card__row" v-if="item.aiSuggest">
            <text class="card__label">AI 评语</text>
          </view>
          <view class="card__suggest" v-if="item.aiSuggest">{{ item.aiSuggest }}</view>
          <view class="card__ops">
            <button class="btn btn--primary" size="mini" @click="goSubjective">去打分</button>
          </view>
        </block>

        <block v-else>
          <view class="card__head">
            <view class="card__title">{{ item.anonNo || '匿名答题卡' }}</view>
            <view class="card__badge" :class="type === 'arbiter' ? 'card__badge--danger' : 'card__badge--warning'">
              {{ type === 'arbiter' ? '待仲裁' : '分差超限' }}
            </view>
          </view>

          <view class="card__row">
            <text class="card__label">题组</text>
            <text class="card__value">{{ item.groupName || '-' }}</text>
          </view>
          <view class="card__row">
            <text class="card__label">满分</text>
            <text class="card__value">{{ formatScore(item.fullScore) }}</text>
          </view>
          <view class="card__row">
            <text class="card__label">分差</text>
            <text class="card__value card__value--warn">{{ formatScore(item.scoreDiff) }}</text>
          </view>

          <view class="rounds">
            <view v-for="round in item.rounds" :key="round.round" class="rounds__item">
              <view class="rounds__score">{{ formatScore(round.score) }}</view>
              <view class="rounds__meta">{{ round.teacherName || ('第 ' + round.round + ' 轮') }}</view>
            </view>
          </view>

          <view class="card__ops">
            <button
              v-if="type === 'arbiter'"
              class="btn btn--primary"
              size="mini"
              @click="openArbiter(item)"
            >仲裁打分</button>
            <text v-else class="card__hint">请到「待仲裁」处理，或先在 PC 端为题组配置仲裁教师</text>
          </view>
        </block>
      </view>
      <view class="tip">{{ finished ? '没有更多了' : '上拉加载更多' }}</view>
    </view>

    <view v-else class="tip">{{ emptyText }}</view>

    <!-- 仲裁打分 -->
    <view v-if="sheetOpen" class="sheet-mask" @click="closeArbiter">
      <view class="sheet" @click.stop>
        <view class="sheet__head">
          <text class="sheet__title">仲裁打分</text>
          <text class="sheet__close" @click="closeArbiter">关闭</text>
        </view>
        <view class="sheet__row">
          <text class="sheet__label">密号</text>
          <text class="sheet__value">{{ current.anonNo || '匿名答题卡' }}</text>
        </view>
        <view class="sheet__row">
          <text class="sheet__label">题组</text>
          <text class="sheet__value">{{ current.groupName || '-' }}</text>
        </view>
        <view class="sheet__row">
          <text class="sheet__label">分差 / 满分</text>
          <text class="sheet__value">{{ formatScore(current.scoreDiff) }} / {{ formatScore(current.fullScore) }}</text>
        </view>
        <view class="sheet__field">
          <text class="sheet__label">仲裁分</text>
          <input class="sheet__input" type="digit" v-model="score" placeholder="请输入仲裁分" />
        </view>
        <view class="sheet__field">
          <text class="sheet__label">仲裁理由</text>
          <textarea class="sheet__textarea" v-model="reason" placeholder="请说明仲裁依据（必填）" maxlength="200"></textarea>
        </view>
        <button class="btn btn--submit" :loading="submitting" @click="submitArbiter">确认提交</button>
      </view>
    </view>
  </view>
</template>

<script>
  import { listRecheckTasks, arbitrateTask, listSubjective } from '@/api/grading'

  export default {
    data() {
      return {
        type: 'arbiter',
        query: { pageNum: 1, pageSize: 10 },
        list: [],
        total: 0,
        loading: false,
        finished: false,
        sheetOpen: false,
        current: {},
        score: '',
        reason: '',
        submitting: false
      }
    },
    computed: {
      emptyText() {
        if (this.type === 'ai') return '暂无待复核主观题'
        return this.type === 'arbiter' ? '暂无待仲裁任务' : '暂无分差超限任务'
      }
    },
    onShow() {
      this.refresh()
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
      switchTab(type) {
        if (this.type === type) return
        this.type = type
        this.refresh()
      },
      refresh() {
        this.query.pageNum = 1
        this.finished = false
        this.list = []
        this.load()
      },
      load() {
        if (this.loading) return
        this.loading = true
        const request = this.type === 'ai'
          ? listSubjective({ pageNum: this.query.pageNum, pageSize: this.query.pageSize, reviewStatus: '0' })
          : listRecheckTasks({ ...this.query, type: this.type })
        request.then(res => {
          const rows = (res.rows || []).map(row => ({
            ...row,
            key: this.type === 'ai' ? ('ai-' + row.subjectiveId) : (row.groupId + '-' + row.sheetId)
          }))
          this.total = Number(res.total || 0)
          this.list = this.query.pageNum === 1 ? rows : this.list.concat(rows)
          this.finished = this.list.length >= this.total
        }).finally(() => {
          this.loading = false
          uni.stopPullDownRefresh()
        })
      },
      goSubjective() {
        uni.navigateTo({ url: '/pages/review/subjective' })
      },
      openArbiter(item) {
        this.current = item
        this.score = ''
        this.reason = ''
        this.sheetOpen = true
      },
      closeArbiter() {
        this.sheetOpen = false
      },
      submitArbiter() {
        const value = Number(this.score)
        if (!this.score || isNaN(value)) {
          uni.showToast({ title: '请输入仲裁分', icon: 'none' })
          return
        }
        const fullScore = Number(this.current.fullScore)
        if (!isNaN(fullScore) && value > fullScore) {
          uni.showToast({ title: '仲裁分不能超过满分', icon: 'none' })
          return
        }
        if (!this.reason || !this.reason.trim()) {
          uni.showToast({ title: '请填写仲裁理由', icon: 'none' })
          return
        }
        this.submitting = true
        arbitrateTask({
          taskId: this.current.taskId,
          score: value,
          reason: this.reason.trim()
        }).then(res => {
          const data = (res && res.data) || {}
          this.sheetOpen = false
          uni.showToast({ title: data.message || '仲裁完成', icon: 'none' })
          this.refresh()
        }).catch(err => {
          const msg = typeof err === 'string' ? err : (err && err.msg) || '仲裁失败'
          uni.showToast({ title: msg, icon: 'none' })
        }).finally(() => {
          this.submitting = false
        })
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

  .card {
    background: #ffffff;
    border-radius: 16rpx;
    padding: 24rpx;
    margin-bottom: 20rpx;
  }

  .card__head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 12rpx;
  }

  .card__title {
    font-size: 30rpx;
    font-weight: 600;
    color: #303133;
  }

  .card__badge {
    font-size: 22rpx;
    padding: 4rpx 12rpx;
    border-radius: 20rpx;
  }

  .card__badge--danger {
    color: #d9534f;
    background: #fdecec;
  }

  .card__badge--warning {
    color: #d9822b;
    background: #fdf3e5;
  }

  .card__badge--info {
    color: #1f6fb8;
    background: #eaf3fc;
  }

  .card__suggest {
    margin-top: 6rpx;
    font-size: 24rpx;
    color: #606266;
    line-height: 1.6;
  }

  .card__row {
    display: flex;
    justify-content: space-between;
    padding: 6rpx 0;
    font-size: 26rpx;
  }

  .card__label {
    color: #909399;
  }

  .card__value {
    color: #303133;
  }

  .card__value--warn {
    color: #d9534f;
    font-weight: 600;
  }

  .rounds {
    display: flex;
    flex-wrap: wrap;
    margin-top: 14rpx;
  }

  .rounds__item {
    min-width: 120rpx;
    margin-right: 16rpx;
    padding: 12rpx 16rpx;
    background: #f5f8fc;
    border-radius: 12rpx;
    text-align: center;
  }

  .rounds__score {
    font-size: 30rpx;
    font-weight: 600;
    color: #1f6fb8;
  }

  .rounds__meta {
    margin-top: 4rpx;
    font-size: 22rpx;
    color: #909399;
  }

  .card__ops {
    margin-top: 18rpx;
  }

  .card__hint {
    font-size: 24rpx;
    color: #909399;
    line-height: 1.6;
  }

  .btn {
    margin: 0;
    font-size: 27rpx;
  }

  .btn--primary {
    background: #1f6fb8;
    color: #ffffff;
  }

  .btn--submit {
    margin-top: 28rpx;
    background: #168d78;
    color: #ffffff;
  }

  .sheet-mask {
    position: fixed;
    left: 0;
    right: 0;
    top: 0;
    bottom: 0;
    background: rgba(0, 0, 0, 0.45);
    display: flex;
    align-items: flex-end;
    z-index: 90;
  }

  .sheet {
    width: 100%;
    background: #ffffff;
    border-radius: 24rpx 24rpx 0 0;
    padding: 28rpx 28rpx calc(32rpx + env(safe-area-inset-bottom));
    box-sizing: border-box;
  }

  .sheet__head {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 20rpx;
  }

  .sheet__title {
    font-size: 32rpx;
    font-weight: 600;
    color: #303133;
  }

  .sheet__close {
    font-size: 26rpx;
    color: #909399;
  }

  .sheet__row {
    display: flex;
    justify-content: space-between;
    padding: 8rpx 0;
    font-size: 27rpx;
  }

  .sheet__label {
    color: #909399;
  }

  .sheet__value {
    color: #303133;
  }

  .sheet__field {
    margin-top: 18rpx;
  }

  .sheet__input {
    margin-top: 10rpx;
    height: 76rpx;
    padding: 0 20rpx;
    background: #f5f7fa;
    border-radius: 12rpx;
    font-size: 30rpx;
  }

  .sheet__textarea {
    margin-top: 10rpx;
    width: 100%;
    height: 150rpx;
    padding: 16rpx 20rpx;
    background: #f5f7fa;
    border-radius: 12rpx;
    font-size: 27rpx;
    box-sizing: border-box;
  }

  .tip {
    text-align: center;
    color: #909399;
    font-size: 26rpx;
    padding: 60rpx 20rpx;
    line-height: 1.6;
  }
</style>
