import {createRouter, createWebHistory} from 'vue-router'
import { ElMessage } from 'element-plus'
import { isLoggedIn, portalFromPath } from '@/utils/auth'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    { path: '/', redirect: '/login' },
    {
      path: '/manager',
      component: () => import('@/views/Manager.vue'),
      redirect: '/manager/home',
      children: [
        { path: 'home', component: () => import('@/views/manager/Home.vue')},
        { path: 'admin', component: () => import('@/views/manager/Admin.vue')},
        { path: 'user', component: () => import('@/views/manager/User.vue')},
        { path: 'person', component: () => import('@/views/manager/Person.vue')},
        { path: 'password', component: () => import('@/views/manager/Password.vue')},
        { path: 'category', component: () => import('@/views/manager/Category.vue')},
        { path: 'goods', component: () => import('@/views/manager/Goods.vue')},
        { path: 'seckill', component: () => import('@/views/manager/Seckill.vue')},
        { path: 'carousel', component: () => import('@/views/manager/Carousel.vue')},
        { path: 'collect', component: () => import('@/views/manager/Collect.vue')},
        { path: 'recharge', component: () => import('@/views/manager/Recharge.vue')},
        { path: 'orders', component: () => import('@/views/manager/Orders.vue')},
        { path: 'comment', component: () => import('@/views/manager/Comment.vue')},
        { path: 'dataManager', component: () => import('@/views/manager/DataManager.vue')},
        { path: 'delivery', component: () => import('@/views/manager/Delivery.vue')},
      ]
    },
    {
      path: '/front',
      component: () => import('@/views/Front.vue'),
      redirect: '/front/home',
      children: [
        { path: 'home', component: () => import('@/views/front/Home.vue')},
        { path: 'person', component: () => import('@/views/front/Person.vue') },
        { path: 'password', component: () => import('@/views/front/Password.vue') },
        { path: 'goods', component: () => import('@/views/front/Goods.vue') },
        { path: 'goodsDetail', component: () => import('@/views/front/GoodsDetail.vue') },
        { path: 'userCollect', component: () => import('@/views/front/UserCollect.vue') },
        { path: 'seckill', component: () => import('@/views/front/Seckill.vue') },
        { path: 'userRecharge', component: () => import('@/views/front/UserRecharge.vue') },
        { path: 'cart', component: () => import('@/views/front/Cart.vue') },
        { path: 'userOrders', component: () => import('@/views/front/UserOrders.vue') },
        { path: 'userComment', component: () => import('@/views/front/UserComment.vue') },
        { path: 'myAddress', component: () => import('@/views/front/MyAddress.vue') }
      ]
    },
    {
      path: '/delivery',
      component: () => import('@/views/Delivery.vue'),
      redirect: '/delivery/home',
      children: [
        { path: 'home', component: () => import('@/views/delivery/Home.vue')},
        { path: 'pending', component: () => import('@/views/delivery/Pending.vue')},
        { path: 'delivering', component: () => import('@/views/delivery/Delivering.vue')},
        { path: 'completed', component: () => import('@/views/delivery/Completed.vue')},
        { path: 'person', component: () => import('@/views/delivery/Person.vue')},
        { path: 'password', component: () => import('@/views/delivery/Password.vue')},
      ]
    },
    { path: '/login', component: () => import('@/views/Login.vue') },
    { path: '/register', component: () => import('@/views/Register.vue') }
  ]
})

// 三角色守卫：每个端只认自己命名空间下的 token / 用户（角色必须与该端匹配），
// 避免 A 端账号直接敲 B 端 / 管理端地址时串台进入。
router.beforeEach((to) => {
  const portal = portalFromPath(to.path)
  // /login、/register 等公共页与根路径重定向不做校验
  if (!portal) return true
  if (!isLoggedIn(portal)) {
    ElMessage.warning('请先登录')
    return { path: '/login' }
  }
  return true
})

export default router
