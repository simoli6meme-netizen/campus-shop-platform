import { ElMessage } from 'element-plus'
import router from '../router'
import axios from "axios";
import { clearAuth, getToken, portalFromPath } from "./auth";

// 开发环境走 Vite proxy 的相对路径 /api，避免手机端 Mixed Content 和 localhost 不可达
// 生产环境（打包后）用 .env.production 里的 VITE_BASE_URL 指向真实 API 地址
const baseURL = import.meta.env.DEV
    ? '/api'
    : (import.meta.env.VITE_BASE_URL || '/api')

const request = axios.create({
    baseURL,
    timeout: 30000  // 后台接口超时时间设置
})

// request 拦截器
// 可以自请求发送前对请求做一些处理
request.interceptors.request.use(config => {
    config.headers['Content-Type'] = 'application/json;charset=utf-8';
    // 三端各自独立存 token：按当前页面所属的端取，避免用户端带着骑手/管理员的凭证请求
    const portal = portalFromPath(window.location.pathname)
    config.__portal = portal
    // JWT：统一携带 token，后端拦截器解析后做身份与角色校验
    const token = getToken(portal)
    if (token) {
        config.headers['Authorization'] = 'Bearer ' + token
    }
    return config
}, error => {
    return Promise.reject(error)
});

// response 拦截器
// 可以在接口响应后统一处理结果
request.interceptors.response.use(
    response => {
        let res = response.data;
        // 如果是返回的文件
        if (response.config.responseType === 'blob') {
            return res
        }
        // 兼容服务端返回的字符串数据
        if (typeof res === 'string') {
            res = res ? JSON.parse(res) : res
        }
        // 登录过期：只清当前端的凭证并回登录页，不能波及其它已登录的端
        if (res && res.code === '401') {
            const portal = response.config.__portal || portalFromPath(window.location.pathname)
            clearAuth(portal)
            ElMessage.error(res.msg || '登录已过期，请重新登录');
            // 只有当前页面还停留在该端时才跳登录，避免旧请求把别的端也带走
            if (!portal || portalFromPath(window.location.pathname) === portal) {
                router.push("/login")
            }
            return res
        }
        // 角色权限不足：只提示，不跳登录页
        if (res && res.code === '403') {
            ElMessage.error(res.msg || '无权限访问该功能')
            return res
        }
        return res;
    },
    error => {
        console.log('err' + error)
        return Promise.reject(error)
    }
)

export default request
