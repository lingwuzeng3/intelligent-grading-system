<template>
  <div class="pc-page">
    <!-- ====== 顶部导航 ====== -->
    <header class="site-header" :class="{ 'is-scrolled': scrolled }">
      <div class="header-inner">
        <div class="brand" @click="scrollTo('hero')">
          <img :src="siteLogo" class="brand-logo" alt="logo" @error="logoFailed = true" />
          <span class="brand-name">{{ siteTitle }}</span>
        </div>
        <nav class="site-nav">
          <a
            v-for="item in navItems"
            :key="item.id"
            class="nav-link"
            :class="{ active: activeSection === item.id }"
            @click="scrollTo(item.id)"
          >{{ item.label }}</a>
        </nav>
        <el-button type="primary" size="medium" class="enter-btn" @click="goSystem">
          <i class="el-icon-monitor" /> 进入系统
        </el-button>
      </div>
    </header>

    <!-- ====== 首屏 ====== -->
    <section id="hero" class="hero">
      <div class="hero-bg">
        <div class="hero-grid" />
        <div class="hero-glow glow-1" />
        <div class="hero-glow glow-2" />
      </div>
      <div class="hero-content">
        <div class="hero-badge">
          <i class="el-icon-cpu" /> 基于若依框架 · 面向中学的阅卷全流程平台
        </div>
        <h1 class="hero-title">{{ siteTitle }}</h1>
        <p class="hero-subtitle">
          融合扫描识别、AI 评阅与成绩分析，打通
          <em>考试编排</em> → <em>制卷</em> → <em>阅卷</em> → <em>成绩发布</em> 的完整链路
        </p>
        <p class="hero-desc">
          客观题自动评分、主观题 AI 初评 + 教师复核、改分全程留痕，<br />
          让每一次考试都可追溯、可复核、可分析。
        </p>
        <div class="hero-actions">
          <el-button type="primary" size="medium" class="btn-main" @click="goSystem">
            <i class="el-icon-monitor" /> 进入系统
          </el-button>
          <el-button size="medium" class="btn-ghost" @click="scrollTo('modules')">
            <i class="el-icon-guide" /> 了解核心功能
          </el-button>
        </div>

        <!-- 实时规模数据（匿名接口 /public/stats） -->
        <div class="hero-stats">
          <div v-for="s in statCards" :key="s.key" class="stat-cell">
            <div class="stat-num">
              <count-to :start-val="0" :end-val="s.value" :duration="1600" />
              <span class="stat-unit">{{ s.unit }}</span>
            </div>
            <div class="stat-label">{{ s.label }}</div>
          </div>
        </div>
      </div>
    </section>

    <!-- ====== 核心功能 ====== -->
    <section id="modules" class="section modules-section">
      <div class="section-inner">
        <div class="section-head">
          <span class="eyebrow">核心功能</span>
          <h2>六大业务模块，覆盖阅卷全场景</h2>
          <p>按“组织与人员 → 考试业务 → 试卷资产 → 阅卷评分 → 成绩分析”分层建模，数据环环相扣</p>
        </div>
        <div class="module-grid">
          <div v-for="mod in modules" :key="mod.title" class="module-card">
            <div class="module-icon" :style="{ background: mod.bg }">
              <i :class="mod.icon" />
            </div>
            <h3>{{ mod.title }}</h3>
            <p class="module-desc">{{ mod.desc }}</p>
            <ul class="module-list">
              <li v-for="f in mod.features" :key="f">
                <i class="el-icon-check" />{{ f }}
              </li>
            </ul>
          </div>
        </div>
      </div>
    </section>

    <!-- ====== 阅卷流程 ====== -->
    <section id="flow" class="section flow-section">
      <div class="section-inner">
        <div class="section-head">
          <span class="eyebrow">阅卷流程</span>
          <h2>从制卷到成绩发布，七步闭环</h2>
          <p>每一步都有明确的数据落点，成绩可追溯到具体答题卡与题目</p>
        </div>
        <div class="flow-wrap">
          <div v-for="(step, i) in flowSteps" :key="step.title" class="flow-item">
            <div class="flow-index">{{ i + 1 }}</div>
            <div class="flow-body">
              <h4>{{ step.title }}</h4>
              <p>{{ step.desc }}</p>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- ====== 设计要点 ====== -->
    <section id="design" class="section design-section">
      <div class="section-inner">
        <div class="section-head">
          <span class="eyebrow">设计要点</span>
          <h2>为“成绩可信”而做的关键设计</h2>
          <p>阅卷系统的核心不是算得快，而是算得准、改得清、查得到</p>
        </div>
        <div class="design-grid">
          <div v-for="d in designs" :key="d.title" class="design-card">
            <i :class="d.icon" class="design-icon" />
            <h4>{{ d.title }}</h4>
            <p>{{ d.desc }}</p>
          </div>
        </div>
      </div>
    </section>

    <!-- ====== CTA ====== -->
    <section class="cta-section">
      <div class="cta-inner">
        <h2>开始使用{{ siteTitle }}</h2>
        <p>登录后即可进入考试编排、答题卡扫描与成绩分析</p>
        <el-button type="primary" size="medium" class="btn-main" @click="goSystem">
          <i class="el-icon-monitor" /> 进入系统
        </el-button>
      </div>
    </section>

    <footer class="site-footer">
      <div class="footer-inner">
        <span class="footer-brand">{{ siteTitle }}</span>
        <span class="footer-sep">|</span>
        <span>{{ footerNote }}</span>
      </div>
    </footer>
  </div>
