<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { DataAnalysis, Document, EditPen, House, Lock, Search, Setting, User, Fold, Expand } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const collapsed = ref(false)
const menu = computed(() => [
  { path: '/dashboard', label: '工作台', icon: House },
  ...(auth.isAdmin ? [{ path: '/users', label: '用户管理', icon: User }] : []),
  { path: '/laws', label: '法律条文', icon: Document },
  { path: '/search', label: '全文检索', icon: Search },
  ...(auth.isAdmin ? [{ path: '/schemas', label: '标注模板', icon: Setting }] : []),
  { path: '/tasks', label: '标注任务', icon: EditPen },
  ...(auth.isAdmin ? [{ path: '/audit', label: '审计日志', icon: DataAnalysis }] : []),
])

async function logout() { await auth.logout(); await router.replace('/login') }
</script>

<template>
  <el-container class="app-shell">
    <el-aside :width="collapsed ? '64px' : '216px'" class="sidebar">
      <div class="brand" :class="{ compact: collapsed }">
        <div class="brand-mark">法</div>
        <div v-if="!collapsed"><strong>明法智标</strong><small>LEGAL ANNOTATION</small></div>
      </div>
      <el-menu :default-active="route.path" router :collapse="collapsed" :collapse-transition="false">
        <el-menu-item v-for="item in menu" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon><template #title>{{ item.label }}</template>
        </el-menu-item>
      </el-menu>
      <button class="collapse-button" :title="collapsed ? '展开导航' : '收起导航'" @click="collapsed = !collapsed">
        <el-icon><Expand v-if="collapsed" /><Fold v-else /></el-icon>
      </button>
    </el-aside>
    <el-container>
      <el-header class="topbar">
        <div class="topbar-context">逐条明法意，协作铸可信</div>
        <el-dropdown trigger="click">
          <button class="user-menu"><span class="avatar">{{ auth.principal?.displayName.slice(0, 1) }}</span><span>{{ auth.principal?.displayName }}</span></button>
          <template #dropdown><el-dropdown-menu>
            <el-dropdown-item @click="router.push('/profile')"><el-icon><Lock /></el-icon>账号安全</el-dropdown-item>
            <el-dropdown-item divided @click="logout">退出登录</el-dropdown-item>
          </el-dropdown-menu></template>
        </el-dropdown>
      </el-header>
      <el-main class="main-content"><router-view /></el-main>
    </el-container>
  </el-container>
</template>
