<script setup lang="ts">
import { reactive } from 'vue'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../stores/auth'
import { errorMessage } from '../api'
import PageHeader from '../components/PageHeader.vue'
const auth=useAuthStore();const form=reactive({oldPassword:'',newPassword:'',confirm:''})
async function save(){if(form.newPassword!==form.confirm)return ElMessage.warning('两次输入的新密码不一致');try{await auth.changePassword(form.oldPassword,form.newPassword);Object.assign(form,{oldPassword:'',newPassword:'',confirm:''});ElMessage.success('密码已更新')}catch(e){ElMessage.error(errorMessage(e))}}
</script>
<template><PageHeader title="账号安全" description="修改登录密码并查看当前身份"/><section class="surface panel" style="max-width:620px"><el-descriptions :column="2" border><el-descriptions-item label="用户名">{{auth.principal?.username}}</el-descriptions-item><el-descriptions-item label="姓名">{{auth.principal?.displayName}}</el-descriptions-item><el-descriptions-item label="角色">{{auth.principal?.role==='ADMIN'?'管理员':'标注员'}}</el-descriptions-item><el-descriptions-item label="密码状态">{{auth.principal?.mustChangePassword?'必须修改初始密码':'正常'}}</el-descriptions-item></el-descriptions><el-divider content-position="left">修改密码</el-divider><el-form label-position="top"><el-form-item label="原密码"><el-input v-model="form.oldPassword" type="password" show-password/></el-form-item><el-form-item label="新密码"><el-input v-model="form.newPassword" type="password" show-password/></el-form-item><el-form-item label="确认新密码"><el-input v-model="form.confirm" type="password" show-password/></el-form-item><el-button type="primary" @click="save">更新密码</el-button></el-form></section></template>
