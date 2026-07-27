import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from './stores/auth'
import LoginView from './views/LoginView.vue'
import AppShell from './components/AppShell.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', name: 'login', component: LoginView },
    {
      path: '/', component: AppShell,
      children: [
        { path: '', redirect: '/dashboard' },
        { path: 'dashboard', component: () => import('./views/DashboardView.vue') },
        { path: 'users', component: () => import('./views/UsersView.vue'), meta: { admin: true } },
        { path: 'laws', component: () => import('./views/LawsView.vue') },
        { path: 'search', component: () => import('./views/SearchView.vue') },
        { path: 'schemas', component: () => import('./views/SchemasView.vue'), meta: { admin: true } },
        { path: 'tasks', component: () => import('./views/TasksView.vue') },
        { path: 'tasks/:id/workbench', component: () => import('./views/WorkbenchView.vue') },
        { path: 'audit', component: () => import('./views/AuditView.vue'), meta: { admin: true } },
        { path: 'profile', component: () => import('./views/ProfileView.vue') },
      ],
    },
  ],
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()
  if (!auth.initialized) await auth.bootstrap()
  if (to.name !== 'login' && !auth.authenticated) return { name: 'login', query: { redirect: to.fullPath } }
  if (to.name === 'login' && auth.authenticated) return '/dashboard'
  if (auth.principal?.mustChangePassword && to.path !== '/profile') return '/profile'
  if (to.meta.admin && !auth.isAdmin) return '/dashboard'
})

export default router