</template>

<script>
import countTo from 'vue-count-to'
import { getSystemStats } from '@/api/pc'
import { loadSiteConfig, resolveLogo, defaultLogo } from '@/utils/siteConfig'

export default {
  name: 'PcLanding',
  components: { countTo },
  data() {
    return {
      scrolled: false,
      activeSection: 'hero',
      siteConfig: {},
      logoFailed: false,
      navItems: [
        { id: 'hero', label: '首页' },
        { id: 'modules', label: '核心功能' },
        { id: 'flow', label: '阅卷流程' },
        { id: 'design', label: '设计要点' }
      ],
      // 后端返回的系统规模统计（匿名接口）
      stats: {},
      // 六大业务模块，与系统菜单结构保持一致
      modules: [
        {
          title: '基础数据',
          icon: 'el-icon-school',
          bg: 'linear-gradient(135deg, #4a9ae8, #1f78d4)',
          desc: '组织与人员档案，全系统的静态字典',
          features: ['学校 / 年级 / 班级', '科目字典', '教师扩展信息', '学生学籍档案']
        },
        {
          title: '考试管理',
          icon: 'el-icon-date',
          bg: 'linear-gradient(135deg, #5aa4ec, #2486dc)',
          desc: '一场考试的业务骨架',
          features: ['考试安排（期中 / 期末 / 月考）', '考试科目与满分设置', '参考班级与考场', '学生参考登记']
        },
        {
          title: '试卷题目',
          icon: 'el-icon-document',
          bg: 'linear-gradient(135deg, #3b90e6, #1668bd)',
          desc: '可复用的题目资产',
          features: ['试卷模板与总分校验', '题目管理（支持大题-子题）', '选择题选项与答案标记', '题库跨考试复用']
        },
        {
          title: '智能阅卷',
          icon: 'el-icon-cpu',
          bg: 'linear-gradient(135deg, #54a8f0, #1a70c8)',
          desc: '阅卷人员的日常工作区',
          features: ['答题卡扫描上传', '识别结果与置信度', '客观题自动评分', '主观题 AI 评阅 + 人工复核']
        },
        {
          title: '成绩统计',
          icon: 'el-icon-data-line',
          bg: 'linear-gradient(135deg, #4d9dea, #135fbd)',
          desc: '结果输出与质量分析',
          features: ['成绩汇总', '班级 / 年级排名', '成绩等级分布', '分析报表与导出']
        },
        {
          title: '教学管理',
          icon: 'el-icon-s-custom',
          bg: 'linear-gradient(135deg, #60b0f4, #1f78d4)',
          desc: '授课关系与任教查询',
          features: ['班级科目安排', '授课教师分配', '按任教班级查学生', '排课数据基础']
        }
      ],
      // 阅卷闭环
      flowSteps: [
        { title: '制卷', desc: '按考试科目建立试卷，录入题目、选项与标准答案' },
        { title: '扫描上传', desc: '学生交卷后扫描成答题卡，记录图片与扫描人' },
        { title: '识别录入', desc: '逐题写入作答明细，并记录识别置信度' },
        { title: '客观题自动评分', desc: '与标准答案比对直接给分，无需人工介入' },
        { title: '主观题 AI 评阅', desc: 'AI 先给出建议分与评语' },
        { title: '教师复核', desc: '教师确认或改分，改分动作全程留痕' },
        { title: '成绩汇总发布', desc: '汇总总分，计算班级与年级排名' }
      ],
      // 关键设计
      designs: [
        {
          title: 'AI 可给分，教师必须复核',
          icon: 'el-icon-view',
          desc: 'AI 评分与教师评分并存，复核通过后以教师分作为最终成绩，避免“机器定分”。'
        },
        {
          title: '异常卷人工兜底',
          icon: 'el-icon-warning-outline',
          desc: '识别置信度低、涂卡模糊、卷面折叠的答题卡标记为识别失败，不硬判，转人工处理。'
        },
        {
          title: '改分可追溯',
          icon: 'el-icon-time',
          desc: '谁改的、改前改后多少、理由是什么全部入库，成绩被质疑时有据可查。'
        },
        {
          title: '成绩只做逻辑删除',
          icon: 'el-icon-lock',
          desc: '业务数据统一 del_flag 逻辑删除，成绩与答题卡不做物理删除，保证历史可回溯。'
        },
        {
          title: '题目资产化',
          icon: 'el-icon-collection',
          desc: '题目独立成表并支持父子结构，一份题库可在多场考试中复用。'
        },
        {
          title: '字典化状态管理',
          icon: 'el-icon-set-up',
          desc: '考试类型、题目类型、扫描状态、复核状态等统一走数据字典，页面显示中文而非数字。'
        }
      ]
    }
  },
  computed: {
    siteTitle() {
      const c = this.siteConfig || {}
      return c.siteName || c.loginTitle || '智能阅卷系统'
    },
    siteLogo() {
      return this.logoFailed ? defaultLogo : (resolveLogo(this.siteConfig) || defaultLogo)
    },
    footerNote() {
      const c = this.siteConfig || {}
      return c.copyright || '技术咨询：系统管理员'
    },
    // 首屏展示的规模数据（真实计数）
    statCards() {
      const s = this.stats || {}
      return [
        { key: 'student', label: '在校学生', value: Number(s.studentCount || 0), unit: '人' },
        { key: 'teacher', label: '教师', value: Number(s.teacherCount || 0), unit: '人' },
        { key: 'exam', label: '考试场次', value: Number(s.examCount || 0), unit: '场' },
        { key: 'question', label: '题库题目', value: Number(s.questionCount || 0), unit: '道' },
        { key: 'sheet', label: '已扫描答题卡', value: Number(s.answerSheetCount || 0), unit: '份' },
        { key: 'score', label: '已出成绩', value: Number(s.examScoreCount || 0), unit: '条' }
      ]
    }
  },
  mounted() {
    window.addEventListener('scroll', this.handleScroll, { passive: true })
    this.loadBranding()
    this.loadStats()
  },
  beforeDestroy() {
    window.removeEventListener('scroll', this.handleScroll)
  },
  methods: {
    handleScroll() {
      this.scrolled = window.scrollY > 20
      const ids = this.navItems.map(n => n.id)
      for (let i = ids.length - 1; i >= 0; i--) {
        const el = document.getElementById(ids[i])
        if (el && el.getBoundingClientRect().top <= 120) {
          this.activeSection = ids[i]
          break
        }
      }
    },
    scrollTo(id) {
      const el = document.getElementById(id)
      if (el) {
        const top = el.getBoundingClientRect().top + window.scrollY - 64
        window.scrollTo({ top, behavior: 'smooth' })
      }
    },
    goSystem() {
      this.$router.push('/login')
    },
    // 站点品牌配置（标题 / Logo / 版权），失败时回退默认值
    loadBranding() {
      loadSiteConfig()
        .then(cfg => {
          this.siteConfig = cfg || {}
        })
        .catch(() => {
          this.siteConfig = {}
        })
    },
    // 系统规模统计，接口异常不阻塞页面展示
    loadStats() {
      getSystemStats()
        .then(res => {
          this.stats = (res && res.data) || {}
        })
        .catch(() => {
          this.stats = {}
        })
    }
  }
}
</script>

