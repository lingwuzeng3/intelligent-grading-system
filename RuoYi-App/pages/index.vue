<template>
  <view class="workbench">
    <view class="hero">
      <view class="hero__top">
        <view class="hero__brand">
          <image class="hero__logo" src="/static/logo.png" mode="aspectFill"></image>
          <view class="hero__name">
            <view class="hero__title">{{ displayName }}</view>
            <view class="hero__sub">{{ teacherInfo }}</view>
          </view>
        </view>
        <button class="hero__notice" @click="goNotice">
          <uni-icons type="notification-filled" size="21" color="inherit"></uni-icons>
          <view v-if="noticeCount" class="hero__badge">{{ noticeCount > 99 ? '99+' : noticeCount }}</view>
        </button>
      </view>
      <view class="hero__greeting">{{ greeting }}</view>
    </view>

    <view class="kpi-grid">
      <view v-for="item in kpis" :key="item.key" class="kpi-card" :class="'kpi-card--' + item.tone" @click="goKpi(item)">
        <view class="kpi-card__value">{{ item.value }}</view>
        <view class="kpi-card__label">{{ item.label }}</view>
      </view>
    </view>

    <view class="panel">
      <view class="panel__head">
        <view class="panel__title">快捷入口</view>
      </view>
      <view class="quick-grid">
        <view v-for="item in quickEntries" :key="item.key" class="quick-item" @click="goQuick(item)">
          <view class="quick-item__icon" :class="'quick-item__icon--' + item.tone">
            <uni-icons :type="item.icon" size="21" color="inherit"></uni-icons>
          </view>
          <view class="quick-item__text">{{ item.title }}</view>
        </view>
      </view>
    </view>

    <view class="panel">
      <view class="panel__head">
        <view class="panel__title">待处理阅卷</view>
        <view class="panel__more" @click="goTask">全部</view>
      </view>
      <view v-if="tasks.length" class="task-list">
        <view v-for="task in tasks" :key="task.id" class="task-item" @click="openTask(task)">
          <view class="task-item__main">
            <view class="task-item__title">{{ task.examName }}</view>
            <view class="task-item__meta">{{ task.className }} · {{ task.courseName }}<text v-if="task.groupName"> · {{ task.groupName }}</text></view>
          </view>
          <view class="task-item__right">
            <view class="task-item__count">{{ task.done }}/{{ task.total }}</view>
            <view class="task-item__progress">
              <view class="task-item__progress-bar" :style="{ width: percent(task) + '%' }"></view>
            </view>
          </view>
        </view>
      </view>
      <view v-else class="empty">暂无待阅卷任务</view>
    </view>

    <view class="panel">
      <view class="panel__head">
        <view class="panel__title">最近动态</view>
      </view>
      <view v-if="notices.length" class="notice-list">
        <view v-for="item in notices" :key="item.id" class="notice-item" @click="goNotice">
          <view class="notice-item__dot" :class="'notice-item__dot--' + item.tone"></view>
          <view class="notice-item__body">
            <view class="notice-item__title">{{ item.title }}</view>
            <view class="notice-item__desc">{{ item.desc }}</view>
          </view>
          <view class="notice-item__time">{{ item.time }}</view>
        </view>
      </view>
      <view v-else class="empty">暂无动态</view>
    </view>
  </view>
</template>

<script>
import { getTeacherHome } from '@/api/grading'

// M0 兜底数据：后端 /grading/app/home 未就绪时保证页面可演示
const FALLBACK_HOME = {
  pendingRecognize: 0,
  recognizeFailed: 0,
  unmatched: 0,
  pendingReview: 0,
  pendingRecheck: 0,
  pendingArbitrate: 0,
  classCount: 0,
  unreadNotice: 0,
  tasks: [],
  notices: []
}

