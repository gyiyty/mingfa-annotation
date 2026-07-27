<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../stores/auth'
import { errorMessage } from '../api'

const auth = useAuthStore()
const router = useRouter()
const route = useRoute()
const loading = ref(false)
const form = reactive({ username: 'admin', password: 'Admin@12345' })

async function submit() {
  loading.value = true
  try {
    await auth.login(form.username, form.password)
    await router.replace((route.query.redirect as string) || '/dashboard')
  } catch (error) { ElMessage.error(errorMessage(error)) } finally { loading.value = false }
}
</script>
<template>
  <main class="login-page">
    <section class="login-panel">
      <div class="login-brand"><div class="brand-mark">法</div><div><strong>明法智标</strong><span>法律条文标注系统</span></div></div>
      <h1>登录工作空间</h1><p>使用分配的账号进入标注与审核流程</p>
      <el-form label-position="top" @submit.prevent="submit">
        <el-form-item label="用户名"><el-input v-model="form.username" autocomplete="username" /></el-form-item>
        <el-form-item label="密码"><el-input v-model="form.password" type="password" show-password autocomplete="current-password" @keyup.enter="submit" /></el-form-item>
        <el-button type="primary" :loading="loading" native-type="submit">登录</el-button>
      </el-form>
    </section>
    <section class="login-visual"><blockquote>逐条明法意，<br />协作铸可信。<cite>明法智标队 · 杨鹏程 / 陶盛</cite></blockquote></section>
  </main>
</template>
