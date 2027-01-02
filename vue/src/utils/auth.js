// 用户端 / 骑手端 / 管理端部署在同一个前端 origin 下，而浏览器按 origin 共享 localStorage。
// 三端如果共用同一组 key（token、system-user），后登录的端会覆盖前一个端的凭证，
// 其它标签页就会带着别的角色的 token 发请求（后端 @RequireRole 返回 403），
// 任一端触发 401 时还会把共享 key 清掉，把三端一起踢回登录页。
// 因此这里按「端」给凭证加命名空间，让三端可以在同一浏览器里同时保持登录。

export const PORTAL_FRONT = 'front'
export const PORTAL_DELIVERY = 'delivery'
export const PORTAL_MANAGER = 'manager'

const ROLE_TO_PORTAL = {
  '普通用户': PORTAL_FRONT,
  '外卖员': PORTAL_DELIVERY,
  '管理员': PORTAL_MANAGER,
}

export const tokenKey = (portal) => `token-${portal}`
export const userKey = (portal) => `system-user-${portal}`

// 登录返回的角色 → 所属的端
export const portalFromRole = (role) => ROLE_TO_PORTAL[role] || null

// 路由路径 → 所属的端；/login、/register 等公共页面返回 null
export const portalFromPath = (path) => {
  if (typeof path !== 'string') return null
  const pure = path.split(/[?#]/)[0]
  if (pure === '/front' || pure.startsWith('/front/')) return PORTAL_FRONT
  if (pure === '/delivery' || pure.startsWith('/delivery/')) return PORTAL_DELIVERY
  if (pure === '/manager' || pure.startsWith('/manager/')) return PORTAL_MANAGER
  return null
}

export const currentPortal = () => portalFromPath(window.location.pathname)

// 取当前端的 token；在 /login 等公共页返回 null
export const getToken = (portal = currentPortal()) => {
  return portal ? localStorage.getItem(tokenKey(portal)) : null
}

// 取当前端缓存的用户信息；公共页或未登录返回 {}
export const getUser = (portal = currentPortal()) => {
  if (!portal) return {}
  try {
    return JSON.parse(localStorage.getItem(userKey(portal)) || '{}') || {}
  } catch {
    return {}
  }
}

// 登录成功后把凭证写入角色所属的端（登录时路由还在 /login，不能靠路径判断）
export const setAuth = (portal, user, token) => {
  if (!portal) return
  clearLegacyAuth()
  localStorage.setItem(userKey(portal), JSON.stringify(user || {}))
  if (token) {
    localStorage.setItem(tokenKey(portal), token)
  }
}

// 修改个人信息后同步当前端的用户缓存
export const setUser = (user, portal = currentPortal()) => {
  if (!portal || !user) return
  localStorage.setItem(userKey(portal), JSON.stringify(user))
}

// 只清理指定端（默认当前端）的凭证，不影响同一浏览器的其它端
export const clearAuth = (portal = currentPortal()) => {
  if (!portal) return
  localStorage.removeItem(tokenKey(portal))
  localStorage.removeItem(userKey(portal))
}

// 当前端是否处于有效登录态：token 存在、用户存在、且角色与端匹配
export const isLoggedIn = (portal = currentPortal()) => {
  if (!portal) return false
  const token = getToken(portal)
  const user = getUser(portal)
  return !!token && !!user?.id && portalFromRole(user.role) === portal
}

// 旧版三端共用的无命名空间 key，启动/登录时清掉，避免残留凭证被另一角色误用
export const clearLegacyAuth = () => {
  localStorage.removeItem('token')
  localStorage.removeItem('system-user')
}
