/* eslint-disable no-console */
const fs = require('fs')
const path = require('path')

const projectRoot = path.resolve(__dirname, '..')
const sourceDir = path.join(projectRoot, 'node_modules', 'cesium', 'Build', 'Cesium')
const targetDir = path.join(projectRoot, 'public', 'cesium')

if (!fs.existsSync(sourceDir)) {
  console.error('[Cesium] 未找到: ' + sourceDir)
  console.error('[Cesium] 请先在 ruoyi-ui 目录执行 npm install。')
  process.exit(1)
}

if (typeof fs.cpSync !== 'function') {
  console.error('[Cesium] 当前 Node.js 版本过低，请使用 Node.js 16 或更高版本。')
  process.exit(1)
}

fs.mkdirSync(targetDir, { recursive: true })
fs.cpSync(sourceDir, targetDir, { recursive: true, force: true })

console.log('[Cesium] 已复制 Build/Cesium -> public/cesium')
console.log('[Cesium] 入口文件: ' + path.join(targetDir, 'Cesium.js'))
