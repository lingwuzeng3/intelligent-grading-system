<template>
  <div class="screen">
    <!-- 顶部标题 -->
    <header class="screen-header">
      <div class="header-side">
        <span class="live-dot" />
        <span class="live-text">实时数据</span>
        <span class="live-time">{{ clock }}</span>
      </div>
      <h1 class="header-title">智能阅卷·数字大屏</h1>
      <div class="header-actions">
        <el-button size="mini" icon="el-icon-refresh" :loading="loading" @click="load">刷新</el-button>
        <el-button size="mini" icon="el-icon-full-screen" @click="toggleFull">{{ isFull ? '退出全屏' : '全屏' }}</el-button>
        <el-button size="mini" icon="el-icon-back" @click="back">返回系统</el-button>
      </div>
    </header>

    <!-- 核心指标 -->
    <section class="kpi-row">
      <div v-for="item in kpis" :key="item.key" class="kpi-card" :style="{ '--kpi-color': item.color, '--kpi-soft': item.soft }">
        <div class="kpi-icon"><i :class="item.icon" /></div>
        <div class="kpi-body">
          <div class="kpi-value">
            {{ item.value }}<span v-if="item.unit" class="kpi-unit">{{ item.unit }}</span>
          </div>
          <div class="kpi-label">{{ item.label }}</div>
        </div>
      </div>
    </section>

    <!-- 主图表区 -->
    <section class="panel-grid">
      <div class="panel">
        <div class="panel-title"><span class="title-bar" />各科目平均分</div>
        <div ref="courseChart" class="chart" />
        <div v-if="!hasData.course" class="chart-empty">暂无成绩数据</div>
      </div>

      <div class="panel">
        <div class="panel-title"><span class="title-bar" />阅卷完成进度</div>
        <div ref="reviewChart" class="chart" />
        <div class="review-foot">
          <span><i class="dot dot--cyan" />已评 {{ summary.reviewedCount || 0 }}</span>
          <span><i class="dot dot--orange" />待评 {{ summary.pendingReviewCount || 0 }}</span>
        </div>
      </div>

      <div class="panel">
        <div class="panel-title"><span class="title-bar" />成绩等级分布</div>
        <div ref="levelChart" class="chart" />
        <div v-if="!hasData.level" class="chart-empty">暂无等级数据</div>
      </div>

      <div class="panel">
        <div class="panel-title"><span class="title-bar" />班级平均分排行</div>
        <div ref="classChart" class="chart" />
        <div v-if="!hasData.classAvg" class="chart-empty">暂无班级成绩</div>
      </div>

      <div class="panel">
        <div class="panel-title"><span class="title-bar" />近 6 场考试趋势</div>
        <div ref="trendChart" class="chart" />
        <div v-if="!hasData.trend" class="chart-empty">暂无考试记录</div>
      </div>

      <div class="panel">
        <div class="panel-title"><span class="title-bar" />教师阅卷工作量</div>
        <div ref="workChart" class="chart" />
        <div v-if="!hasData.work" class="chart-empty">暂无阅卷任务</div>
      </div>
    </section>

    <!-- 底部滚动 -->
    <footer class="ticker">
      <span class="ticker-label">最近扫描</span>
      <div class="ticker-view">
        <div class="ticker-track" :class="{ 'is-paused': !sheets.length }">
          <span v-for="(row, i) in tickerRows" :key="i" class="ticker-item">
            <b>{{ row.studentName || '未知考生' }}</b>
            <em>{{ row.examCourseName || '-' }}</em>
            <span :class="['tag', statusClass(row.scanStatus)]">{{ statusText(row.scanStatus) }}</span>
            <i>{{ row.totalScore == null ? '--' : row.totalScore }}</i>
          </span>
          <span v-if="!sheets.length" class="ticker-item">暂无扫描记录</span>
        </div>
      </div>
    </footer>
  </div>
</template>

<script>
import * as echarts from 'echarts'
import screenfull from 'screenfull'
import { getScreenOverview } from '@/api/grading/screen'

