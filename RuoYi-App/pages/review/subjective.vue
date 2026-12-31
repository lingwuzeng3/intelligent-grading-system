<template>
  <view class="page">
    <view class="tabs">
      <view
        class="tabs__item"
        :class="{ 'tabs__item--active': query.reviewStatus === '0' }"
        @click="switchTab('0')"
      >待复核</view>
      <view
        class="tabs__item"
        :class="{ 'tabs__item--active': query.reviewStatus === '' }"
        @click="switchTab('')"
      >全部</view>
    </view>

    <view v-if="loading && !list.length" class="tip">加载中...</view>

    <view v-else-if="list.length" class="list">
      <view v-for="item in list" :key="item.subjectiveId" class="card">
        <view class="card__head">
          <view class="card__title">第 {{ item.questionNo || '-' }} 题</view>
          <view class="card__status" :class="{ 'card__status--done': item.reviewStatus === '1' }">
            {{ item.reviewStatus === '1' ? '已复核' : '待复核' }}
          </view>
        </view>

        <view class="card__meta">学号 {{ item.studentNo || '-' }}</view>

        <view class="card__ai">
          <text class="card__ai-score">AI 建议 {{ formatScore(item.aiScore) }} 分</text>
          <text class="card__ai-suggest">{{ suggestText(item.aiSuggest) }}</text>
        </view>

        <view class="card__ops">
          <input
            class="card__input"
            type="digit"
            v-model="item._score"
            placeholder="输入最终分"
            placeholder-class="card__input-ph"
          />
          <button class="btn btn--ai" size="mini" :loading="item._aiLoading" @click="runAi(item)">AI评阅</button>
          <button class="btn btn--save" size="mini" :loading="item._saving" @click="save(item)">提交</button>
        </view>
      </view>
      <view class="tip">{{ finished ? '没有更多了' : '上拉加载更多' }}</view>
    </view>

    <view v-else class="tip">暂无主观题记录</view>
  </view>
</template>

<script>
  import { listSubjective, updateSubjective, aiScoreSubjective } from '@/api/grading'

  export default {
    data() {
      return {
        query: { pageNum: 1, pageSize: 10, reviewStatus: '0' },
        list: [],
        total: 0,
        loading: false,
        finished: false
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
      switchTab(value) {
        if (this.query.reviewStatus === value) return
        this.query.reviewStatus = value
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
        const params = { ...this.query }
        if (!params.reviewStatus) delete params.reviewStatus
        listSubjective(params).then(res => {
          const rows = (res.rows || []).map(row => ({
            ...row,
            _score: row.teacherScore === null || row.teacherScore === undefined ? '' : String(row.teacherScore),
            _saving: false,
            _aiLoading: false
          }))
          this.total = Number(res.total || 0)
          this.list = this.query.pageNum === 1 ? rows : this.list.concat(rows)
          this.finished = this.list.length >= this.total
        }).finally(() => {
          this.loading = false
          uni.stopPullDownRefresh()
        })
      },
      /** 从 [学生作答] ... [AI评语] 结构中只取评语部分展示 */
      suggestText(suggest) {
        if (!suggest) return '暂无 AI 评语'
        const idx = suggest.indexOf('[AI评语]')
        const text = idx >= 0 ? suggest.substring(idx + 6) : suggest
        return text.trim().substring(0, 80)
      },
      runAi(item) {
        item._aiLoading = true
        aiScoreSubjective(item.subjectiveId).then(res => {
          const data = res.data || {}
          item.aiScore = data.aiScore
          item.aiSuggest = data.aiSuggest
          item.reviewStatus = '0'
          uni.showToast({ title: 'AI 评分 ' + data.aiScore, icon: 'none' })
        }).catch(err => {
          const msg = typeof err === 'string' ? err : (err && err.msg) || 'AI 评阅失败'
          uni.showToast({ title: msg, icon: 'none' })
        }).finally(() => {
          item._aiLoading = false
        })
      },
      save(item) {
        const score = Number(item._score)
        if (item._score === '' || isNaN(score)) {
          uni.showToast({ title: '请输入分数', icon: 'none' })
          return
        }
        item._saving = true
        updateSubjective({
          subjectiveId: item.subjectiveId,
          teacherScore: score,
          finalScore: score,
          reviewStatus: '1',
          reviewerId: this.$store.state.user.id || undefined
        }).then(() => {
          item.teacherScore = score
          item.finalScore = score
          item.reviewStatus = '1'
          uni.showToast({ title: '已提交', icon: 'success' })
          if (this.query.reviewStatus === '0') {
            this.list = this.list.filter(o => o.subjectiveId !== item.subjectiveId)
            this.total = Math.max(0, this.total - 1)
          }
        }).finally(() => {
          item._saving = false
        })
      },
      formatScore(value) {
        return value === null || value === undefined || value === '' ? '-' : value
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
    padding: 18rpx 0;
    font-size: 28rpx;
    color: #606266;
    border-radius: 12rpx;
  }

  .tabs__item--active {
    background: #eaf3fc;
    color: #1f6fb8;
    font-weight: 600;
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
  }

  .card__title {
    font-size: 30rpx;
    font-weight: 600;
    color: #303133;
  }

  .card__status {
    font-size: 22rpx;
    color: #e6a23c;
    background: #fdf6ec;
    padding: 4rpx 14rpx;
    border-radius: 20rpx;
  }

  .card__status--done {
    color: #67c23a;
    background: #f0f9eb;
  }

  .card__meta {
    margin-top: 10rpx;
    font-size: 24rpx;
    color: #909399;
  }

  .card__ai {
    margin-top: 16rpx;
    padding: 16rpx;
    background: #f7f9fc;
    border-radius: 12rpx;
  }

  .card__ai-score {
    font-size: 26rpx;
    color: #1f6fb8;
    font-weight: 600;
  }

  .card__ai-suggest {
    display: block;
    margin-top: 8rpx;
    font-size: 24rpx;
    color: #606266;
    line-height: 1.5;
  }

  .card__ops {
    display: flex;
    align-items: center;
    margin-top: 20rpx;
  }

  .card__input {
    flex: 1;
    height: 68rpx;
    line-height: 68rpx;
    padding: 0 20rpx;
    background: #f5f7fa;
    border-radius: 12rpx;
    font-size: 28rpx;
  }

  .card__input-ph {
    color: #c0c4cc;
    font-size: 26rpx;
  }

  .btn {
    margin-left: 16rpx;
    font-size: 24rpx;
  }

  .btn--ai {
    background: #eaf3fc;
    color: #1f6fb8;
  }

  .btn--save {
    background: #1f6fb8;
    color: #ffffff;
  }

  .tip {
    text-align: center;
    color: #909399;
    font-size: 26rpx;
    padding: 40rpx 0;
  }
</style>
