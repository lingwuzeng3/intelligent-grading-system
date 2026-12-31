<template>
  <div class="flow-page">
    <!-- 操作流程 -->
    <section class="flow-body">
      <div class="flow-title">
        <span class="flow-title-bar" />
        <h2>操作流程</h2>
        <span class="flow-title-tip">{{ stageCount }} 个步骤 · 按顺序推进</span>
      </div>

      <div v-if="!stages.length && !fallbackGroups.length" class="flow-empty">
        <i class="el-icon-warning-outline" />
        <p>当前账号没有可用的阅卷菜单，请联系管理员分配角色权限。</p>
      </div>

      <div v-else-if="!stages.length" class="flow-fallback">
        <p class="flow-fallback-tip">未匹配到预设流程标题，下面是当前账号可见的全部菜单：</p>
        <div v-for="group in fallbackGroups" :key="group.title" class="fallback-group">
          <span class="fallback-title">{{ group.title }}</span>
          <span
            v-for="menu in group.menus"
            :key="menu.path"
            class="stage-link"
            @click="go(menu.path)"
          >{{ menu.title }}</span>
        </div>
      </div>

      <div v-else class="flow-track-wrap">
        <div class="flow-track" :style="{ '--node-count': stages.length }">
          <div
            v-for="(stage, index) in stages"
            :key="stage.key"
            class="flow-node"
            :style="stageTint(stage)"
            @click="go(stage.path)"
          >
            <div class="node-dot">
              <i :class="stage.icon" class="node-icon" />
              <span class="node-no">{{ index + 1 }}</span>
            </div>
            <div class="node-title">{{ stage.title }}</div>
            <div class="node-meta">
              {{ stage.menus.length > 1 ? stage.menus.length + ' 个页面' : stage.entryTitle }}
            </div>
            <div class="node-entry">进入 <i class="el-icon-right" /></div>
          </div>
        </div>
      </div>

      <!-- 各步骤入口明细 -->
      <div v-if="stages.length" class="flow-grid">
        <div
          v-for="(stage, index) in stages"
          :key="'card-' + stage.key"
          class="stage-card"
          :style="stageTint(stage)"
          @click="go(stage.path)"
        >
          <div class="stage-head">
            <span class="stage-no">{{ index + 1 }}</span>
            <i :class="stage.icon" class="stage-icon" />
            <span class="stage-title">{{ stage.title }}</span>
          </div>
          <p class="stage-desc">{{ stage.desc }}</p>
          <div class="stage-links">
            <span
              v-for="menu in stage.menus"
              :key="menu.path"
              class="stage-link"
              @click.stop="go(menu.path)"
            >{{ menu.title }}</span>
          </div>
          <div class="stage-foot">
            <span>进入「{{ stage.entryTitle }}」</span>
            <i class="el-icon-right" />
          </div>
        </div>
      </div>

      <div class="flow-note">
        <i class="el-icon-info" />
        <div>
          <p>第 4 步「答题卡标定」依赖第 2、3 步的试卷与考试科目；没有模板，第 5 步扫描时无法定位题块。</p>
          <p>这里只按菜单权限过滤步骤；新增、导入、删除等按钮权限仍以角色配置为准。</p>
        </div>
      </div>
    </section>
  </div>
</template>

<script>
// 每个阶段的主题色：color 主色，soft 浅底色，shadow 悬停阴影
const PALETTE = [
  { color: '#2f6fed', soft: '#e9f0ff', shadow: 'rgba(47, 111, 237, 0.24)' },
  { color: '#0ea5a4', soft: '#e2f7f6', shadow: 'rgba(14, 165, 164, 0.24)' },
  { color: '#f08c2e', soft: '#fdf0e1', shadow: 'rgba(240, 140, 46, 0.24)' },
  { color: '#7b61ff', soft: '#efeaff', shadow: 'rgba(123, 97, 255, 0.24)' },
  { color: '#e8467c', soft: '#fde9f1', shadow: 'rgba(232, 70, 124, 0.24)' },
  { color: '#12a86e', soft: '#e3f7ee', shadow: 'rgba(18, 168, 110, 0.24)' },
  { color: '#d99e0b', soft: '#fcf4e0', shadow: 'rgba(217, 158, 11, 0.24)' }
]