const AXIS_COLOR = 'rgba(170, 205, 235, 0.55)'
const TEXT_COLOR = 'rgba(214, 232, 248, 0.92)'
const SPLIT_COLOR = 'rgba(120, 170, 215, 0.16)'
const PIE_COLORS = ['#38bdf8', '#a78bfa', '#34d399', '#fbbf24', '#fb7185']
// 柱状/条形渐变色：同色系加深、提高饱和度，画面更鲜艳
const BAR_GRADIENTS = [
  ['#35c6ff', '#0a86d6'],
  ['#8b78ff', '#5b3fd9'],
  ['#2fd6a3', '#0f9e73'],
  ['#ffc44d', '#e08a0b'],
  ['#ff7fa8', '#e03f74'],
  ['#5aa8ff', '#2f6fd6']
]

export default {
  name: 'GradingScreen',
  data() {
    return {
      loading: false,
      clock: '',
      isFull: false,
      summary: {},
      sheets: [],
      raw: {
        courseAvg: [],
        levelDistribution: [],
        reviewStatus: [],
        classAvg: [],
        examTrend: [],
        teacherWorkload: []
      },
      charts: {},
      clockTimer: null,
      refreshTimer: null
    }
  },
  computed: {
    kpis() {
      const s = this.summary
      return [
        { key: 'student', label: '学生总数', value: s.studentCount || 0, unit: '', icon: 'el-icon-user', color: '#38bdf8', soft: 'rgba(56, 189, 248, 0.18)' },
        { key: 'exam', label: '考试场次', value: s.examCount || 0, unit: '', icon: 'el-icon-date', color: '#a78bfa', soft: 'rgba(167, 139, 250, 0.18)' },
        { key: 'sheet', label: '答题卡数', value: s.answerSheetCount || 0, unit: '', icon: 'el-icon-document', color: '#34d399', soft: 'rgba(52, 211, 153, 0.18)' },
        { key: 'avg', label: '总平均分', value: s.avgScore || 0, unit: '', icon: 'el-icon-data-line', color: '#fbbf24', soft: 'rgba(251, 191, 36, 0.18)' },
        { key: 'pending', label: '待评主观题', value: s.pendingReviewCount || 0, unit: '', icon: 'el-icon-edit-outline', color: '#fb7185', soft: 'rgba(251, 113, 133, 0.18)' }
      ]
    },
    hasData() {
      return {
        course: this.raw.courseAvg.length > 0,
        level: this.raw.levelDistribution.length > 0,
        classAvg: this.raw.classAvg.length > 0,
        trend: this.raw.examTrend.length > 0,
        work: this.raw.teacherWorkload.length > 0
      }
    },
    /** 滚动条内容重复一遍，保证无缝循环 */
    tickerRows() {
      return this.sheets.concat(this.sheets)
    }
  },
  mounted() {
    this.tick()
    this.clockTimer = setInterval(this.tick, 1000)
    this.$nextTick(() => {
      this.initCharts()
      this.load()
    })
    this.refreshTimer = setInterval(this.load, 30000)
    window.addEventListener('resize', this.resizeCharts)
  },
  beforeDestroy() {
    clearInterval(this.clockTimer)
    clearInterval(this.refreshTimer)
    window.removeEventListener('resize', this.resizeCharts)
    Object.keys(this.charts).forEach(key => {
      if (this.charts[key]) this.charts[key].dispose()
    })
    this.charts = {}
  },
  methods: {
    tick() {
      const d = new Date()
      const p = n => String(n).padStart(2, '0')
      this.clock = `${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`
    },
    back() {
      this.$router.push('/index').catch(() => {})
    },
    toggleFull() {
      if (!screenfull.isEnabled) {
        this.$message.warning('当前浏览器不支持全屏')
        return
      }
      screenfull.toggle(this.$el).then(() => {
        this.isFull = screenfull.isFullscreen
        this.$nextTick(() => setTimeout(this.resizeCharts, 260))
      })
    },
    initCharts() {
      const map = {
        course: 'courseChart',
        review: 'reviewChart',
        level: 'levelChart',
        classAvg: 'classChart',
        trend: 'trendChart',
        work: 'workChart'
      }
      Object.keys(map).forEach(key => {
        const el = this.$refs[map[key]]
        if (el) this.charts[key] = echarts.init(el)
      })
    },
    resizeCharts() {
      Object.keys(this.charts).forEach(key => this.charts[key] && this.charts[key].resize())
    },
    load() {
      if (this.loading) return
      this.loading = true
      getScreenOverview()
        .then(res => {
          const d = res.data || {}
          this.summary = d.summary || {}
          this.sheets = d.recentSheets || []
          this.raw.courseAvg = d.courseAvg || []
          this.raw.levelDistribution = d.levelDistribution || []
          this.raw.reviewStatus = d.reviewStatus || []
          this.raw.classAvg = d.classAvg || []
          this.raw.examTrend = d.examTrend || []
          this.raw.teacherWorkload = d.teacherWorkload || []
          this.$nextTick(() => this.renderAll())
        })
        .finally(() => {
          this.loading = false
        })
    },
    renderAll() {
      this.renderCourse()
      this.renderReview()
      this.renderLevel()
      this.renderClass()
      this.renderTrend()
      this.renderWorkload()
    },
    renderCourse() {
      const chart = this.charts.course
      if (!chart) return
      const rows = this.raw.courseAvg
      chart.setOption({
        tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
        grid: { left: 44, right: 20, top: 22, bottom: 30 },
        xAxis: {
          type: 'category',
          data: rows.map(r => r.courseName),
          axisLine: { lineStyle: { color: AXIS_COLOR } },
          axisTick: { show: false },
          axisLabel: { color: TEXT_COLOR, fontSize: 11, interval: 0, rotate: rows.length > 6 ? 30 : 0 }
        },
        yAxis: {
          type: 'value',
          splitLine: { lineStyle: { color: SPLIT_COLOR } },
          axisLabel: { color: TEXT_COLOR, fontSize: 11 }
        },
        series: [{
          type: 'bar',
          data: rows.map((r, i) => {
            const colors = BAR_GRADIENTS[i % BAR_GRADIENTS.length]
            return {
              value: r.avgScore,
              itemStyle: {
                borderRadius: [5, 5, 0, 0],
                color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                  { offset: 0, color: colors[0] },
                  { offset: 1, color: colors[1] }
                ])
              }
            }
          }),
          barWidth: 18,
          label: { show: true, position: 'top', color: '#f0f7ff', fontSize: 11 }
        }]
      }, true)
    },
    renderReview() {
      const chart = this.charts.review
      if (!chart) return
      const done = Number(this.summary.reviewedCount || 0)
      const pending = Number(this.summary.pendingReviewCount || 0)
      const total = done + pending
      const pct = total ? Math.round((done / total) * 100) : 0
      chart.setOption({
        tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
        series: [{
          type: 'pie',
          radius: ['64%', '84%'],
          center: ['50%', '50%'],
          avoidLabelOverlap: false,
          label: { show: false },
          labelLine: { show: false },
          data: [
            { value: done, name: '已评', itemStyle: { color: '#34d399' } },
            { value: pending, name: '待评', itemStyle: { color: '#fbbf24' } }
          ]
        }],
        graphic: [
          { type: 'text', left: 'center', top: '38%', style: { text: pct + '%', fill: '#eaf4ff', font: '600 30px Arial' } },
          { type: 'text', left: 'center', top: '58%', style: { text: '完成率', fill: '#a9c2d8', font: '12px sans-serif' } }
        ]
      }, true)
    },
    renderLevel() {
      const chart = this.charts.level
      if (!chart) return
      const rows = this.raw.levelDistribution
      chart.setOption({
        tooltip: { trigger: 'item', formatter: '{b}: {c} 人 ({d}%)' },
        legend: {
          orient: 'vertical',
          right: 8,
          top: 'middle',
          itemWidth: 8,
          itemHeight: 8,
          textStyle: { color: TEXT_COLOR, fontSize: 12 }
        },
        series: [{
          type: 'pie',
          radius: ['46%', '70%'],
          center: ['38%', '50%'],
          itemStyle: { borderColor: '#0e2743', borderWidth: 2 },
          label: { show: false },
          data: rows.map((r, i) => ({
            name: r.level + ' 等级',
            value: r.cnt,
            itemStyle: { color: PIE_COLORS[i % PIE_COLORS.length] }
          }))
        }]
      }, true)
    },
    renderClass() {
      const chart = this.charts.classAvg
      if (!chart) return
      const rows = this.raw.classAvg.slice(0, 7).reverse()
      chart.setOption({
        tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
        grid: { left: 78, right: 46, top: 14, bottom: 18 },
        xAxis: {
          type: 'value',
          splitLine: { lineStyle: { color: SPLIT_COLOR } },
          axisLabel: { color: TEXT_COLOR, fontSize: 11 }
        },
        yAxis: {
          type: 'category',
          data: rows.map(r => r.className),
          axisLine: { lineStyle: { color: AXIS_COLOR } },
          axisTick: { show: false },
          axisLabel: { color: TEXT_COLOR, fontSize: 11 }
        },
        series: [{
          type: 'bar',
          data: rows.map((r, i) => {
            const colors = BAR_GRADIENTS[(i + 2) % BAR_GRADIENTS.length]
            return {
              value: r.avgScore,
              itemStyle: {
                borderRadius: [0, 6, 6, 0],
                color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
                  { offset: 0, color: colors[1] },
                  { offset: 1, color: colors[0] }
                ])
              }
            }
          }),
          barWidth: 13,
          label: { show: true, position: 'right', color: '#f0f7ff', fontSize: 11 }
        }]
      }, true)
    },
    renderTrend() {
      const chart = this.charts.trend
      if (!chart) return
      const rows = this.raw.examTrend
      chart.setOption({
        tooltip: { trigger: 'axis' },
        legend: {
          top: 0,
          right: 6,
          itemWidth: 10,
          itemHeight: 8,
          textStyle: { color: TEXT_COLOR, fontSize: 11 }
        },
        grid: { left: 46, right: 46, top: 34, bottom: 28 },
        xAxis: {
          type: 'category',
          data: rows.map(r => r.label || r.examName || ''),
          axisLine: { lineStyle: { color: AXIS_COLOR } },
          axisTick: { show: false },
          axisLabel: { color: TEXT_COLOR, fontSize: 11 }
        },
        yAxis: [
          {
            type: 'value',
            name: '平均分',
            nameTextStyle: { color: TEXT_COLOR, fontSize: 11 },
            splitLine: { lineStyle: { color: SPLIT_COLOR } },
            axisLabel: { color: TEXT_COLOR, fontSize: 11 }
          },
          {
            type: 'value',
            name: '人数',
            nameTextStyle: { color: TEXT_COLOR, fontSize: 11 },
            splitLine: { show: false },
            axisLabel: { color: TEXT_COLOR, fontSize: 11 }
          }
        ],
        series: [
          {
            name: '平均分',
            type: 'line',
            smooth: true,
            symbolSize: 7,
            data: rows.map(r => r.avgScore),
            lineStyle: { width: 3, color: '#38bdf8' },
            itemStyle: { color: '#a78bfa', borderColor: '#0e2743', borderWidth: 1 },
            areaStyle: {
              color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 0, color: 'rgba(56, 189, 248, 0.34)' },
                { offset: 1, color: 'rgba(56, 189, 248, 0)' }
              ])
            }
          },
          {
            name: '参考人数',
            type: 'bar',
            yAxisIndex: 1,
            barWidth: 12,
            data: rows.map(r => r.scoreCount),
            itemStyle: { color: 'rgba(251, 191, 36, 0.55)', borderRadius: [3, 3, 0, 0] }
          }
        ]
      }, true)
    },
    renderWorkload() {
      const chart = this.charts.work
      if (!chart) return
      const rows = this.raw.teacherWorkload.slice(0, 6).reverse()
      chart.setOption({
        tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
        grid: { left: 78, right: 42, top: 14, bottom: 18 },
        xAxis: {
          type: 'value',
          splitLine: { lineStyle: { color: SPLIT_COLOR } },
          axisLabel: { color: TEXT_COLOR, fontSize: 11 }
        },
        yAxis: {
          type: 'category',
          data: rows.map(r => r.teacherName),
          axisLine: { lineStyle: { color: AXIS_COLOR } },
          axisTick: { show: false },
          axisLabel: { color: TEXT_COLOR, fontSize: 11 }
        },
        series: [{
          type: 'bar',
          data: rows.map((r, i) => {
            const colors = BAR_GRADIENTS[(i + 4) % BAR_GRADIENTS.length]
            return {
              value: r.total,
              itemStyle: {
                borderRadius: [0, 6, 6, 0],
                color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
                  { offset: 0, color: colors[1] },
                  { offset: 1, color: colors[0] }
                ])
              }
            }
          }),
          barWidth: 13,
          label: { show: true, position: 'right', color: '#f0f7ff', fontSize: 11 }
        }]
      }, true)
    },
    statusText(status) {
      const map = { '0': '待扫描', '1': '已识别', '2': '识别失败' }
      return map[status] || '未知'
    },
    statusClass(status) {
      const map = { '0': 'tag--wait', '1': 'tag--ok', '2': 'tag--fail' }
      return map[status] || 'tag--wait'
    }
  }
}
</script>

