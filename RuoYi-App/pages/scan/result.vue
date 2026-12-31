<template>
  <view class="page">
    <view class="panel">
      <view class="panel__label">考试科目</view>
      <picker mode="selector" :range="courseNames" :value="courseIndex" @change="onCourseChange">
        <view class="picker">{{ courseIndex >= 0 ? courseNames[courseIndex] : '全部科目' }}</view>
      </picker>
    </view>

    <view class="tabs">
      <view
        v-for="tab in tabs"
        :key="tab.value"
        class="tabs__item"
        :class="{ 'tabs__item--active': status === tab.value }"
        @click="switchTab(tab.value)"
      >{{ tab.label }}</view>
    </view>

    <view v-if="loading && !list.length" class="tip">加载中...</view>

    <view v-else-if="list.length" class="list">
      <view v-for="(item, index) in list" :key="item.sheetId" class="card">
        <view class="card__body">
          <image
            v-if="item.imageUrl"
            class="card__thumb"
            :src="imgUrl(item.imageUrl)"
            mode="aspectFill"
            @click="preview(item)"
          ></image>
          <view v-else class="card__thumb card__thumb--empty">
            <uni-icons type="image" size="22" color="#c0c4cc"></uni-icons>
          </view>

          <view class="card__info">
            <view class="card__head">
              <text class="card__title">答题卡 {{ index + 1 }}</text>
              <text class="card__badge" :class="'card__badge--' + badgeTone(item)">
                {{ badgeText(item) }}
              </text>
            </view>
            <view class="card__meta">扫描状态：{{ scanLabel(item.scanStatus) }}</view>
            <view class="card__meta" v-if="item.abnormalRemark">说明：{{ item.abnormalRemark }}</view>
            <view class="card__meta" v-if="item.scanTime">时间：{{ item.scanTime }}</view>
          </view>
        </view>

        <view class="card__ops">
          <button class="btn" size="mini" @click="openDetail(item)">识别明细</button>
          <button class="btn" size="mini" :loading="recognizingId === item.sheetId" @click="recognize(item)">重新识别</button>
          <button class="btn btn--primary" size="mini" @click="openClaim(item)">认领学生</button>
          <button class="btn btn--warn" size="mini" @click="markAbnormal(item)">标记异常</button>
        </view>
      </view>
      <view class="tip">{{ finished ? '没有更多了' : '上拉加载更多' }}</view>
    </view>

    <view v-else class="tip">暂无待处理答题卡</view>

    <!-- 认领 -->
    <view v-if="claimOpen" class="sheet-mask" @click="closeClaim">
      <view class="sheet" @click.stop>
        <view class="sheet__head">
          <text class="sheet__title">认领答题卡 {{ currentNo }}</text>
          <text class="sheet__close" @click="closeClaim">关闭</text>
        </view>
        <view class="sheet__search">
          <input
            class="sheet__input"
            v-model="keyword"
            placeholder="输入学号或姓名"
            confirm-type="search"
            @confirm="doSearch"
          />
          <button class="btn btn--primary" size="mini" :loading="searching" @click="doSearch">搜索</button>
        </view>

        <scroll-view scroll-y class="sheet__list">
          <view v-if="!candidates.length" class="sheet__empty">输入学号或姓名后搜索该科目的参考学生</view>
          <view
            v-for="stu in candidates"
            :key="stu.stuExamId"
            class="sheet__item"
            :class="{ 'sheet__item--active': selected && selected.stuExamId === stu.stuExamId }"
            @click="selected = stu"
          >
            <view class="sheet__item-main">
              <text class="sheet__item-name">{{ stu.realName }}</text>
              <text class="sheet__item-meta">{{ stu.studentNo }} · {{ stu.className || '未分班' }}</text>
            </view>
            <uni-icons
              :type="selected && selected.stuExamId === stu.stuExamId ? 'checkbox-filled' : 'circle'"
              size="20"
              :color="selected && selected.stuExamId === stu.stuExamId ? '#1f6fb8' : '#c0c4cc'"
            ></uni-icons>
          </view>
        </scroll-view>

        <button class="btn btn--submit" :loading="binding" :disabled="!selected" @click="submitClaim">确认认领</button>
      </view>
    </view>
  </view>
</template>

