// Vue CLI 4 / Webpack 4 不能解析新版 Cesium Source 中的 import.meta。
// Cesium 的 Build 产物由 public/index.html 先行加载，这里只转出浏览器全局对象。
const Cesium = window.Cesium

if (!Cesium) {
  throw new Error(
    'Cesium 未加载：请先运行 npm run copy:cesium，并在 public/index.html 中引入 /cesium/Cesium.js'
  )
}

export { Cesium }
export default Cesium