<style scoped>
.screen {
  height: 100%;
  min-height: calc(100vh - 84px);
  display: flex;
  flex-direction: column;
  padding: 4px 18px 10px;
  box-sizing: border-box;
  overflow: hidden;
  color: #ffffff;
  background:
    radial-gradient(circle at 18% 0%, rgba(56, 130, 210, 0.22) 0, rgba(56, 130, 210, 0) 42%),
    radial-gradient(circle at 84% 8%, rgba(120, 90, 220, 0.16) 0, rgba(120, 90, 220, 0) 38%),
    linear-gradient(180deg, #05121f 0%, #081c30 55%, #06121f 100%),
    linear-gradient(90deg, rgba(120, 180, 240, 0.06) 1px, transparent 1px),
    linear-gradient(0deg, rgba(120, 180, 240, 0.05) 1px, transparent 1px);
  background-size: auto, auto, auto, 92px 92px, 92px 92px;
}
.screen:fullscreen,
.screen:-webkit-full-screen {
  height: 100vh;
  min-height: 0;
}

/* 顶部 */
.screen-header {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 62px;
  flex-shrink: 0;
  border-bottom: 1px solid rgba(96, 165, 250, 0.32);
}
.screen-header::after {
  content: '';
  position: absolute;
  left: 50%;
  bottom: -1px;
  width: 320px;
  height: 2px;
  transform: translateX(-50%);
  background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.92), transparent);
}
.header-title {
  position: absolute;
  left: 50%;
  transform: translateX(-50%);
  margin: 0;
  font-size: 22px;
  font-weight: 600;
  letter-spacing: 4px;
  color: #ffffff;
  text-shadow: 0 2px 8px rgba(12, 74, 140, 0.24);
  white-space: nowrap;
}
.header-side {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.85);
}
.live-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #34d399;
  box-shadow: 0 0 8px #34d399;
  animation: blink 1.6s infinite;
}
@keyframes blink {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.25; }
}
.live-time {
  color: #ffffff;
  font-variant-numeric: tabular-nums;
}
.header-actions {
  display: flex;
  gap: 8px;
}
.header-actions ::v-deep .el-button {
  background: rgba(255, 255, 255, 0.16);
  border-color: rgba(255, 255, 255, 0.45);
  color: #ffffff;
}
.header-actions ::v-deep .el-button:hover {
  background: rgba(255, 255, 255, 0.3);
  border-color: #ffffff;
  color: #ffffff;
}