// 流程阶段定义：dirKeywords 命中一级目录，menuKeywords 命中页面菜单标题
const STAGE_DEFS = [
  {
    key: 'base',
    title: '建基础数据',
    icon: 'el-icon-office-building',
    desc: '维护学校、年级、班级、科目、教师与学生名单，后续考试、阅卷与成绩都挂在这套档案上。',
    dirKeywords: ['基础', '教学', '组织', '学校'],
    menuKeywords: []
  },
  {
    key: 'exam',
    title: '安排考试',
    icon: 'el-icon-date',
    desc: '建考试、配考试科目、指定参考班级与考场，最后做学生参考登记，形成可扫描的名单。',
    dirKeywords: ['考试', '考场'],
    menuKeywords: []
  },
  {
    key: 'paper',
    title: '组卷与题库',
    icon: 'el-icon-document',
    desc: '先建试卷模板，再录入题目；支持导入 Word/PDF 试卷自动拆题，识别不准可再手工修正。',
    dirKeywords: ['试卷', '题目', '题库'],
    menuKeywords: ['试卷模板', '题目管理']
  },
  {
    key: 'template',
    title: '答题卡标定',
    icon: 'el-icon-crop',
    desc: '上传空白答题卡样图，标定位点、题块与姓名/考号区；正反面可放在同一模板里分页标注。',
    menuKeywords: ['答题卡模板', '标定']
  },
  {
    key: 'scan',
    title: '扫描与识别',
    icon: 'el-icon-camera',
    desc: '上传或拍照学生答题卡，系统按模板做几何矫正、客观题自动判分，异常卷进入识别结果人工处理。',
    menuKeywords: ['扫描', '识别']
  },
  {
    key: 'review',
    title: '分工与阅卷',
    icon: 'el-icon-edit-outline',
    desc: '按题组建评卷组并生成阅卷任务，教师在线打分、双评仲裁与复核；切割图只显示本人负责的题。',
    menuKeywords: ['分工', '任务', '评阅', '复核', '工作台']
  },
  {
    key: 'score',
    title: '成绩与分析',
    icon: 'el-icon-data-line',
    desc: '汇总客观与主观成绩、刷新排名，查看班级成绩分析与等级分布，并支持导出。',
    dirKeywords: ['成绩', '统计', '分析'],
    menuKeywords: ['成绩']
  }
]

