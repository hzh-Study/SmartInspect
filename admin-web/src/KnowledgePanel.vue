<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'

type Article={id:number;type:string;categoryId:number|null;category:string|null;title:string;keywords:string;content:string;active:boolean;updatedAt:string}
type Category={id:number;name:string}
const articles=ref<Article[]>([]),categories=ref<Category[]>([]),query=ref(''),filterType=ref(''),filterCategory=ref<number>(),busy=ref(false),editing=ref<number|null>(null)
const form=ref({type:'FAULT_CASE',categoryId:undefined as number|undefined,title:'',keywords:'',content:'',active:true})
let csrf=''
async function request<T>(path:string,body?:unknown,method:'POST'|'PUT'='POST'):Promise<T>{if(!csrf)csrf=(await fetch('/api/auth/csrf',{credentials:'same-origin'}).then(r=>r.json())).token;const response=await fetch(`/api${path}`,{method:body===undefined?'GET':method,credentials:'same-origin',headers:body===undefined?{}:{'Content-Type':'application/json','X-CSRF-TOKEN':csrf},body:body===undefined?undefined:JSON.stringify(body)});if(!response.ok){const detail=await response.json().catch(()=>null);throw new Error(detail?.detail??`请求失败 (${response.status})`)}return response.json() as Promise<T>}
async function load(){try{const params=new URLSearchParams({includeInactive:'true'});if(query.value.trim())params.set('q',query.value.trim());if(filterType.value)params.set('type',filterType.value);if(filterCategory.value)params.set('categoryId',String(filterCategory.value));articles.value=await request<Article[]>(`/admin/knowledge?${params}`)}catch(e){ElMessage.error((e as Error).message)}}
function edit(article:Article){editing.value=article.id;form.value={type:article.type,categoryId:article.categoryId??undefined,title:article.title,keywords:article.keywords,content:article.content,active:article.active}}
function reset(){editing.value=null;form.value={type:'FAULT_CASE',categoryId:undefined,title:'',keywords:'',content:'',active:true}}
async function save(){busy.value=true;try{const body={...form.value,categoryId:form.value.categoryId??null};if(editing.value)await request(`/admin/knowledge/${editing.value}`,body,'PUT');else await request('/admin/knowledge',body);reset();await load();ElMessage.success('知识文章已保存')}catch(e){ElMessage.error((e as Error).message)}finally{busy.value=false}}
onMounted(async()=>{try{categories.value=await request<Category[]>('/admin/categories');await load()}catch(e){ElMessage.error((e as Error).message)}})
</script>

<template>
  <section class="knowledge-panel">
    <h3>设备知识库</h3>
    <p class="hint">维护故障案例、维修手册和常见问题，业务人员可按分类与关键词检索。</p>
    <div class="item-form"><el-input v-model="query" placeholder="检索标题、关键词和正文" clearable/><el-select v-model="filterType" placeholder="全部类型" clearable><el-option label="故障案例" value="FAULT_CASE"/><el-option label="维修手册" value="MANUAL"/><el-option label="常见问题" value="FAQ"/></el-select><el-select v-model="filterCategory" placeholder="全部分类" clearable><el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id"/></el-select><el-button @click="load">搜索</el-button></div>
    <div class="account-row"><el-select v-model="form.type"><el-option label="故障案例" value="FAULT_CASE"/><el-option label="维修手册" value="MANUAL"/><el-option label="常见问题" value="FAQ"/></el-select><el-select v-model="form.categoryId" placeholder="关联设备分类" clearable><el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id"/></el-select><el-input v-model="form.title" placeholder="标题（最多 200 字）"/><el-input v-model="form.keywords" placeholder="关键词，用空格分隔"/><el-input v-model="form.content" type="textarea" :rows="4" placeholder="文章内容（最多 12000 字）"/><el-checkbox v-model="form.active">发布并允许检索</el-checkbox><div><el-button type="primary" :loading="busy" @click="save">{{ editing?'保存修改':'新增文章' }}</el-button><el-button v-if="editing" @click="reset">取消编辑</el-button></div></div>
    <article v-for="article in articles" :key="article.id" class="account-row"><div><b>{{ article.title }}</b><small>{{ article.type }} · {{ article.category??'未关联分类' }} · {{ article.keywords||'无关键词' }} · {{ article.active?'已发布':'已停用' }}</small><p>{{ article.content }}</p></div><el-button @click="edit(article)">编辑</el-button></article>
    <el-empty v-if="articles.length===0" description="没有匹配文章"/>
  </section>
</template>

<style scoped>.knowledge-panel{margin-top:28px;padding:22px;border:1px solid #e3eaf0;border-radius:18px;background:white}.knowledge-panel h3{margin-top:0}.knowledge-panel article p{white-space:pre-wrap;max-width:780px}.knowledge-panel .account-row{align-items:flex-start}</style>