export default {
  data() {
    return {
      loaded: false,
      homeData: { ...FALLBACK_HOME },
      localReadIds: [],
      localDeletedIds: [],
      quickEntries: [
        { key: 'task', title: '待阅任务', icon: 'compose', path: '/pages/review/task', tab: true, tone: 'primary' },
        { key: 'scan', title: '拍照上传', icon: 'camera-filled', path: '/pages/scan/upload', tone: 'success' },
        { key: 'failed', title: '识别核对', icon: 'search', path: '/pages/scan/result', tone: 'warning' },
        { key: 'recheck', title: '复核仲裁', icon: 'flag', path: '/pages/review/recheck', tone: 'info' },
        { key: 'analysis', title: '成绩分析', icon: 'bars', path: '/pages/score/analysis', tone: 'danger' }
      ]
    }
  },
  computed: {
    displayName() {
      return this.$store.state.user.name || '教师'
    },
    teacherInfo() {
      const home = this.homeData || {}
      if (home.schoolName || home.subjectName) {
        return [home.schoolName, home.subjectName].filter(Boolean).join(' · ')
      }
      return '教师端'
    },
    greeting() {
      const hour = new Date().getHours()
      if (hour < 6) return '夜深了，注意休息'
      if (hour < 12) return '上午好，今天也要加油'
      if (hour < 18) return '下午好，阅卷辛苦了'
      return '晚上好，记得休息'
    },
    noticeCount() {
      const notices = (this.homeData && this.homeData.notices) || []
      return notices.filter(item => {
        const id = String(item.id || '')
        if (this.localDeletedIds.indexOf(id) > -1) return false
        if (item.read) return false
        return this.localReadIds.indexOf(id) === -1
      }).length
    },
    tasks() {
      return (this.homeData && this.homeData.tasks) || []
    },
    notices() {
      return (this.homeData && this.homeData.notices) || []
    },
    kpis() {
      const home = this.homeData || {}
      return [
        { key: 'recognize', label: '待识别', value: home.pendingRecognize || 0, path: '/pages/review/task', tab: true, tone: 'primary' },
        { key: 'failed', label: '识别失败', value: home.recognizeFailed || 0, path: '/pages/scan/result?status=abnormal', tone: 'danger' },
        { key: 'unmatched', label: '未匹配', value: home.unmatched || 0, path: '/pages/scan/result?status=unmatched', tone: 'warning' },
        { key: 'review', label: '待评任务', value: home.pendingReview || 0, path: '/pages/review/task', tab: true, tone: 'success' },
        { key: 'confirm', label: '待确认', value: home.pendingRecheck || 0, path: '/pages/review/subjective', tone: 'info' },
        { key: 'arbitrate', label: '待仲裁', value: home.pendingArbitrate || 0, path: '/pages/review/recheck', tone: 'danger' }
      ]
    }
  },
  onShow() {
    this.syncLocalNoticeState()
    this.load()
  },
  onTabItemTap() {
    uni.pageScrollTo({ scrollTop: 0, duration: 0 })
  },
  onPullDownRefresh() {
    this.load(() => uni.stopPullDownRefresh())
  },
  methods: {
    /** 同步消息页保存的本地已读/已删状态，用于角标只显示未读数 */
    syncLocalNoticeState() {
      try {
        const read = uni.getStorageSync('notice_read_ids')
        this.localReadIds = read ? JSON.parse(read).map(String) : []
        const deleted = uni.getStorageSync('notice_deleted_ids')
        this.localDeletedIds = deleted ? JSON.parse(deleted).map(String) : []
      } catch (e) {
        this.localReadIds = []
        this.localDeletedIds = []
      }
    },
    load(done) {
      getTeacherHome()
        .then(res => {
          const data = (res && res.data) || {}
          this.homeData = Object.assign({}, FALLBACK_HOME, data)
          this.loaded = true
        })
        .catch(() => {
          // 接口未就绪/网络异常：保持兜底数据，页面不阻塞
          this.loaded = true
        })
        .finally(() => {
          if (typeof done === 'function') done()
        })
    },
    percent(task) {
      const total = Number(task.total) || 0
      const done = Number(task.done) || 0
      if (!total) return 0
      return Math.min(100, Math.round((done / total) * 100))
    },
    goNotice() {
      this.$tab.switchTab('/pages/notice/index')
    },
    goTask() {
      this.$tab.switchTab('/pages/review/task')
    },
    goKpi(item) {
      if (!item || !item.path) return
      if (item.tab) {
        this.$tab.switchTab(item.path)
      } else {
        this.$tab.navigateTo(item.path)
      }
    },
    goQuick(item) {
      if (!item || !item.path) return
      if (item.tab) {
        this.$tab.switchTab(item.path)
      } else {
        this.$tab.navigateTo(item.path)
      }
    },
    openTask(task) {
      // 工作台任务按考试科目聚合，没有答题卡ID，统一进入阅卷列表
      this.$tab.switchTab('/pages/review/task')
    }
  }
}
</script>

<style lang="scss" scoped>
page {
  background: #f4f6fa;
}

.workbench {
  min-height: 100vh;
  padding-bottom: 18px;
  background: #f4f6fa;
}

.hero {
  padding: calc(16px + env(safe-area-inset-top)) 16px 22px;
  background: linear-gradient(135deg, #12395b 0%, #1f6fb8 58%, #3aa894 120%);
  color: #ffffff;
  border-radius: 0 0 14px 14px;
}

.hero__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.hero__brand {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.hero__logo {
  width: 42px;
  height: 42px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.16);
  border: 1px solid rgba(255, 255, 255, 0.22);
}

.hero__name {
  min-width: 0;
}

.hero__title {
  font-size: 20px;
  line-height: 26px;
  font-weight: 700;
}

.hero__sub {
  margin-top: 2px;
  font-size: 12px;
  line-height: 17px;
  color: rgba(255, 255, 255, 0.78);
}

.hero__notice {
  position: relative;
  width: 38px;
  height: 38px;
  min-height: 38px;
  padding: 0;
  margin: 0;
  border: 1px solid rgba(255, 255, 255, 0.22);
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.12);
  color: #ffffff;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: visible;

  &::after {
    border: 0;
  }
}