export default {
  name: 'Index',
  computed: {
    /** 当前账号可见的全部菜单（扁平化，路径已拼成绝对地址） */
    flatMenus() {
      return this.flattenRoutes(this.$store.getters.sidebarRouters || [], '', '')
    },
    /** 按阶段聚合后的流程 */
    stages() {
      const result = []
      STAGE_DEFS.forEach(def => {
        const dirKeys = def.dirKeywords || []
        const menuKeys = def.menuKeywords || []
        const hit = this.flatMenus.filter(menu => {
          const byDir = dirKeys.length > 0 && dirKeys.some(k => (menu.dir || '').indexOf(k) >= 0)
          const byMenu = menuKeys.length > 0 && menuKeys.some(k => (menu.title || '').indexOf(k) >= 0)
          return byDir || byMenu
        })
        const menus = this.uniqueByPath(hit)
        if (!menus.length) return
        const tint = PALETTE[result.length % PALETTE.length]
        result.push({
          key: def.key,
          title: def.title,
          icon: def.icon,
          desc: def.desc,
          menus,
          path: menus[0].path,
          entryTitle: menus[0].title,
          color: tint.color,
          soft: tint.soft,
          shadow: tint.shadow
        })
      })
      return result
    },
    stageCount() {
      return this.stages.length
    },
    /** 兜底：阶段标题与菜单标题完全对不上时，按一级目录分组展示全部菜单 */
    fallbackGroups() {
      if (this.stages.length) return []
      const groups = []
      const index = {}
      this.flatMenus.forEach(menu => {
        const key = menu.dir || '其他'
        if (index[key] === undefined) {
          index[key] = groups.length
          groups.push({ title: key, menus: [] })
        }
        groups[index[key]].menus.push(menu)
      })
      return groups
    }
  },
  methods: {
    /** 把阶段主题色转成 CSS 变量，供卡片内部样式复用 */
    stageTint(stage) {
      return {
        '--stage-color': stage.color,
        '--stage-soft': stage.soft,
        '--stage-shadow': stage.shadow
      }
    },
    /** 递归扁平化动态菜单：跳过隐藏项，只保留有标题的页面 */
    flattenRoutes(routes, parentTitle, parentPath) {
      const list = []
      ;(routes || []).forEach(route => {
        if (!route || route.hidden) return
        const title = (route.meta && route.meta.title) || ''
        const path = this.joinPath(parentPath, route.path)
        const children = route.children || []
        if (children.length) {
          list.push(...this.flattenRoutes(children, title || parentTitle, path))
        } else if (title && !/^https?:\/\//.test(path)) {
          list.push({ title, path, dir: parentTitle })
        }
      })
      return list
    },
    joinPath(base, path) {
      if (!path) return base || '/'
      if (/^https?:\/\//.test(path)) return path
      if (path.charAt(0) === '/') return path
      const prefix = base && base !== '/' ? base.replace(/\/+$/, '') : ''
      return (prefix + '/' + path).replace(/\/{2,}/g, '/')
    },
    uniqueByPath(menus) {
      const seen = {}
      return menus.filter(menu => {
        if (seen[menu.path]) return false
        seen[menu.path] = true
        return true
      })
    },
    go(path) {
      if (!path) return
      if (path === this.$route.path) return
      this.$router.push(path).catch(() => {})
    }
  }
}
</script>

<style scoped>
.flow-page {
  padding: 16px 18px 28px;
  background: linear-gradient(180deg, #e8f0fe 0%, #f4f7ff 340px, #f6f8fc 100%);
  min-height: calc(100vh - 84px);
  box-sizing: border-box;
}

/* 流程区 */
.flow-body {
  margin-top: 0;
  padding: 20px 24px 24px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 4px 18px rgba(30, 58, 138, 0.06);
}
.flow-title {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 18px;
}
.flow-title-bar {
  width: 4px;
  height: 18px;
  border-radius: 2px;
  background: linear-gradient(180deg, #2f6fed, #7b61ff 52%, #e8467c);
}
.flow-title h2 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: #1f2d3d;
}
.flow-title-tip {
  font-size: 12px;
  color: #8a94a6;
}
.flow-empty {
  padding: 42px 0;
  text-align: center;
  color: #8a94a6;
}
.flow-empty i {
  font-size: 30px;
  color: #c6cedb;
}
.flow-empty p {
  margin: 10px 0 0;
  font-size: 13px;
}
.flow-fallback {
  padding: 6px 0;
}
.flow-fallback-tip {
  margin: 0 0 10px;
  font-size: 12.5px;
  color: #8a94a6;
}
.fallback-group {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  padding: 10px 0;
  border-bottom: 1px dashed #eef2f9;
}
.fallback-group:last-child {
  border-bottom: none;
}
.fallback-title {
  min-width: 96px;
  font-size: 13px;
  font-weight: 600;
  color: #1f2d3d;
}
/* 横向流程条：一条渐变主线串起 7 个彩色节点 */
.flow-track-wrap {
  overflow-x: auto;
  padding: 4px 0 2px;
}
.flow-track {
  position: relative;
  display: flex;
  align-items: flex-start;
  min-width: 900px;
  padding: 10px 0 4px;
}
.flow-track::before {
  content: '';
  position: absolute;
  left: calc(100% / var(--node-count, 7) / 2);
  right: calc(100% / var(--node-count, 7) / 2);
  top: 39px;
  height: 2px;
  border-radius: 2px;
  background: linear-gradient(90deg, #2f6fed 0%, #0ea5a4 17%, #f08c2e 33%, #7b61ff 50%, #e8467c 67%, #12a86e 83%, #d99e0b 100%);
  opacity: 0.5;
}
.flow-node {
  position: relative;
  flex: 1 1 0;
  min-width: 0;
  padding: 0 10px;
  text-align: center;
  cursor: pointer;
}
.node-dot {
  position: relative;
  z-index: 1;
  width: 58px;
  height: 58px;
  margin: 0 auto 12px;
  border-radius: 50%;
  background: var(--stage-color, #2450b8);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 8px 18px var(--stage-shadow, rgba(36, 80, 184, 0.22)), inset 0 -2px 6px rgba(0, 0, 0, 0.14);
  transition: transform 0.18s ease, box-shadow 0.18s ease;
}
.node-icon {
  font-size: 24px;
}
.node-no {
  position: absolute;
  right: -3px;
  top: -3px;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  background: #fff;
  color: var(--stage-color, #2450b8);
  font-size: 11px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.16);
}
.node-title {
  font-size: 14px;
  font-weight: 600;
  color: #1f2d3d;
  white-space: nowrap;
}
.node-meta {
  margin-top: 4px;
  font-size: 11.5px;
  font-weight: 500;
  color: var(--stage-color, #3a6bbf);
}
.node-desc {
  margin: 8px 0 0;
  height: 61px;
  font-size: 12px;
  line-height: 1.7;
  color: #7c8798;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.node-entry {
  height: 18px;
  margin-top: 6px;
  font-size: 12px;
  color: var(--stage-color, #2450b8);
  opacity: 0;
  transform: translateY(-2px);
  transition: opacity 0.18s ease, transform 0.18s ease;
}
.flow-node:hover .node-dot {
  transform: translateY(-4px) scale(1.06);
  box-shadow: 0 18px 28px var(--stage-shadow, rgba(36, 80, 184, 0.16)), inset 0 -2px 6px rgba(0, 0, 0, 0.14);
}
.flow-node:hover .node-entry {
  opacity: 1;
  transform: translateY(0);
}
/* 各步骤入口卡片 */
.flow-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 14px;
  margin-top: 20px;
  padding-top: 18px;
  border-top: 1px dashed #e8eef8;
}
.stage-card {
  position: relative;
  overflow: hidden;
  padding: 16px 18px 14px;
  border-radius: 14px;
  border: 1px solid #e8eef8;
  border-top: 3px solid var(--stage-color, #dbe6f7);
  background:
    radial-gradient(circle at 106% -14%, var(--stage-soft, #f1f5fd) 0, rgba(255, 255, 255, 0) 136px),
    linear-gradient(180deg, var(--stage-soft, #fbfdff) 0%, #ffffff 58%);
  cursor: pointer;
  transition: transform 0.18s ease, box-shadow 0.18s ease, border-color 0.18s ease;
}
.stage-card:hover {
  transform: translateY(-4px);
  border-color: var(--stage-color, #2450b8);
  box-shadow: 0 16px 30px var(--stage-shadow, rgba(36, 80, 184, 0.16));
}
.stage-head {
  position: relative;
  display: flex;
  align-items: center;
  gap: 10px;
}
.stage-no {
  width: 22px;
  height: 22px;
  border-radius: 50%;
  background: var(--stage-color, #2450b8);
  color: #fff;
  box-shadow: 0 3px 8px var(--stage-shadow, rgba(36, 80, 184, 0.18));
  font-size: 12px;
  font-weight: 600;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.stage-icon {
  font-size: 16px;
  color: var(--stage-color, #2450b8);
}
.stage-title {
  font-size: 15px;
  font-weight: 600;
  color: #1f2d3d;
}
.stage-desc {
  margin: 10px 0 12px;
  font-size: 12.5px;
  line-height: 1.75;
  color: #6b7688;
  min-height: 44px;
}
.stage-links {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 12px;
}
.stage-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-top: 10px;
  border-top: 1px dashed #e8eef8;
  font-size: 12px;
  color: var(--stage-color, #2450b8);
}
.stage-link {
  padding: 3px 10px;
  border-radius: 12px;
  background: #fff;
  color: var(--stage-color, #3a6bbf);
  border: 1px solid var(--stage-soft, #e8eef8);
  font-size: 12px;
  font-weight: 500;
  transition: background 0.16s, color 0.16s, border-color 0.16s;
}
.stage-link:hover {
  background: var(--stage-color, #2450b8);
  border-color: var(--stage-color, #2450b8);
  color: #fff;
}

/* 底部说明 */
.flow-note {
  display: flex;
  gap: 10px;
  margin-top: 18px;
  padding: 12px 16px;
  border-radius: 10px;
  background: linear-gradient(90deg, #f3f0ff 0%, #f6f9ff 46%, #f2fdfa 100%);
  border-left: 3px solid #7b61ff;
  color: #5b667a;
}
.flow-note i {
  color: #7b61ff;
  font-size: 15px;
  line-height: 1.6;
}
.flow-note p {
  margin: 0;
  font-size: 12.5px;
  line-height: 1.85;
}
.flow-note p + p {
  margin-top: 4px;
}

@media (max-width: 768px) {
  .flow-page {
    padding: 12px;
  }
  .flow-body {
    padding: 16px;
  }
  .flow-grid {
    grid-template-columns: 1fr;
  }
  .flow-track {
    min-width: 760px;
  }
  .node-dot {
    width: 50px;
    height: 50px;
  }
  .node-icon {
    font-size: 21px;
  }
}
</style>
