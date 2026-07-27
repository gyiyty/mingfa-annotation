<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Download, Plus } from '@element-plus/icons-vue'
import { api, errorMessage } from '../api'
import PageHeader from '../components/PageHeader.vue'
import { useAuthStore } from '../stores/auth'
import { taskStatusLabel, taskStatusType } from '../utils/task'
import type { Law, PageResponse, SchemaVersion, Task, User } from '../types'

const auth=useAuthStore();const router=useRouter();const tasks=ref<Task[]>([]);const loading=ref(false);const dialog=ref(false);const reviewDialog=ref(false);const reviewing=ref<Task|null>(null)
const laws=ref<Law[]>([]);const users=ref<User[]>([]);const schemas=ref<SchemaVersion[]>([])
const form=reactive({name:'',lawId:'',assigneeId:'',schemaId:'',dueAt:''});const review=reactive({decision:'APPROVE',comment:''})
const canCreate=computed(()=>auth.isAdmin)
function statusLabel(status: Task['status']){return taskStatusLabel[status]}
async function load(){loading.value=true;try{tasks.value=(await api.get<PageResponse<Task>>('/tasks',{params:{size:100}})).data.items}catch(e){ElMessage.error(errorMessage(e))}finally{loading.value=false}}
async function openCreate(){const [l,u,s]=await Promise.all([api.get<PageResponse<Law>>('/laws',{params:{size:100}}),api.get<User[]>('/users/annotators'),api.get<SchemaVersion[]>('/schemas')]);laws.value=l.data.items;users.value=u.data;schemas.value=s.data;Object.assign(form,{name:'',lawId:'',assigneeId:'',schemaId:'',dueAt:''});dialog.value=true}
async function save(){try{await api.post('/tasks',{...form,dueAt:form.dueAt||null});dialog.value=false;ElMessage.success('任务已分配');await load()}catch(e){ElMessage.error(errorMessage(e))}}
function openReview(task:Task){reviewing.value=task;review.decision='APPROVE';review.comment='';reviewDialog.value=true}
async function submitReview(){if(!reviewing.value)return;try{await api.post(`/tasks/${reviewing.value.id}/review`,review);reviewDialog.value=false;ElMessage.success('审核完成');await load()}catch(e){ElMessage.error(errorMessage(e))}}
async function cancel(task:Task){try{await ElMessageBox.confirm('确定取消该任务？','取消任务',{type:'warning'});await api.post(`/tasks/${task.id}/cancel`);await load()}catch(e){if(e!=='cancel')ElMessage.error(errorMessage(e))}}
function exportTask(task:Task,format:string){window.open(`/api/v1/exports/tasks/${task.id}?format=${format}`,'_blank')}
onMounted(load)
</script>
<template><PageHeader title="标注任务" :description="auth.isAdmin?'分配、审核和导出标注任务':'查看并完成分配给你的标注任务'"><el-button v-if="canCreate" type="primary" :icon="Plus" @click="openCreate">分配任务</el-button></PageHeader>
  <section class="surface table-surface"><el-table v-loading="loading" :data="tasks"><el-table-column prop="name" label="任务名称" min-width="170"/><el-table-column prop="lawTitle" label="法律" min-width="180"/><el-table-column v-if="auth.isAdmin" prop="assigneeName" label="标注员" width="120"/><el-table-column prop="schemaName" label="模板" min-width="140"/><el-table-column label="状态" width="100"><template #default="s"><el-tag :type="taskStatusType(s.row.status)">{{statusLabel(s.row.status)}}</el-tag></template></el-table-column><el-table-column prop="dueAt" label="截止时间" width="170"/><el-table-column label="操作" width="250" fixed="right"><template #default="s"><el-button v-if="!auth.isAdmin&&['ASSIGNED','IN_PROGRESS','REJECTED'].includes(s.row.status)" link type="primary" @click="router.push(`/tasks/${s.row.id}/workbench`)">进入标注</el-button><el-button v-else link @click="router.push(`/tasks/${s.row.id}/workbench`)">查看</el-button><template v-if="auth.isAdmin"><el-button v-if="s.row.status==='SUBMITTED'" link type="warning" @click="openReview(s.row)">审核</el-button><el-dropdown v-if="s.row.status==='APPROVED'" @command="(f:string)=>exportTask(s.row,f)"><el-button link :icon="Download">导出</el-button><template #dropdown><el-dropdown-menu><el-dropdown-item command="json">JSON</el-dropdown-item><el-dropdown-item command="csv">CSV</el-dropdown-item></el-dropdown-menu></template></el-dropdown><el-button v-if="!['SUBMITTED','APPROVED','CANCELLED'].includes(s.row.status)" link type="danger" @click="cancel(s.row)">取消</el-button></template></template></el-table-column></el-table></section>
  <el-dialog v-model="dialog" title="分配标注任务" width="600px"><el-form label-position="top"><el-form-item label="任务名称"><el-input v-model="form.name"/></el-form-item><div class="form-grid"><el-form-item label="法律"><el-select v-model="form.lawId" filterable style="width:100%"><el-option v-for="x in laws" :key="x.id" :label="x.title" :value="x.id"/></el-select></el-form-item><el-form-item label="标注员"><el-select v-model="form.assigneeId" style="width:100%"><el-option v-for="x in users" :key="x.id" :label="x.displayName" :value="x.id"/></el-select></el-form-item><el-form-item label="标注模板"><el-select v-model="form.schemaId" style="width:100%"><el-option v-for="x in schemas" :key="x.id" :label="`${x.name} v${x.versionNo}`" :value="x.id"/></el-select></el-form-item><el-form-item label="截止时间"><el-date-picker v-model="form.dueAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss[Z]" style="width:100%"/></el-form-item></div></el-form><template #footer><el-button @click="dialog=false">取消</el-button><el-button type="primary" @click="save">分配</el-button></template></el-dialog>
  <el-dialog v-model="reviewDialog" title="审核标注任务" width="520px"><el-form label-position="top"><el-form-item label="审核结论"><el-segmented v-model="review.decision" :options="[{label:'通过',value:'APPROVE'},{label:'退回',value:'REJECT'}]"/></el-form-item><el-form-item label="审核意见"><el-input v-model="review.comment" type="textarea" :rows="5" placeholder="退回时必须说明修改要求"/></el-form-item></el-form><template #footer><el-button @click="reviewDialog=false">取消</el-button><el-button :type="review.decision==='APPROVE'?'success':'danger'" @click="submitReview">提交审核</el-button></template></el-dialog>
</template>
