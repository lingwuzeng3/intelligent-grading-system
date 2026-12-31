<template>
  <view class="notice-page">
    <view class="summary">
      <view class="summary__left">
        <view class="summary__title">消息</view>
        <view class="summary__desc">{{ summaryText }}</view>
      </view>
      <view v-if="unreadCount" class="summary__action" @click="readAll">全部已读</view>
    </view>

    <view class="chips">
      <view
        v-for="item in categories"
        :key="item.value"
        class="chip"
        :class="{ 'chip--active': category === item.value }"
        @click="switchCategory(item.value)"
      >{{ item.label }}</view>
    </view>

    <app-state v-if="state !== 'ready'" :status="state" :text="stateText" @retry="load" />

    <template v-else>
      <view v-if="!visibleItems.length">
        <app-state status="empty" text="暂无消息" desc="任务分配、识别异常、复核分歧会在这里提醒"></app-state>
      </view>

      <view
        v-for="item in visibleItems"
        :key="item.id"
        class="msg"
        :class="{ 'msg--read': item.read }"
        @click="openMessage(item)"
      >
        <view class="msg__icon" :class="'msg__icon--' + item.tone">
          <uni-icons :type="item.icon" size="17" color="inherit"></uni-icons>
        </view>
        <view class="msg__body">
          <view class="msg__head">
            <text class="msg__title">{{ item.title }}</text>
            <text class="msg__time">{{ item.time }}</text>
            <text v-if="canDelete(item)" class="msg__del" @click.stop="removeMessage(item)">删除</text>
          </view>
          <view class="msg__desc">{{ item.desc }}</view>
        </view>
        <view v-if="!item.read" class="msg__dot"></view>
      </view>
    </template>
  </view>
</template>

<script>
import { getTeacherHome, deleteAppNotice } from '@/api/grading'

// 消息数据全部来自后端 /grading/app/home（待办提醒 + 系统公告），已读状态存本地

export default {
  data() {
    return {
      state: 'loading',
      stateText: '正在加载消息…',
      category: '',
      messages: [],
      categories: [
        { label: '全部', value: '' },
        { label: '任务', value: 'task' },
        { label: '异常', value: 'abnormal' },
        { label: '复核', value: 'recheck' },
        { label: '公告', value: 'notice' }
      ]
    }
  },
  computed: {
    visibleItems() {
      if (!this.category) return this.messages
      return this.messages.filter(item => item.category === this.category)
    },
    unreadCount() {
      return this.messages.filter(item => !item.read).length
    },
    isAdmin() {
      const roles = (this.$store.state.user && this.$store.state.user.roles) || []
      return roles.indexOf('admin') > -1
    },
    summaryText() {
      if (!this.messages.length) return '暂无待处理消息'
      return this.unreadCount ? `${this.unreadCount} 条未读` : '全部已读'
    }
  },
  onShow() {
    this.load()
  },
  onPullDownRefresh() {
    this.load(() => uni.stopPullDownRefresh())
  },
  methods: {
    switchCategory(value) {
      this.category = value
    },
    load(done) {
      this.state = 'loading'
      this.stateText = '正在加载消息…'
      getTeacherHome()
        .then(res => {
          const notices = (res && res.data && res.data.notices) || []
          this.messages = this.applyRead(this.normalize(notices))
          this.state = 'ready'
        })
        .catch(() => {
          this.messages = []
          this.state = 'error'
          this.stateText = '消息加载失败，下拉可重试'
        })
        .finally(() => {
          if (typeof done === 'function') done()
        })
    },
    normalize(notices) {
      return notices.map((item, index) => ({
        id: item.id || index,
        category: item.category || 'notice',
        icon: item.icon || 'notification-filled',
        tone: item.tone || 'primary',
        read: !!item.read,
        title: item.title || '',
        desc: item.desc || '',
        time: item.time || '',
        path: item.path || '',
        tab: !!item.tab
      }))
    },
    /** 合并本地已读状态（后端每次返回 read=false） */
    applyRead(items) {
      let ids = []
      let deletedIds = []
      try {
        const cached = uni.getStorageSync('notice_read_ids')
        ids = cached ? JSON.parse(cached) : []
        const hidden = uni.getStorageSync('notice_deleted_ids')
        deletedIds = hidden ? JSON.parse(hidden) : []
      } catch (e) {
        ids = []
        deletedIds = []
      }
      return items
        .filter(item => deletedIds.indexOf(item.id) === -1)
        .map(item => ({ ...item, read: item.read || ids.indexOf(item.id) > -1 }))
    },
    /** 阅卷任务通知本人可删除；系统公告仅管理员可删除 */
    canDelete(item) {
      const id = String(item.id || '')
      if (id.indexOf('tasknotice-') === 0) return true
      return id.indexOf('notice-') === 0 && this.isAdmin
    },
    removeMessage(item) {
      if (!this.canDelete(item)) return
      uni.showModal({
        title: '删除通知',
        content: '确定删除这条通知吗？',
        success: res => {
          if (!res.confirm) return
          const id = String(item.id)
          const finish = () => {
            this.messages = this.messages.filter(m => String(m.id) !== id)
            this.hideLocal(id)
            this.$modal.showToast('已删除')
          }
          deleteAppNotice(id)
            .then(finish)
            .catch(() => this.$modal.showToast('删除失败，请稍后重试'))
        }
      })
    },
    hideLocal(id) {
      let ids = []
      try {
        const cached = uni.getStorageSync('notice_deleted_ids')
        ids = cached ? JSON.parse(cached) : []
      } catch (e) {
        ids = []
      }
      if (ids.indexOf(id) === -1) {
        ids.push(id)
        uni.setStorageSync('notice_deleted_ids', JSON.stringify(ids))
      }
    },
    persistRead() {
      const ids = this.messages.filter(item => item.read).map(item => item.id)
      uni.setStorageSync('notice_read_ids', JSON.stringify(ids))
    },
    openMessage(item) {
      if (!item.read) {
        item.read = true
        this.persistRead()
      }
      if (!item.path) return
      if (item.tab) {
        this.$tab.switchTab(item.path)
      } else {
        this.$tab.navigateTo(item.path)
      }
    },
    readAll() {
      this.messages.forEach(item => {
        item.read = true
      })
      this.persistRead()
      this.$modal.showToast('已全部标记为已读')
    }
  }
}
</script>

