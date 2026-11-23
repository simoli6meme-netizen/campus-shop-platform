import { ElMessage } from 'element-plus'
import router from '../router'
import axios from "axios";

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
    // JWT：统一携带 token，后端拦截器解析后做身份与角色校验
    const token = localStorage.getItem('token')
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
        // 登录过期：清凭证并跳登录页
        if (res && res.code === '401') {
            localStorage.removeItem('token')
            localStorage.removeItem('system-user')
            ElMessage.error(res.msg || '登录已过期，请重新登录');
            router.push("/login")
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