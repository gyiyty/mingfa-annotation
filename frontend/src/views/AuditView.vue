<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { api, errorMessage } from '../api'
import PageHeader from '../components/PageHeader.vue'
import type { AuditEvent, PageResponse } from '../types'
const rows=ref<AuditEvent[]>([]);const loading=ref(false)
async function load(){loading.value=true;try{rows.value=(await api.get<PageResponse<AuditEvent>>('/audit-events',{params:{size:100}})).data.items}catch(e){ElMessage.error(errorMessage(e))}finally{loading.value=false}}
onMounted(load)
</script>
<template><PageHeader title="审计日志" description="追踪登录、数据维护、任务流转和导出操作"/><section class="surface table-surface"><el-table v-loading="loading" :data="rows"><el-table-column prop="createdAt" label="时间" width="190"/><el-table-column prop="actorName" label="操作者" width="120"/><el-table-column prop="action" label="动作" min-width="150"/><el-table-column prop="targetType" label="对象类型" width="110"/><el-table-column prop="targetId" label="对象 ID" min-width="180" show-overflow-tooltip/><el-table-column prop="detail" label="说明" min-width="220" show-overflow-tooltip/><el-table-column prop="ipAddress" label="来源 IP" width="130"/></el-table></section></template>