<style lang="scss" scoped>
page {
  background: #f4f6fa;
}

.notice-page {
  min-height: 100vh;
  padding-bottom: 16px;
  background: #f4f6fa;
}

.summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px;
  background: #ffffff;
}

.summary__title {
  font-size: 17px;
  font-weight: 700;
  color: #1d2b3d;
}

.summary__desc {
  margin-top: 2px;
  font-size: 11px;
  color: #8a98aa;
}

.summary__action {
  font-size: 12px;
  color: #1f6fb8;
}

.chips {
  display: flex;
  gap: 6px;
  padding: 8px 12px;
  background: #ffffff;
  border-top: 1px solid #f1f5f9;
}

.chip {
  padding: 4px 12px;
  border-radius: 999px;
  font-size: 12px;
  color: #5a6b80;
  background: #f2f5f9;
}

.chip--active {
  color: #ffffff;
  background: #1f6fb8;
}

.msg {
  position: relative;
  display: flex;
  gap: 10px;
  margin: 10px 12px 0;
  padding: 12px;
  border-radius: 12px;
  background: #ffffff;
  box-shadow: 0 2px 10px rgba(24, 60, 96, 0.05);

  &:active {
    background: #f7fafe;
  }
}

.msg--read {
  opacity: 0.72;
}

.msg__icon {
  flex: 0 0 34px;
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.msg__icon--primary {
  color: #1f6fb8;
  background: #eaf3fc;
}

.msg__icon--warning {
  color: #d9822b;
  background: #fdf3e6;
}

.msg__icon--danger {
  color: #d45d57;
  background: #fdeceb;
}

.msg__icon--info {
  color: #5667c4;
  background: #eef0fa;
}

.msg__body {
  flex: 1;
  min-width: 0;
}

.msg__head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 8px;
}

.msg__title {
  flex: 1;
  min-width: 0;
  font-size: 13px;
  font-weight: 600;
  color: #24324a;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.msg__time {
  flex: 0 0 auto;
  font-size: 10px;
  color: #a8b4c3;
}

.msg__del {
  flex: 0 0 auto;
  padding: 2px 0 2px 6px;
  font-size: 11px;
  color: #d9534f;
}

.msg__desc {
  margin-top: 4px;
  font-size: 11px;
  line-height: 17px;
  color: #7a8ca3;
}

.msg__dot {
  position: absolute;
  right: 10px;
  bottom: 10px;
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #e05b4f;
}
</style>