<style lang="scss" scoped>
.pc-page {
  --c-primary: #1f78d4;
  --c-primary-light: #4a9ae8;
  --c-primary-deep: #1668bd;
  background: #f6f8fc;
  color: #1f2d3d;
  min-height: 100vh;
}
.section { padding: 88px 0; }
.section-inner { max-width: 1200px; margin: 0 auto; padding: 0 24px; }
.section-head {
  text-align: center;
  margin-bottom: 52px;
  .eyebrow {
    display: inline-block;
    font-size: 13px;
    letter-spacing: 2px;
    color: var(--c-primary);
    background: rgba(31, 120, 212, 0.1);
    padding: 4px 14px;
    border-radius: 20px;
    margin-bottom: 14px;
  }
  h2 { font-size: 32px; font-weight: 700; margin: 0 0 12px; color: #10233d; }
  p { font-size: 15px; color: #64748b; margin: 0; }
}

/* ====== 顶部导航 ====== */
.site-header {
  position: fixed;
  top: 0; left: 0; right: 0;
  z-index: 100;
  height: 64px;
  transition: background .3s, box-shadow .3s;
  &.is-scrolled {
    background: rgba(255, 255, 255, 0.96);
    box-shadow: 0 2px 16px rgba(16, 35, 61, 0.08);
    backdrop-filter: blur(8px);
  }
}
.header-inner {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px;
  height: 64px;
  display: flex;
  align-items: center;
  gap: 28px;
}
.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  flex-shrink: 0;
  /* 与侧边栏保持一致的校徽外框：白底圆角小方框 */
  .brand-logo {
    width: 30px;
    height: 30px;
    box-sizing: border-box;
    object-fit: contain;
    background: #fff;
    padding: 2px;
    border-radius: 7px;
    box-shadow: 0 1px 3px rgba(0, 0, 0, 0.12);
  }
  .brand-name { font-size: 17px; font-weight: 700; color: #fff; letter-spacing: .5px; }
}
.site-nav { display: flex; gap: 26px; flex: 1; }
.nav-link {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.82);
  cursor: pointer;
  padding: 4px 0;
  border-bottom: 2px solid transparent;
  transition: color .2s, border-color .2s;
  &:hover { color: #fff; }
  &.active { color: #fff; border-bottom-color: var(--c-primary); }
}
.enter-btn { flex-shrink: 0; }
.site-header.is-scrolled {
  .brand-name { color: #10233d; }
  .nav-link {
    color: #475569;
    &:hover { color: var(--c-primary); }
    &.active { color: var(--c-primary); }
  }
}

/* ====== 首屏 ====== */
.hero {
  position: relative;
  /* 首屏铺满一屏：大屏下蓝底不会中途结束而露出下面的浅色背景 */
  display: flex;
  align-items: center;
  justify-content: center;
  box-sizing: border-box;
  min-height: 100vh;
  padding: 104px 0 76px;
  background:
    radial-gradient(circle at 22% 12%, rgba(255, 255, 255, 0.32) 0, rgba(255, 255, 255, 0) 28%),
    radial-gradient(circle at 78% 20%, rgba(97, 184, 240, 0.28) 0, rgba(97, 184, 240, 0) 30%),
    linear-gradient(180deg, #2f97e8 0%, #1f78d4 48%, #135fbd 100%);
  overflow: hidden;
}
.hero-bg { position: absolute; inset: 0; pointer-events: none; }
.hero-grid {
  position: absolute; inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.09) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.08) 1px, transparent 1px);
  background-size: 92px 92px;
  mask-image: radial-gradient(circle at 50% 26%, #000 0%, transparent 82%);
  -webkit-mask-image: radial-gradient(circle at 50% 26%, #000 0%, transparent 82%);
}
.hero-glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(90px);
  opacity: .5;
}
.glow-1 { width: 460px; height: 460px; background: #9ed2ff; top: -140px; left: 6%; opacity: .38; }
.glow-2 { width: 380px; height: 380px; background: #5aa4ec; bottom: -160px; right: 8%; opacity: .42; }
.hero-content {
  position: relative;
  width: 100%;
  max-width: 1000px;
  margin: 0 auto;
  padding: 0 24px;
  box-sizing: border-box;
  text-align: center;
}
.hero-badge {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.95);
  background: rgba(255, 255, 255, 0.16);
  border: 1px solid rgba(255, 255, 255, 0.34);
  padding: 7px 18px;
  border-radius: 22px;
  margin-bottom: 26px;
}
.hero-title {
  font-size: 60px;
  font-weight: 800;
  letter-spacing: 4px;
  margin: 0 0 20px;
  background: linear-gradient(120deg, #ffffff 18%, #cfe8ff 55%, #ffffff 92%);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
}
.hero-subtitle {
  font-size: 19px;
  color: rgba(255, 255, 255, 0.94);
  margin: 0 0 14px;
  line-height: 1.8;
  em { font-style: normal; color: #ffe08a; font-weight: 600; }
}
.hero-desc {
  font-size: 15px;
  color: rgba(255, 255, 255, 0.78);
  line-height: 1.9;
  margin: 0 0 34px;
}
.hero-actions { display: flex; justify-content: center; gap: 16px; margin-bottom: 58px; }
.btn-main { padding: 12px 30px; font-size: 15px; }
.btn-ghost {
  padding: 12px 30px;
  font-size: 15px;
  background: transparent;
  color: rgba(255, 255, 255, 0.94);
  border-color: rgba(255, 255, 255, 0.42);
  &:hover { color: #fff; border-color: #fff; background: rgba(255, 255, 255, 0.14); }
}
.hero-stats {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 18px;
  padding: 26px 20px;
  background: rgba(255, 255, 255, 0.14);
  border: 1px solid rgba(255, 255, 255, 0.26);
  border-radius: 16px;
  backdrop-filter: blur(6px);
}
.stat-cell { text-align: center; }
.stat-num {
  font-size: 30px;
  font-weight: 700;
  color: #ffffff;
  line-height: 1.2;
  font-variant-numeric: tabular-nums;
  text-shadow: 0 2px 10px rgba(10, 60, 120, 0.28);
}
.stat-unit { font-size: 13px; color: rgba(255, 255, 255, 0.8); margin-left: 3px; font-weight: 400; }
.stat-label { font-size: 13px; color: rgba(255, 255, 255, 0.86); margin-top: 6px; }

/* ====== 核心功能 ====== */
.modules-section { background: #f6f8fc; }
.module-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 24px;
}
.module-card {
  background: #fff;
  border-radius: 14px;
  padding: 30px 26px;
  border: 1px solid #e8eef6;
  transition: transform .25s, box-shadow .25s, border-color .25s;
  &:hover {
    transform: translateY(-5px);
    box-shadow: 0 14px 32px rgba(16, 35, 61, 0.1);
    border-color: #cfe3f7;
  }
  h3 { font-size: 18px; font-weight: 700; margin: 18px 0 8px; color: #10233d; }
  .module-desc { font-size: 13px; color: #8494a8; margin: 0 0 16px; }
}
.module-icon {
  width: 48px; height: 48px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  i { font-size: 23px; color: #fff; }
}
.module-list {
  list-style: none;
  padding: 0;
  margin: 0;
  li {
    font-size: 13.5px;
    color: #52627a;
    line-height: 2;
    display: flex;
    align-items: center;
    gap: 7px;
    i { color: #38b26a; font-size: 12px; }
  }
}

/* ====== 阅卷流程 ====== */
.flow-section { background: #fff; }
.flow-wrap {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 18px;
}
.flow-item {
  display: flex;
  gap: 14px;
  padding: 22px 20px;
  background: #f7fafd;
  border: 1px solid #e8eef6;
  border-radius: 12px;
  transition: border-color .25s, background .25s;
  &:hover { border-color: #bcdcf7; background: #f2f8fe; }
}
.flow-index {
  flex-shrink: 0;
  width: 30px; height: 30px;
  border-radius: 50%;
  background: var(--c-primary);
  color: #fff;
  font-size: 14px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}
.flow-body {
  h4 { font-size: 15px; font-weight: 700; margin: 4px 0 6px; color: #10233d; }
  p { font-size: 13px; color: #64748b; line-height: 1.7; margin: 0; }
}

/* ====== 设计要点 ====== */
.design-section { background: #f6f8fc; }
.design-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 22px;
}
.design-card {
  background: #fff;
  border-radius: 14px;
  padding: 28px 24px;
  border: 1px solid #e8eef6;
  transition: transform .25s, box-shadow .25s;
  &:hover { transform: translateY(-4px); box-shadow: 0 12px 28px rgba(16, 35, 61, 0.09); }
  h4 { font-size: 16px; font-weight: 700; margin: 14px 0 8px; color: #10233d; }
  p { font-size: 13.5px; color: #64748b; line-height: 1.85; margin: 0; }
}
.design-icon {
  font-size: 26px;
  color: var(--c-primary);
  background: rgba(31, 120, 212, 0.1);
  width: 48px; height: 48px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
}

/* ====== CTA ====== */
.cta-section {
  padding: 76px 0;
  background: linear-gradient(135deg, #2b86dd 0%, #1f78d4 50%, #1668bd 100%);
  text-align: center;
  h2 { font-size: 30px; font-weight: 700; color: #fff; margin: 0 0 12px; }
  p { font-size: 15px; color: rgba(255, 255, 255, 0.82); margin: 0 0 30px; }
}

/* ====== 页脚 ====== */
.site-footer { background: #124f96; padding: 26px 0; }
.footer-inner {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.66);
  flex-wrap: wrap;
}
.footer-brand { color: #ffffff; font-weight: 600; }
.footer-sep { color: rgba(255, 255, 255, 0.3); }

/* ====== 响应式 ====== */
@media (max-width: 1100px) {
  .module-grid, .design-grid { grid-template-columns: repeat(2, 1fr); }
  .flow-wrap { grid-template-columns: repeat(2, 1fr); }
  .hero-stats { grid-template-columns: repeat(3, 1fr); }
}
@media (max-width: 768px) {
  .site-nav { display: none; }
  .hero-title { font-size: 38px; letter-spacing: 2px; }
  .hero-subtitle { font-size: 16px; }
  .module-grid, .design-grid, .flow-wrap { grid-template-columns: 1fr; }
  .hero-stats { grid-template-columns: repeat(2, 1fr); }
  .hero-actions { flex-direction: column; align-items: stretch; }
  .section { padding: 58px 0; }
}
</style>