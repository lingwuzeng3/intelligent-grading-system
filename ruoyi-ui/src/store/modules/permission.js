import auth from '@/plugins/auth'
import router, { constantRoutes, dynamicRoutes } from '@/router'
import { getRouters } from '@/api/menu'
import Layout from '@/layout/index'
import ParentView from '@/components/ParentView'
import InnerLink from '@/layout/components/InnerLink'

const permission = {
  state: {
    routes: [],
    addRoutes: [],
    defaultRoutes: [],
    topbarRouters: [],
    sidebarRouters: []
  },
  mutations: {
    SET_ROUTES: (state, routes) => {
      state.addRoutes = routes
      state.routes = constantRoutes.concat(routes)
    },
    SET_DEFAULT_ROUTES: (state, routes) => {
      state.defaultRoutes = constantRoutes.concat(routes)
    },
    SET_TOPBAR_ROUTES: (state, routes) => {
      state.topbarRouters = routes
    },
    SET_SIDEBAR_ROUTERS: (state, routes) => {
      state.sidebarRouters = routes
    },
  },
  actions: {
    // 生成路由
    GenerateRoutes({ commit }) {
      return new Promise(resolve => {
        // 向后端请求路由数据
        getRouters().then(res => {
          const sdata = JSON.parse(JSON.stringify(res.data))
          const rdata = JSON.parse(JSON.stringify(res.data))
          const sidebarRoutes = filterAsyncRouter(sdata)
          const rewriteRoutes = filterAsyncRouter(rdata, false, true)
          const asyncRoutes = filterDynamicRoutes(dynamicRoutes)
          ensureUniqueRouteNames(rewriteRoutes)
          markHidden3dRoutes(rewriteRoutes)
          rewriteRoutes.push({ path: '*', redirect: '/404', hidden: true })
          router.addRoutes(asyncRoutes)
          commit('SET_ROUTES', rewriteRoutes)
          commit('SET_SIDEBAR_ROUTERS', constantRoutes.concat(sidebarRoutes))
          commit('SET_DEFAULT_ROUTES', sidebarRoutes)
          commit('SET_TOPBAR_ROUTES', sidebarRoutes)
          resolve(rewriteRoutes)
        })
      })
    }
  }
}

// 遍历后台传来的路由字符串，转换为组件对象
function filterAsyncRouter(asyncRouterMap, lastRouter = false, type = false) {
  return asyncRouterMap.filter(route => {
    if (type && route.children) {
      route.children = filterChildren(route.children)
    }
    if (route.component) {
      // Layout ParentView 组件特殊处理
      if (route.component === 'Layout') {
        route.component = Layout
      } else if (route.component === 'ParentView') {
        route.component = ParentView
      } else if (route.component === 'InnerLink') {
        route.component = InnerLink
      } else {
        route.component = loadView(route.component)
      }
    }
    if (route.children != null && route.children && route.children.length) {
      route.children = filterAsyncRouter(route.children, route, type)
    } else {
      delete route['children']
      delete route['redirect']
    }
    return true
  })
}

function filterChildren(childrenMap, lastRouter = false) {
  var children = []
  childrenMap.forEach(el => {
    el.path = lastRouter ? lastRouter.path + '/' + el.path : el.path
    if (el.children && el.children.length && el.component === 'ParentView') {
      children = children.concat(filterChildren(el.children, el))
    } else {
      children.push(el)
    }
  })
  return children
}

function ensureUniqueRouteNames(routes) {
  const records = []
  collectNamedRoutes(routes, '', records)
  const counts = records.reduce((map, item) => {
    map[item.name] = (map[item.name] || 0) + 1
    return map
  }, {})
  const used = new Set(records.filter(item => counts[item.name] === 1).map(item => item.name))

  records.forEach(item => {
    if (counts[item.name] > 1) {
      item.route.name = uniqueRouteName(toRouteName(item.fullPath) || item.name, used)
    }
  })
}

function collectNamedRoutes(routes, parentPath, records) {
  routes.forEach(route => {
    const fullPath = resolveRoutePath(parentPath, route.path)
    if (route.name) {
      records.push({ route, name: route.name, fullPath })
    }
    if (route.children && route.children.length) {
      collectNamedRoutes(route.children, fullPath, records)
    }
  })
}

function resolveRoutePath(parentPath, routePath) {
  if (!routePath) {
    return parentPath || '/'
  }
  if (routePath.startsWith('/')) {
    return routePath
  }
  const base = parentPath && parentPath !== '/' ? parentPath : ''
  return `${base}/${routePath}`.replace(/\/+/g, '/')
}

function toRouteName(routePath) {
  return routePath
    .split('/')
    .filter(Boolean)
    .map(part => part.replace(/[^a-zA-Z0-9]+/g, ' '))
    .map(part => part.split(' ').filter(Boolean).map(word => word.charAt(0).toUpperCase() + word.slice(1)).join(''))
    .join('')
}

function uniqueRouteName(baseName, used) {
  let name = baseName
  let index = 2
  while (used.has(name)) {
    name = `${baseName}${index}`
    index += 1
  }
  used.add(name)
  return name
}

// 标记3D隐藏路由：面包屑显示父菜单名，标签页不生成tag
// 内联框架模式：外层 path='/' (Layout)，子路由 path='irrigation3d' 等
const HIDDEN_3D_CHILD_PATHS = ['irrigation3d', 'pest3d', 'soil3d']
function markHidden3dRoutes(routes) {
  routes.forEach(route => {
    if (route.children && route.children.length) {
      route.children.forEach(child => {
        if (child.path && HIDDEN_3D_CHILD_PATHS.includes(child.path)) {
          // 外层 Layout 路由设置标题（面包屑用）
          if (!route.meta) route.meta = {}
          route.meta.title = '农田数字地图'
          // 子路由：隐藏标签、隐藏面包屑项
          if (!child.meta) child.meta = {}
          child.meta.title = '农田数字地图'
          child.meta.hiddenTag = true
          child.meta.breadcrumb = false
        }
      })
      markHidden3dRoutes(route.children)
    }
  })
}

// 动态路由遍历，验证是否具备权限
export function filterDynamicRoutes(routes) {
  const res = []
  routes.forEach(route => {
    if (route.permissions) {
      if (auth.hasPermiOr(route.permissions)) {
        res.push(route)
      }
    } else if (route.roles) {
      if (auth.hasRoleOr(route.roles)) {
        res.push(route)
      }
    }
  })
  return res
}

export const loadView = (view) => {
  if (process.env.NODE_ENV === 'development') {
    return (resolve) => require([`@/views/${view}`], resolve)
  } else {
    // 使用 import 实现生产环境的路由懒加载
    return () => import(`@/views/${view}`)
  }
}

export default permission