/* KPI */
.kpi-row {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 12px;
  padding: 12px 0;
  flex-shrink: 0;
}
.kpi-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  border-radius: 12px;
  background: #102b48;
  border: 1px solid rgba(96, 165, 250, 0.38);
  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.28);
}
.kpi-icon {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--kpi-soft, rgba(56, 189, 248, 0.18));
  color: var(--kpi-color, #38bdf8);
  font-size: 19px;
}
.kpi-value {
  font-size: 24px;
  font-weight: 700;
  line-height: 1.1;
  color: var(--kpi-color, #38bdf8);
  font-variant-numeric: tabular-nums;
}
.kpi-unit {
  margin-left: 2px;
  font-size: 12px;
  color: #c6d9ea;
}
.kpi-label {
  margin-top: 4px;
  font-size: 12px;
  color: #a9c2d8;
}

/* 图表区 */
.panel-grid {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: 1fr 1.05fr 1fr;
  grid-template-rows: 1fr 1fr;
  gap: 12px;
}
.panel {
  --panel-color: #38bdf8;
  --panel-rgb: 56, 189, 248;
  position: relative;
  display: flex;
  flex-direction: column;
  min-height: 0;
  padding: 10px 14px 8px;
  border-radius: 12px;
  background: #0e2743;
  border: 1px solid rgba(96, 165, 250, 0.34);
  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.26);
}
.panel:nth-child(2) { --panel-color: #34d399; --panel-rgb: 52, 211, 153; }
.panel:nth-child(3) { --panel-color: #a78bfa; --panel-rgb: 167, 139, 250; }
.panel:nth-child(4) { --panel-color: #fbbf24; --panel-rgb: 251, 191, 36; }
.panel:nth-child(5) { --panel-color: #fb7185; --panel-rgb: 251, 113, 133; }
.panel:nth-child(6) { --panel-color: #60a5fa; --panel-rgb: 96, 165, 250; }
.panel-title {
  display: flex;
  align-items: center;
  gap: 7px;
  flex-shrink: 0;
  height: 24px;
  font-size: 13px;
  font-weight: 600;
  color: #f2f8ff;
}
.title-bar {
  width: 3px;
  height: 12px;
  border-radius: 2px;
  background: var(--panel-color);
  opacity: 0.85;
}
.chart {
  flex: 1;
  min-height: 0;
}
.chart-empty {
  position: absolute;
  left: 0;
  right: 0;
  top: 50%;
  text-align: center;
  font-size: 12px;
  color: #9db8d2;
  pointer-events: none;
}
.review-foot {
  display: flex;
  justify-content: center;
  gap: 22px;
  flex-shrink: 0;
  padding-bottom: 2px;
  font-size: 12px;
  color: #cfe1f2;
}
.dot {
  display: inline-block;
  width: 7px;
  height: 7px;
  margin-right: 6px;
  border-radius: 50%;
}
.dot--cyan { background: #10b981; }
.dot--orange { background: #f5a524; }

/* 底部滚动 */
.ticker {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
  height: 40px;
  margin-top: 10px;
  padding: 0 14px;
  border-radius: 10px;
  background: #102b48;
  border: 1px solid rgba(96, 165, 250, 0.34);
  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.24);
  overflow: hidden;
}
.ticker-label {
  flex-shrink: 0;
  padding: 2px 10px;
  border-radius: 4px;
  font-size: 12px;
  color: #ffffff;
  background: linear-gradient(135deg, #1686ff, #6554e8);
  font-weight: 600;
}
.ticker-view {
  flex: 1;
  overflow: hidden;
}
.ticker-track {
  display: inline-flex;
  align-items: center;
  white-space: nowrap;
  animation: marquee 38s linear infinite;
}
.ticker-track:hover {
  animation-play-state: paused;
}
.ticker-track.is-paused {
  animation: none;
}
@keyframes marquee {
  0% { transform: translateX(0); }
  100% { transform: translateX(-50%); }
}
.ticker-item {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  margin-right: 38px;
  font-size: 12px;
  color: #d6e6f6;
}
.ticker-item b {
  color: #ffffff;
  font-weight: 600;
}
.ticker-item em {
  font-style: normal;
  color: #9fb8cf;
}
.tag {
  padding: 1px 8px;
  border-radius: 10px;
  font-size: 11px;
  background: #edf3f9;
}
.tag--ok { color: #0b7a58; background: #c9f5e4; }
.tag--fail { color: #b31f45; background: #ffd9e3; }
.tag--wait { color: #9a6004; background: #ffe9bf; }
.ticker-item i {
  font-style: normal;
  color: #fbbf24;
  font-variant-numeric: tabular-nums;
}

@media (max-width: 1400px) {
  .header-title { font-size: 18px; letter-spacing: 2px; }
  .kpi-value { font-size: 20px; }
  .kpi-row { gap: 8px; }
}
@media (max-width: 900px) {
  .screen { overflow-y: auto; }
  .kpi-row { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .panel-grid {
    flex: none;
    grid-template-columns: 1fr;
    grid-template-rows: none;
  }
  .panel { height: 260px; }
}
</style>
