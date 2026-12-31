const fs = require('fs')
const path = require('path')
const cp = require('child_process')

const root = process.argv[2] || path.join(__dirname, '..')
const tmpDir = path.join(require('os').tmpdir(), 'appcheck')
fs.rmSync(tmpDir, { recursive: true, force: true })
fs.mkdirSync(tmpDir, { recursive: true })

const problems = []
const warnings = []

// 1) pages.json
let pagesJson
try {
  pagesJson = JSON.parse(fs.readFileSync(path.join(root, 'pages.json'), 'utf8').replace(/^\uFEFF/, ''))
} catch (e) {
  console.log('pages.json 解析失败: ' + e.message)
  process.exit(1)
}

const declared = []
pagesJson.pages.forEach(p => {
  declared.push(p.path)
  if (!fs.existsSync(path.join(root, p.path + '.vue'))) {
    problems.push('缺少页面文件: ' + p.path + '.vue')
  }
})
;(pagesJson.tabBar && pagesJson.tabBar.list || []).forEach(t => {
  if (declared.indexOf(t.pagePath) === -1) problems.push('tabBar 指向未注册页面: ' + t.pagePath)
})

// 2) 全量文件
function walk(dir, out) {
  fs.readdirSync(dir, { withFileTypes: true }).forEach(d => {
    const full = path.join(dir, d.name)
    if (d.isDirectory()) {
      if (d.name === 'uni_modules' || d.name === 'node_modules' || d.name === '.git') return
      walk(full, out)
    } else if (/\.(vue|js)$/.test(d.name)) {
      out.push(full)
    }
  })
  return out
}
const files = walk(root, [])

// 3) import 解析
const importRe = /from\s+['"](@\/[^'"]+)['"]/g
files.forEach(file => {
  const text = fs.readFileSync(file, 'utf8')
  let m
  while ((m = importRe.exec(text))) {
    const rel = m[1].replace(/^@\//, '')
    const candidates = [rel, rel + '.js', rel + '.vue', rel + '/index.js', rel + '/index.vue']
    if (!candidates.some(c => fs.existsSync(path.join(root, c)))) {
      problems.push('import 未解析: ' + m[1] + '  (' + path.relative(root, file) + ')')
    }
  }
})

// 4) script 语法
let checked = 0
files.filter(f => f.endsWith('.vue')).forEach(file => {
  const text = fs.readFileSync(file, 'utf8')
  const match = text.match(/<script[^>]*>([\s\S]*?)<\/script>/)
  if (!match) {
    warnings.push('无 script 块: ' + path.relative(root, file))
    return
  }
  const tmp = path.join(tmpDir, 'check_' + (checked++) + '.mjs')
  fs.writeFileSync(tmp, match[1], 'utf8')
  try {
    cp.execFileSync(process.execPath, ['--check', tmp], { stdio: 'pipe' })
  } catch (e) {
    problems.push('脚本语法错误: ' + path.relative(root, file) + '\n' + String(e.stderr || e.message).split('\n').slice(0, 6).join('\n'))
  }
})

// 5) 纯 js 语法
files.filter(f => f.endsWith('.js') && !f.includes('uni_modules')).forEach(file => {
  try {
    cp.execFileSync(process.execPath, ['--check', file], { stdio: 'pipe' })
  } catch (e) {
    problems.push('js 语法错误: ' + path.relative(root, file) + '\n' + String(e.stderr || e.message).split('\n').slice(0, 6).join('\n'))
  }
})

console.log('页面声明: ' + declared.length + '，文件遍历: ' + files.length + '，脚本检查: ' + checked)
if (warnings.length) console.log('\n[warn]\n' + warnings.join('\n'))
if (problems.length) {
  console.log('\n[problem] ' + problems.length + ' 项\n' + problems.join('\n'))
  process.exitCode = 2
} else {
  console.log('\n全部通过：页面齐全、import 可解析、脚本语法正确')
}