.hero__badge {
  position: absolute;
  top: 0;
  right: 0;
  z-index: 3;
  min-width: 15px;
  height: 15px;
  padding: 0 3px;
  border-radius: 999px;
  background: #e05b4f;
  color: #ffffff;
  font-size: 9px;
  font-weight: 700;
  line-height: 15px;
  text-align: center;
  white-space: nowrap;
  overflow: visible;
}

.hero__greeting {
  margin-top: 14px;
  font-size: 13px;
  line-height: 19px;
  color: rgba(255, 255, 255, 0.86);
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
  margin: -12px 12px 0;
}

.kpi-card {
  position: relative;
  padding: 14px 8px 12px;
  border-radius: 12px;
  background: #ffffff;
  box-shadow: 0 4px 14px rgba(24, 60, 96, 0.08);
  text-align: center;
  overflow: hidden;

  &::before {
    content: '';
    position: absolute;
    left: 0;
    right: 0;
    top: 0;
    height: 3px;
  }

  &:active {
    opacity: 0.86;
  }
}

.kpi-card--primary::before {
  background: #1f6fb8;
}

.kpi-card--warning::before {
  background: #d9822b;
}

.kpi-card--success::before {
  background: #168d78;
}

.kpi-card--info::before {
  background: #5667c4;
}

.kpi-card--danger::before {
  background: #d45d57;
}

.kpi-card__value {
  font-size: 24px;
  line-height: 30px;
  font-weight: 700;
  color: #1d2b3d;
}

.kpi-card__label {
  margin-top: 4px;
  font-size: 12px;
  line-height: 17px;
  color: #6b7c90;
}

.panel {
  margin: 12px;
  padding: 14px;
  border-radius: 12px;
  background: #ffffff;
  box-shadow: 0 2px 10px rgba(24, 60, 96, 0.05);
}

.panel__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.panel__title {
  font-size: 15px;
  line-height: 21px;
  font-weight: 600;
  color: #1d2b3d;
}

.panel__more {
  font-size: 12px;
  color: #1f6fb8;
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
}

.quick-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 6px 0;

  &:active {
    opacity: 0.8;
  }
}

.quick-item__icon {
  width: 42px;
  height: 42px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.quick-item__icon--primary {
  background: #eaf3fc;
  color: #1f6fb8;
}

.quick-item__icon--warning {
  background: #fdf3e6;
  color: #d9822b;
}

.quick-item__icon--success {
  background: #e8f6f1;
  color: #168d78;
}

.quick-item__icon--info {
  background: #eef0fa;
  color: #5667c4;
}

.quick-item__icon--danger {
  background: #fdeceb;
  color: #d45d57;
}

.quick-item__text {
  font-size: 12px;
  line-height: 17px;
  color: #33445a;
}

.task-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.task-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 12px;
  border-radius: 10px;
  background: #f7f9fc;

  &:active {
    background: #eef3f9;
  }
}

.task-item__main {
  min-width: 0;
  flex: 1;
}

.task-item__title {
  font-size: 14px;
  line-height: 20px;
  font-weight: 600;
  color: #24324a;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.task-item__meta {
  margin-top: 3px;
  font-size: 11px;
  line-height: 16px;
  color: #7a8ca3;
}

.task-item__right {
  flex: 0 0 86px;
  text-align: right;
}

.task-item__count {
  font-size: 12px;
  line-height: 17px;
  color: #1f6fb8;
  font-weight: 600;
}

.task-item__progress {
  margin-top: 6px;
  height: 4px;
  border-radius: 4px;
  background: #dfe7f0;
  overflow: hidden;
}

.task-item__progress-bar {
  height: 100%;
  border-radius: 4px;
  background: linear-gradient(90deg, #1f6fb8, #3aa894);
}

.notice-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.notice-item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}

.notice-item__dot {
  flex: 0 0 auto;
  width: 8px;
  height: 8px;
  margin-top: 6px;
  border-radius: 50%;
}

.notice-item__dot--warning {
  background: #d9822b;
}

.notice-item__dot--danger {
  background: #e05b4f;
}

.notice-item__dot--primary {
  background: #1f6fb8;
}

.notice-item__body {
  flex: 1;
  min-width: 0;
}

.notice-item__title {
  font-size: 13px;
  line-height: 19px;
  font-weight: 600;
  color: #24324a;
}

.notice-item__desc {
  margin-top: 2px;
  font-size: 11px;
  line-height: 16px;
  color: #7a8ca3;
}

.notice-item__time {
  flex: 0 0 auto;
  font-size: 11px;
  line-height: 16px;
  color: #9aa9bb;
}

.empty {
  padding: 18px 0;
  text-align: center;
  font-size: 12px;
  color: #8a98aa;
}
</style>