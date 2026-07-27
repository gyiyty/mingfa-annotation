<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { BarChart } from 'echarts/charts'
import { GridComponent, TooltipComponent } from 'echarts/components'
import { api, errorMessage } from '../api'
import { ElMessage } from 'element-plus'
import PageHeader from '../components/PageHeader.vue'
import { useAuthStore } from '../stores/auth'
import type { PageResponse, Task } from '../types'
import { taskStatusLabel, taskStatusType } from '../utils/task'

use([CanvasRenderer, BarChart, GridComponent, TooltipComponent])
const auth = useAuthStore()
const stats = ref<Record<string, number>>({})
const tasks = ref<Task[]>([])
const loading = ref(true)
const chart = computed(() => ({
  tooltip: {}, grid: { left: 35, right: 12, top: 10, bottom: 24 },
  xAxis: { type: 'category', data: ['待开始','进行中','待审核','已通过'], axisTick: { show: false } },
  yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#edf0ef' } } },
  series: [{ type: 'bar', barWidth: 28, itemStyle: { color: '#2c7466' }, data: [stats.value.assigned||0, stats.value.inProgress||0, stats.value.pendingReview||0, stats.value.approved||0] }],
}))
onMounted(async () => {
  try {
    stats.value = (await api.get('/dashboard')).data
    tasks.value = (await api.get<PageResponse<Task>>('/tasks', { params: { size: 6 } })).data.items
  } catch (error) { ElMessage.error(errorMessage(error)) } finally { loading.value = false }
})
</script>
<template>
  <PageHeader title="工作台" :description="`${auth.principal?.displayName}，这里是当前标注流程的运行概况`" />
  <div v-loading="loading" class="stats-grid">
    <div class="stat"><div class="stat-label">法律文档</div><div class="stat-value">{{ stats.laws || 0 }}</div><div class="stat-note">共 {{ stats.articles || 0 }} 条条文</div></div>
    <div class="stat"><div class="stat-label">进行中任务</div><div class="stat-value">{{ stats.inProgress || 0 }}</div><div class="stat-note">需要持续保存与提交</div></div>
    <div class="stat"><div class="stat-label">待审核</div><div class="stat-value">{{ stats.pendingReview || 0 }}</div><div class="stat-note">等待管理员处理</div></div>
    <div class="stat"><div class="stat-label">已通过</div><div class="stat-value">{{ stats.approved || 0 }}</div><div class="stat-note">形成可导出的标注结果</div></div>
  </div>
  <div class="dashboard-grid">
    <section class="surface panel"><h2>任务状态分布</h2><VChart :option="chart" autoresize style="height:260px" /></section>
    <section class="surface panel"><h2>最近任务</h2>
      <el-scrollbar max-height="260px"><div v-if="!tasks.length" class="empty">暂无任务</div>
        <div v-for="task in tasks" :key="task.id" style="padding:10px 0;border-bottom:1px solid #edf0ef">
          <div style="display:flex;justify-content:space-between;gap:8px"><strong style="font-size:13px">{{ task.name }}</strong><el-tag :type="taskStatusType(task.status)" size="small">{{ taskStatusLabel[task.status] }}</el-tag></div>
          <div class="search-meta" style="margin-top:5px">{{ task.lawTitle }} · {{ task.assigneeName }}</div>
        </div>
      </el-scrollbar>
    </section>
  </div>
</template>
