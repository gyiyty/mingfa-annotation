<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, RefreshRight } from '@element-plus/icons-vue'
import { api, errorMessage } from '../api'
import PageHeader from '../components/PageHeader.vue'
import type { Role, User } from '../types'

const users = ref<User[]>([]); const loading = ref(false); const dialog = ref(false); const resetDialog = ref(false); const editing = ref<User|null>(null)
const form = reactive({ username:'', displayName:'', role:'ANNOTATOR' as Role, password:'Temp@12345', enabled:true })
const reset = reactive({ id:'', password:'Temp@12345' })
async function load(){ loading.value=true; try{ users.value=(await api.get<User[]>('/users')).data }catch(e){ElMessage.error(errorMessage(e))}finally{loading.value=false} }
function openCreate(){ editing.value=null; Object.assign(form,{username:'',displayName:'',role:'ANNOTATOR',password:'Temp@12345',enabled:true}); dialog.value=true }
function openEdit(user:User){ editing.value=user; Object.assign(form,{username:user.username,displayName:user.displayName,role:user.role,password:'',enabled:user.enabled}); dialog.value=true }
async function save(){ try{ if(editing.value) await api.put(`/users/${editing.value.id}`,{displayName:form.displayName,role:form.role,enabled:form.enabled}); else await api.post('/users',form); dialog.value=false; ElMessage.success('已保存'); await load() }catch(e){ElMessage.error(errorMessage(e))} }
function openReset(user:User){ reset.id=user.id; reset.password='Temp@12345'; resetDialog.value=true }
async function saveReset(){ try{ await ElMessageBox.confirm('重置后用户首次登录必须修改密码，确定继续？','重置密码',{type:'warning'}); await api.post(`/users/${reset.id}/reset-password`,{password:reset.password}); resetDialog.value=false; ElMessage.success('密码已重置'); await load() }catch(e){ if(e!=='cancel')ElMessage.error(errorMessage(e))} }
onMounted(load)
</script>
<template>
  <PageHeader title="用户管理" description="维护标注人员、角色和账号状态"><el-button type="primary" :icon="Plus" @click="openCreate">新增用户</el-button></PageHeader>
  <section class="surface table-surface"><div class="toolbar"><span class="grow">共 {{ users.length }} 个账号</span><el-button :icon="RefreshRight" circle title="刷新" @click="load" /></div>
    <el-table v-loading="loading" :data="users"><el-table-column prop="username" label="用户名" min-width="130" /><el-table-column prop="displayName" label="姓名" min-width="120" />
      <el-table-column label="角色" width="110"><template #default="s"><el-tag :type="s.row.role==='ADMIN'?'danger':'info'">{{ s.row.role==='ADMIN'?'管理员':'标注员' }}</el-tag></template></el-table-column>
      <el-table-column label="状态" width="100"><template #default="s"><el-tag :type="s.row.enabled?'success':'info'">{{ s.row.enabled?'启用':'停用' }}</el-tag></template></el-table-column>
      <el-table-column label="安全状态" min-width="150"><template #default="s"><span v-if="s.row.lockedUntil" class="danger-text">已锁定</span><span v-else-if="s.row.mustChangePassword">待修改初始密码</span><span v-else>正常</span></template></el-table-column>
      <el-table-column label="操作" width="170" fixed="right"><template #default="s"><el-button link type="primary" @click="openEdit(s.row)">编辑</el-button><el-button link @click="openReset(s.row)">重置密码</el-button></template></el-table-column>
    </el-table>
  </section>
  <el-dialog v-model="dialog" :title="editing?'编辑用户':'新增用户'" width="520px"><el-form label-position="top"><div class="form-grid">
    <el-form-item label="用户名"><el-input v-model="form.username" :disabled="!!editing" /></el-form-item><el-form-item label="姓名"><el-input v-model="form.displayName" /></el-form-item>
    <el-form-item label="角色"><el-select v-model="form.role" style="width:100%"><el-option label="标注员" value="ANNOTATOR"/><el-option label="管理员" value="ADMIN"/></el-select></el-form-item>
    <el-form-item v-if="editing" label="账号状态"><el-switch v-model="form.enabled" active-text="启用" /></el-form-item><el-form-item v-else label="初始密码" class="full"><el-input v-model="form.password" show-password /></el-form-item>
  </div></el-form><template #footer><el-button @click="dialog=false">取消</el-button><el-button type="primary" @click="save">保存</el-button></template></el-dialog>
  <el-dialog v-model="resetDialog" title="重置密码" width="420px"><el-form label-position="top"><el-form-item label="新密码"><el-input v-model="reset.password" show-password /></el-form-item></el-form><template #footer><el-button @click="resetDialog=false">取消</el-button><el-button type="danger" @click="saveReset">确认重置</el-button></template></el-dialog>
</template>
