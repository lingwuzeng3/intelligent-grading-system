<template>
  <view class="page">
    <view class="head">
      <view class="head__title">{{ groupName || '阅卷任务' }}</view>
      <view class="head__meta">
        <text class="head__chip">匿名密号 {{ anonNo || '-' }}</text>
        <text class="head__chip">第 {{ reviewRound }} 轮</text>
        <text class="head__chip">满分 {{ fullScoreText }} 分</text>
      </view>
    </view>

    <view class="notice">仅显示本题组切割图，不提供整张答题卡</view>

    <view v-if="queue.length > 1" class="nav">
      <view class="nav__btn" :class="{ 'nav__btn--disabled': queueIndex <= 0 }" @click="prevTask">上一份</view>
      <view class="nav__info">{{ queueIndex + 1 }} / {{ queue.length }}</view>
      <view class="nav__btn" :class="{ 'nav__btn--disabled': queueIndex >= queue.length - 1 }" @click="nextTask">下一份</view>
    </view>

    <view v-if="loading" class="tip">题块加载中...</view>
    <view v-else-if="!blocks.length" class="empty">
      暂无本题切割图，请联系管理员在「答题卡扫描上传」中完成题块切割后再评阅
    </view>
    <view v-else class="blocks">
      <view class="block">
        <image
          class="block__image"
          :src="imageSrc(currentBlock.imageUrl)"
          mode="widthFix"
          @click="preview(currentIndex)"
        ></image>
        <view class="block__foot">
          <text class="block__no">第 {{ currentBlock.blockNo || currentIndex + 1 }} 题</text>
          <text class="block__score">{{ formatScore(currentBlock.fullScore) }} 分</text>
        </view>
      </view>
      <view v-if="blocks.length > 1" class="img-nav">
        <view class="img-nav__btn" :class="{ 'img-nav__btn--disabled': currentIndex <= 0 }" @click="prevImage">上一张</view>
        <view class="img-nav__info">{{ currentIndex + 1 }} / {{ blocks.length }}</view>
        <view class="img-nav__btn" :class="{ 'img-nav__btn--disabled': currentIndex >= blocks.length - 1 }" @click="nextImage">下一张</view>
      </view>
    </view>

    <view v-if="!readonly" class="score">
      <view class="score__title">评分</view>
      <view class="score__row">
        <input
          class="score__input"
          type="digit"
          v-model="scoreInput"
          placeholder="请输入分数"
          :disabled="!blocks.length"
        />
        <text class="score__full">/ {{ fullScoreText }} 分</text>
      </view>
      <view v-if="presets.length" class="quick">
        <view
          v-for="v in presets"
          :key="v"
          class="quick__item"
          :class="{ 'quick__item--active': String(scoreInput) === String(v) }"
          @click="pickScore(v)"
        >{{ v }}</view>
      </view>
    </view>

    <view v-if="readonly" class="notice notice--done">该任务已完成阅卷，得分 {{ formatScore(score) }} 分</view>

    <button
      v-if="!readonly"
      class="submit"
      :class="{ 'submit--disabled': !blocks.length }"
      :loading="submitting"
      :disabled="submitting"
      @click="submit"
    >提交并返回</button>
  </view>
</template>

