<script setup lang="ts">
import { ref } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { api, errorMessage } from '../api'
import PageHeader from '../components/PageHeader.vue'

interface Result { articleId:string; lawId:string; lawTitle:string; issuingAuthority:string; articleNo:string; heading?:string; snippet:string; fallback:boolean }
const query=ref(''); const results=ref<Result[]>([]); const loading=ref(false); const searched=ref(false)
async function search(){ loading.value=true; searched.value=true; try{ results.value=(await api.get<Result[]>('/search',{params:{q:query.value,size:30}})).data }catch(e){ElMessage.error(errorMessage(e))}finally{loading.value=false} }
</script>
<template>
  <PageHeader title="全文检索" description="检索法律标题、条文标题与正文内容" />
  <section class="surface panel"><el-input v-model="query" size="large" clearable placeholder="输入关键词" @keyup.enter="search"><template #append><el-button :icon="Search" :loading="loading" @click="search">检索</el-button></template></el-input></section>
  <div v-if="results.length" class="search-results"><article v-for="item in results" :key="item.articleId" class="search-item"><h3>{{ item.lawTitle }} · {{ item.articleNo }} {{ item.heading }}</h3><div class="search-meta">{{ item.issuingAuthority }} <el-tag v-if="item.fallback" size="small" type="warning">MongoDB 降级检索</el-tag></div><p class="search-snippet">{{ item.snippet }}</p></article></div>
  <div v-else-if="searched&&!loading" class="surface empty" style="margin-top:14px">没有找到匹配条文</div>
</template>
