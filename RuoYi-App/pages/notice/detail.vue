<template>
  <view class="detail-page">
    <app-state v-if="state !== 'ready'" :status="state" :text="stateText" @retry="load" />

    <template v-else>
      <view class="detail-card">
        <view class="detail-title">{{ detail.title }}</view>
        <view class="detail-meta">
          <text class="detail-tag">{{ detail.category === 'notice' ? '系统公告' : '任务通知' }}</text>
          <text class="detail-time">{{ detail.time }}</text>
        </view>
        <view class="detail-body">
          <rich-text v-if="detail.category === 'notice'" :nodes="detail.content"></rich-text>
          <text v-else class="detail-text">{{ detail.content }}</text>
        </view>
      </view>

      <view v-if="canDelete" class="detail-actions">
        <button class="del-btn" @click="remove">删除该通知</button>
      </view>
    </template>
  </view>
</template>

<script>
import { getNoticeDetail, deleteAppNotice } from '@/api/grading'

export default {
  data() {
    return {
      state: 'loading',
      stateText: '正在加载通知…',
      noticeId: '',
      detail: {
        title: '',
        time: '',
        content: '',
        category: 'notice'
      }
    }
  },
  computed: {
    isAdmin() {
      const roles = (this.$store.state.user && this.$store.state.user.roles) || []
      return roles.indexOf('admin') > -1
    },
    canDelete() {
      if (this.noticeId.indexOf('tasknotice-') === 0) return true
      return this.noticeId.indexOf('notice-') === 0 && this.isAdmin
    }
  },
  onLoad(options) {
    this.noticeId = (options && options.noticeId) || ''
    this.load()
  },
  methods: {
    load(done) {
      if (!this.noticeId) {
        this.state = 'empty'
        this.stateText = '通知不存在'
        if (typeof done === 'function') done()
        return
      }
      this.state = 'loading'
      this.stateText = '正在加载通知…'
      getNoticeDetail(this.noticeId)
        .then(res => {
          const data = (res && res.data) || {}
          this.detail = {
            title: data.title || '通知详情',
            time: data.time || '',
            content: data.content || '',
            category: data.category || 'notice'
          }
          this.state = 'ready'
        })
        .catch(() => {
          this.state = 'error'
          this.stateText = '通知加载失败，请稍后重试'
        })
        .finally(() => {
          if (typeof done === 'function') done()
        })
    },
    remove() {
      uni.showModal({
        title: '删除通知',
        content: '确定删除这条通知吗？',
        success: res => {
          if (!res.confirm) return
          deleteAppNotice(this.noticeId)
            .then(() => {
              this.hideLocal()
              uni.showToast({ title: '已删除', icon: 'none' })
              setTimeout(() => uni.navigateBack(), 600)
            })
            .catch(() => {
              uni.showToast({ title: '删除失败，请稍后重试', icon: 'none' })
            })
        }
      })
    },
    hideLocal() {
      let ids = []
      try {
        const cached = uni.getStorageSync('notice_deleted_ids')
        ids = cached ? JSON.parse(cached) : []
      } catch (e) {
        ids = []
      }
      if (ids.indexOf(this.noticeId) === -1) {
        ids.push(this.noticeId)
        uni.setStorageSync('notice_deleted_ids', JSON.stringify(ids))
      }
    }
  }
}
</script>

<style lang="scss" scoped>
page {
  background: #f4f6fa;
}

.detail-page {
  min-height: 100vh;
  padding: 12px 16px 24px;
  background: #f4f6fa;
  box-sizing: border-box;
}

.detail-card {
  padding: 16px;
  border-radius: 14px;
  background: #ffffff;
  box-shadow: 0 6px 18px rgba(31, 111, 184, 0.06);
}

.detail-title {
  font-size: 17px;
  font-weight: 700;
  line-height: 1.45;
  color: #1d2b3d;
}

.detail-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 8px;
  padding-bottom: 12px;
  border-bottom: 1px solid #eef2f7;
}

.detail-tag {
  padding: 2px 8px;
  border-radius: 999px;
  background: #eef5ff;
  font-size: 11px;
  color: #1f6fb8;
}

.detail-time {
  font-size: 11px;
  color: #8a98aa;
}

.detail-body {
  margin-top: 14px;
  font-size: 14px;
  line-height: 1.75;
  color: #33465c;
  word-break: break-all;
}

.detail-text {
  white-space: pre-wrap;
}

.detail-actions {
  margin-top: 18px;
}

.del-btn {
  height: 40px;
  border-radius: 999px;
  border: 1px solid #f0c4bf;
  background: #fff5f4;
  font-size: 14px;
  line-height: 40px;
  color: #d9534f;
}

.del-btn::after {
  border: 0;
}
</style>