<script>
  import config from '@/config'
  import { listReviewBlocks, submitReviewScore, listReviewTasks } from '@/api/grading'

  export default {
    data() {
      return {
        taskId: null,
        groupId: null,
        sheetId: null,
        anonNo: '',
        groupName: '',
        fullScore: '',
        reviewRound: 1,
        readonly: false,
        score: '',
        scoreInput: '',
        blocks: [],
        // 当前显示第几张切割图
        currentIndex: 0,
        // 上次未评完时恢复到的图片位置
        pendingResumeIndex: 0,
        loading: false,
        submitting: false,
        // 待阅卷队列，用于上一份/下一份切换
        queue: [],
        queueIndex: -1
      }
    },
    computed: {
      /** 题组未配置满分时，按本题块满分汇总，保证仍可正常打分 */
      effectiveFullScore() {
        const full = Number(this.fullScore)
        if (isFinite(full) && full > 0) return full
        const total = this.blocks.reduce((sum, block) => sum + (Number(block.fullScore) || 0), 0)
        return total > 0 ? total : 0
      },
      fullScoreText() {
        return this.effectiveFullScore > 0 ? this.effectiveFullScore : '-'
      },
      /** 当前显示的切割图 */
      currentBlock() {
        return this.blocks[this.currentIndex] || {}
      },
      /** 按满分生成快捷分值，0 到满分之间等距取点 */
      presets() {
        const full = this.effectiveFullScore
        if (!isFinite(full) || full <= 0) return []
        const step = full <= 10 ? 1 : (full <= 30 ? 2 : 5)
        const arr = []
        for (let v = 0; v <= full; v += step) {
          arr.push(v)
          if (arr.length >= 15) break
        }
        if (arr.length && arr[arr.length - 1] !== full) arr.push(full)
        return arr
      }
    },
    onLoad(options) {
      this.taskId = options.taskId
      this.groupId = options.groupId
      this.sheetId = options.sheetId
      this.anonNo = decodeURIComponent(options.anonNo || '')
      this.groupName = decodeURIComponent(options.groupName || '')
      this.fullScore = options.fullScore || ''
      this.reviewRound = options.reviewRound || 1
      this.readonly = options.readonly === '1'
      this.score = options.score || ''
      this.currentIndex = 0
      this.pendingResumeIndex = this.readResumeIndex()
      this.loadBlocks()
      this.loadQueue()
    },
    methods: {
      /** 加载待阅卷队列，支持和网页端一样上一份/下一份切换 */
      loadQueue() {
        listReviewTasks({ pageNum: 1, pageSize: 200, status: '0' }).then(res => {
          const rows = res.rows || []
          this.queue = rows
          this.queueIndex = rows.findIndex(row => String(row.taskId) === String(this.taskId))
        }).catch(() => {})
      },
      prevTask() {
        this.switchTask(this.queueIndex - 1)
      },
      nextTask() {
        this.switchTask(this.queueIndex + 1)
      },
      switchTask(index) {
        if (index < 0 || index >= this.queue.length || index === this.queueIndex) return
        this.applyTask(this.queue[index])
        this.queueIndex = index
      },
      /** 切换当前评阅的任务，重置打分状态并重新加载题块图 */
      applyTask(task) {
        this.taskId = task.taskId
        this.groupId = task.groupId
        this.sheetId = task.sheetId
        this.anonNo = task.anonNo || ''
        this.groupName = task.groupName || ''
        this.fullScore = task.fullScore === null || task.fullScore === undefined ? '' : task.fullScore
        this.reviewRound = task.reviewRound || 1
        this.score = task.score === null || task.score === undefined ? '' : task.score
        this.readonly = false
        this.scoreInput = ''
        this.blocks = []
        this.currentIndex = 0
        this.pendingResumeIndex = 0
        this.loadBlocks()
      },
      loadBlocks() {
        if (!this.taskId) return
        this.loading = true
        listReviewBlocks(this.taskId).then(res => {
          this.blocks = res.data || []
          const max = Math.max(this.blocks.length - 1, 0)
          this.currentIndex = Math.min(this.pendingResumeIndex, max)
          this.pendingResumeIndex = 0
          this.saveProgress()
        }).finally(() => {
          this.loading = false
        })
      },
      /** 读取上次未评完的图片位置（仅当仍是同一任务时恢复） */
      readResumeIndex() {
        const saved = uni.getStorageSync('review_last')
        if (!saved || !saved.taskId) return 0
        if (String(saved.taskId) !== String(this.taskId)) return 0
        const index = Number(saved.index)
        return isFinite(index) && index > 0 ? index : 0
      },
      /** 记录当前评阅进度，便于下次打开直接回到上次位置 */
      saveProgress() {
        if (!this.taskId || this.readonly) return
        uni.setStorageSync('review_last', {
          taskId: this.taskId,
          groupId: this.groupId,
          sheetId: this.sheetId,
          anonNo: this.anonNo,
          groupName: this.groupName,
          fullScore: this.fullScore,
          reviewRound: this.reviewRound,
          index: this.currentIndex
        })
      },
      prevImage() {
        this.switchImage(this.currentIndex - 1)
      },
      nextImage() {
        this.switchImage(this.currentIndex + 1)
      },
      switchImage(index) {
        if (index < 0 || index >= this.blocks.length || index === this.currentIndex) return
        this.currentIndex = index
        this.saveProgress()
      },
      imageSrc(url) {
        if (!url) return ''
        return /^https?:/i.test(url) ? url : config.baseUrl + url
      },
      preview(index) {
        const urls = this.blocks.map(block => this.imageSrc(block.imageUrl))
        uni.previewImage({ current: urls[index], urls: urls })
      },
      pickScore(value) {
        this.scoreInput = value
      },
      formatScore(value) {
        return value === null || value === undefined || value === '' ? '-' : value
      },
      submit() {
        if (this.submitting) return
        if (!this.blocks.length) {
          uni.showToast({ title: '暂无本题切割图，暂不能评阅', icon: 'none' })
          return
        }
        if (this.scoreInput === '' || this.scoreInput === null) {
          uni.showToast({ title: '请输入分数', icon: 'none' })
          return
        }
        const score = Number(this.scoreInput)
        const full = this.effectiveFullScore
        if (!isFinite(score) || score < 0) {
          uni.showToast({ title: '分数不能为负', icon: 'none' })
          return
        }
        if (full > 0 && score > full) {
          uni.showToast({ title: '不能超过满分 ' + full + ' 分', icon: 'none' })
          return
        }
        this.submitting = true
        submitReviewScore({ taskId: Number(this.taskId), score: score }).then(() => {
          // 已评完，清除断点记录，避免下次打开又跳回这一份
          uni.removeStorageSync('review_last')
          uni.showToast({ title: '提交成功', icon: 'success' })
          setTimeout(() => {
            uni.navigateBack()
          }, 600)
        }).finally(() => {
          this.submitting = false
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
    margin-bottom: 16rpx;
  }

  .head__title {
    font-size: 34rpx;
    font-weight: 600;
    color: #303133;
  }

  .head__meta {
    display: flex;
    flex-wrap: wrap;
    margin-top: 12rpx;
  }

  .head__chip {
    margin-right: 16rpx;
    padding: 4rpx 14rpx;
    border-radius: 999rpx;
    background: #eaf3fc;
    color: #1f6fb8;
    font-size: 24rpx;
  }

  .notice {
    margin-bottom: 16rpx;
    padding: 14rpx 20rpx;
    background: #fdf6e6;
    border-radius: 12rpx;
    color: #b07a1f;
    font-size: 24rpx;
  }

  .notice--done {
    background: #eaf7ee;
    color: #2f8f4e;
  }

  .nav {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 16rpx;
    padding: 12rpx 16rpx;
    background: #ffffff;
    border-radius: 16rpx;
  }

  .nav__btn {
    min-width: 140rpx;
    height: 64rpx;
    line-height: 64rpx;
    text-align: center;
    border-radius: 999rpx;
    background: #eaf3fc;
    color: #1f6fb8;
    font-size: 26rpx;
  }

  .nav__btn--disabled {
    background: #f2f4f7;
    color: #b7c0cb;
  }

  .nav__info {
    color: #606266;
    font-size: 26rpx;
    font-weight: 600;
  }

  .blocks {
    display: flex;
    flex-direction: column;
  }

  .block {
    background: #ffffff;
    border-radius: 16rpx;
    overflow: hidden;
    margin-bottom: 20rpx;
  }

  .block__image {
    width: 100%;
    display: block;
    background: #fafafa;
  }

  .block__foot {
    display: flex;
    justify-content: space-between;
    padding: 14rpx 20rpx;
    font-size: 24rpx;
  }

  .block__no {
    color: #606266;
  }

  .block__score {
    color: #1f6fb8;
    font-weight: 600;
  }

  .img-nav {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 12rpx 16rpx;
    background: #ffffff;
    border-radius: 16rpx;
  }

  .img-nav__btn {
    min-width: 140rpx;
    height: 64rpx;
    line-height: 64rpx;
    text-align: center;
    border-radius: 999rpx;
    background: #eaf3fc;
    color: #1f6fb8;
    font-size: 26rpx;
  }

  .img-nav__btn--disabled {
    background: #f2f4f7;
    color: #b7c0cb;
  }

  .img-nav__info {
    color: #606266;
    font-size: 26rpx;
    font-weight: 600;
  }

  .score {
    margin-top: 20rpx;
    background: #ffffff;
    border-radius: 16rpx;
    padding: 24rpx;
  }

  .score__title {
    font-size: 28rpx;
    font-weight: 600;
    color: #303133;
  }

  .score__row {
    display: flex;
    align-items: center;
    margin-top: 16rpx;
  }

  .score__input {
    flex: 1;
    height: 88rpx;
    padding: 0 20rpx;
    border: 1rpx solid #dcdfe6;
    border-radius: 12rpx;
    font-size: 40rpx;
    font-weight: 600;
    color: #303133;
    box-sizing: border-box;
  }

  .score__full {
    margin-left: 16rpx;
    color: #909399;
    font-size: 26rpx;
  }

  .quick {
    display: flex;
    flex-wrap: wrap;
    margin-top: 20rpx;
  }

  .quick__item {
    width: 96rpx;
    height: 64rpx;
    line-height: 64rpx;
    text-align: center;
    margin: 0 12rpx 12rpx 0;
    border: 1rpx solid #dcdfe6;
    border-radius: 12rpx;
    font-size: 26rpx;
    color: #303133;
    background: #fafcff;
  }

  .quick__item--active {
    background: #1f6fb8;
    border-color: #1f6fb8;
    color: #ffffff;
  }

  .submit {
    margin-top: 30rpx;
    background: #1f6fb8;
    color: #ffffff;
    border-radius: 44rpx;
    font-size: 30rpx;
    height: 88rpx;
    line-height: 88rpx;
  }

  .submit--disabled {
    background: #a9bbcb;
  }

  .empty,
  .tip {
    text-align: center;
    color: #909399;
    font-size: 26rpx;
    padding: 48rpx 24rpx;
    background: #ffffff;
    border-radius: 16rpx;
    line-height: 1.7;
  }
</style>