<script>
  import config from '@/config'
  import { listExamCourses, listFailedSheets, searchStudents, bindSheet, markSheetAbnormal } from '@/api/grading'
  import { recognizeAndWait } from '@/utils/recognize'

  const ABNORMAL_LABEL = {
    '1': '缺考',
    '2': '空白卷',
    '3': '多涂',
    '4': '错页',
    '5': '重复卷',
    '6': '模糊'
  }

  export default {
    data() {
      return {
        tabs: [
          { label: '全部', value: 'all' },
          { label: '待认领', value: 'unmatched' },
          { label: '异常卷', value: 'abnormal' }
        ],
        status: 'all',
        courses: [],
        courseIndex: -1,
        query: { pageNum: 1, pageSize: 10 },
        list: [],
        total: 0,
        loading: false,
        finished: false,
        claimOpen: false,
        current: {},
        keyword: '',
        candidates: [],
        selected: null,
        searching: false,
        binding: false,
        recognizingId: null
      }
    },
    computed: {
      courseNames() {
        return ['全部科目'].concat(
          this.courses.map(item => {
            const parts = [item.examName, item.courseName].filter(Boolean)
            return parts.length ? parts.join(' · ') : ('考试科目 ' + item.examCourseId)
          })
        )
      },
      examCourseId() {
        return this.courseIndex > 0 && this.courses[this.courseIndex - 1]
          ? this.courses[this.courseIndex - 1].examCourseId
          : undefined
      },
      currentNo() {
        const idx = this.list.findIndex(o => o.sheetId === this.current.sheetId)
        return idx >= 0 ? idx + 1 : ''
      }
    },
    onLoad(options) {
      // 消息中心按状态直达：status=unmatched / abnormal
      if (options && options.status && this.tabs.some(tab => tab.value === options.status)) {
        this.status = options.status
      }
      this.loadCourses()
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
      loadCourses() {
        listExamCourses({ pageNum: 1, pageSize: 100 }).then(res => {
          this.courses = res.rows || []
        })
      },
      onCourseChange(e) {
        this.courseIndex = Number(e.detail.value)
        this.refresh()
      },
      switchTab(status) {
        if (this.status === status) return
        this.status = status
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
        listFailedSheets({
          ...this.query,
          status: this.status,
          examCourseId: this.examCourseId
        }).then(res => {
          const rows = res.rows || []
          this.total = Number(res.total || 0)
          this.list = this.query.pageNum === 1 ? rows : this.list.concat(rows)
          this.finished = this.list.length >= this.total
        }).finally(() => {
          this.loading = false
          uni.stopPullDownRefresh()
        })
      },
      imgUrl(url) {
        if (!url) return ''
        return /^https?:/i.test(url) ? url : config.baseUrl + url
      },
      preview(item) {
        const url = this.imgUrl(item.imageUrl)
        if (url) uni.previewImage({ urls: [url], current: url })
      },
      scanLabel(status) {
        return { '0': '未扫描', '1': '已扫描', '2': '识别失败', '3': '识别中' }[String(status)] || '-'
      },
      badgeText(item) {
        if (item.failedType === 'unmatched') return '待认领'
        if (item.scanStatus === '2') return '识别失败'
        return this.abnormalLabel(item.abnormalType)
      },
      badgeTone(item) {
        if (item.failedType === 'unmatched') return 'warning'
        return 'danger'
      },
      abnormalLabel(type) {
        if (!type || type === '0') return '待认领'
        return ABNORMAL_LABEL[String(type)] || '异常'
      },
      openDetail(item) {
        uni.navigateTo({ url: '/pages/scan/detail?sheetId=' + item.sheetId })
      },
      /** 重新识别：异步提交并轮询到结束 */
      recognize(item) {
        if (!item.studentId) {
          uni.showToast({ title: '请先认领学生后再识别', icon: 'none' })
          return
        }
        this.recognizingId = item.sheetId
        uni.showLoading({ title: '识别中...', mask: true })
        recognizeAndWait(item.sheetId, { examCourseId: this.examCourseId }).then(res => {
          uni.hideLoading()
          uni.showToast({ title: '识别 ' + (res.recognizedCount || 0) + ' 题', icon: 'none' })
          this.refresh()
        }).catch(err => {
          uni.hideLoading()
          // 请求层已对非 200 提示过 toast，这里只提示业务侧错误
          const msg = err && err.message ? err.message : '识别失败，请稍后重试'
          uni.showToast({ title: msg, icon: 'none' })
        }).finally(() => {
          this.recognizingId = null
        })
      },
      openClaim(item) {
        this.current = item
        this.keyword = ''
        this.candidates = []
        this.selected = null
        this.claimOpen = true
        if (!this.examCourseId) {
          uni.showToast({ title: '请先选择考试科目再搜索学生', icon: 'none' })
        }
      },
      closeClaim() {
        this.claimOpen = false
      },
      doSearch() {
        if (!this.examCourseId) {
          uni.showToast({ title: '请先选择考试科目', icon: 'none' })
          return
        }
        this.searching = true
        searchStudents({ examCourseId: this.examCourseId, keyword: this.keyword }).then(res => {
          this.candidates = res.data || []
          if (!this.candidates.length) {
            uni.showToast({ title: '未找到匹配学生', icon: 'none' })
          }
        }).finally(() => {
          this.searching = false
        })
      },
      submitClaim() {
        if (!this.selected) return
        this.binding = true
        bindSheet({ sheetId: this.current.sheetId, stuExamId: this.selected.stuExamId }).then(() => {
          uni.showToast({ title: '认领成功', icon: 'success' })
          this.claimOpen = false
          this.refresh()
        }).catch(err => {
          const msg = typeof err === 'string' ? err : (err && err.msg) || '认领失败'
          uni.showToast({ title: msg, icon: 'none' })
        }).finally(() => {
          this.binding = false
        })
      },
      markAbnormal(item) {
        const labels = ['缺考', '空白卷', '多涂', '错页', '重复卷', '模糊']
        uni.showActionSheet({
          itemList: labels,
          success: res => {
            const type = String(res.tapIndex + 1)
            markSheetAbnormal({
              sheetId: item.sheetId,
              abnormalType: type,
              remark: labels[res.tapIndex]
            }).then(() => {
              uni.showToast({ title: '已标记', icon: 'success' })
              this.refresh()
            }).catch(err => {
              const msg = typeof err === 'string' ? err : (err && err.msg) || '标记失败'
              uni.showToast({ title: msg, icon: 'none' })
            })
          }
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

  .panel {
    background: #ffffff;
    border-radius: 16rpx;
    padding: 20rpx 24rpx;
    margin-bottom: 20rpx;
  }

  .panel__label {
    font-size: 24rpx;
    color: #909399;
    margin-bottom: 10rpx;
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
    padding: 14rpx 0;
    font-size: 27rpx;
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
    padding: 20rpx;
    margin-bottom: 20rpx;
  }

  .card__body {
    display: flex;
  }

  .card__thumb {
    flex: 0 0 130rpx;
    width: 130rpx;
    height: 170rpx;
    border-radius: 12rpx;
    background: #f2f4f7;
  }

  .card__thumb--empty {
    display: flex;
    align-items: center;
    justify-content: center;
  }

  .card__info {
    flex: 1;
    margin-left: 20rpx;
    min-width: 0;
  }

  .card__head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 8rpx;
  }

  .card__title {
    font-size: 29rpx;
    font-weight: 600;
    color: #303133;
  }

  .card__badge {
    font-size: 22rpx;
    padding: 4rpx 12rpx;
    border-radius: 20rpx;
  }

  .card__badge--warning {
    color: #d9822b;
    background: #fdf3e5;
  }

  .card__badge--danger {
    color: #d9534f;
    background: #fdecec;
  }

  .card__meta {
    font-size: 24rpx;
    color: #909399;
    margin-top: 6rpx;
    line-height: 1.5;
  }

  .card__ops {
    display: flex;
    gap: 14rpx;
    margin-top: 18rpx;
  }

  .btn {
    flex: 1;
    margin: 0;
    font-size: 25rpx;
  }

  .btn--primary {
    background: #1f6fb8;
    color: #ffffff;
  }

  .btn--warn {
    background: #fdf3e5;
    color: #d9822b;
  }

  .btn--submit {
    margin-top: 24rpx;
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
    max-height: 82vh;
    background: #ffffff;
    border-radius: 24rpx 24rpx 0 0;
    padding: 28rpx 28rpx calc(32rpx + env(safe-area-inset-bottom));
    box-sizing: border-box;
    display: flex;
    flex-direction: column;
  }

  .sheet__head {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 18rpx;
  }

  .sheet__title {
    font-size: 31rpx;
    font-weight: 600;
    color: #303133;
  }

  .sheet__close {
    font-size: 26rpx;
    color: #909399;
  }

  .sheet__search {
    display: flex;
    align-items: center;
    gap: 14rpx;
  }

  .sheet__input {
    flex: 1;
    height: 72rpx;
    padding: 0 20rpx;
    background: #f5f7fa;
    border-radius: 12rpx;
    font-size: 27rpx;
  }

  .sheet__list {
    max-height: 46vh;
    margin-top: 18rpx;
  }

  .sheet__empty {
    padding: 50rpx 0;
    text-align: center;
    font-size: 25rpx;
    color: #b3bfcd;
  }

  .sheet__item {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 18rpx 16rpx;
    border-radius: 12rpx;
    margin-bottom: 8rpx;
    background: #f7f9fc;
  }

  .sheet__item--active {
    background: #eaf3fc;
  }

  .sheet__item-name {
    font-size: 28rpx;
    color: #303133;
    font-weight: 500;
  }

  .sheet__item-meta {
    margin-left: 12rpx;
    font-size: 23rpx;
    color: #909399;
  }

  .tip {
    text-align: center;
    color: #909399;
    font-size: 26rpx;
    padding: 60rpx 20rpx;
  }
</style>
