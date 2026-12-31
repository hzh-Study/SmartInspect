<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
type Plan={code:string;name:string;deviceLimit:number;userLimit:number;aiMonthlyLimit:number;simulatedMonthlyPriceFen:number;simulated:boolean}
type Usage={plan:string;devices:number;deviceLimit:number;users:number;userLimit:number;aiUnits:number;aiLimit:number;trialEndsAt:string|null}
type Invoice={id:number;billingMonth:string;planCode:string;amountFen:number;status:string;createdAt:string;paidAt:string|null}
const plans=ref<Plan[]>([]),usage=ref<Usage|null>(null),invoices=ref<Invoice[]>([]),busy=ref(false),selected=ref('')
let csrf=''
async function request<T>(path:string,body?:unknown):Promise<T>{if(!csrf)csrf=(await fetch('/api/auth/csrf',{credentials:'same-origin'}).then(r=>r.json())).token;const response=await fetch(`/api${path}`,{method:body===undefined?'GET':'POST',credentials:'same-origin',headers:body===undefined?{}:{'Content-Type':'application/json','X-CSRF-TOKEN':csrf},body:body===undefined?undefined:JSON.stringify(body)});if(!response.ok){const e=await response.json().catch(()=>null);throw new Error(e?.detail??`请求失败 (${response.status})`)}return response.json() as Promise<T>}
async function load(){try{[plans.value,usage.value,invoices.value]=await Promise.all([request<Plan[]>('/admin/billing/plans'),request<Usage>('/admin/billing/usage'),request<Invoice[]>('/admin/billing/invoices')]);selected.value=usage.value.plan}catch(e){ElMessage.error((e as Error).message)}}
async function choose(){busy.value=true;try{await request('/admin/billing/plan',{planCode:selected.value});await load();ElMessage.success('套餐和配额已更新')}catch(e){ElMessage.error((e as Error).message)}finally{busy.value=false}}
async function invoice(){busy.value=true;try{await request('/admin/billing/invoices/current',{});await load();ElMessage.success('已生成模拟账单')}catch(e){ElMessage.error((e as Error).message)}finally{busy.value=false}}
async function settle(id:number){try{await request(`/admin/billing/invoices/${id}/simulate-settle`,{});await load();ElMessage.success('已记录模拟结算')}catch(e){ElMessage.error((e as Error).message)}}
function money(fen:number){return `¥${(fen/100).toFixed(2)}（模拟）`}
onMounted(load)
</script>
<template><section class="billing-panel"><h3>套餐、用量与模拟账单</h3><p class="hint">结算只记录演示状态，不会扣款或删除业务数据。</p><div v-if="usage" class="account-row"><div><b>{{usage.plan}} · {{usage.trialEndsAt?`试用至 ${usage.trialEndsAt}`:'正式套餐'}}</b><small>设备 {{usage.devices}} / {{usage.deviceLimit}} · 人员 {{usage.users}} / {{usage.userLimit}} · 本月 AI {{usage.aiUnits}} / {{usage.aiLimit}}</small></div></div><div class="item-form"><el-select v-model="selected" placeholder="选择套餐"><el-option v-for="plan in plans" :key="plan.code" :value="plan.code" :label="`${plan.name} · ${plan.deviceLimit} 台设备 · ${plan.userLimit} 人 · AI ${plan.aiMonthlyLimit} 次 · ${money(plan.simulatedMonthlyPriceFen)}`"/></el-select><el-button type="primary" :loading="busy" @click="choose">应用套餐</el-button><el-button @click="invoice">生成本月模拟账单</el-button></div><div v-for="item in invoices" :key="item.id" class="account-row"><div><b>{{item.billingMonth}} · {{item.planCode}} · {{money(item.amountFen)}}</b><small>{{item.status==='DUE'?'待模拟结算':'已模拟结算'}} · {{item.createdAt}}</small></div><el-button v-if="item.status==='DUE'" @click="settle(item.id)">模拟结算</el-button></div><el-empty v-if="!invoices.length" description="暂无账单"/></section></template>
<style scoped>.billing-panel{margin-top:28px;padding:22px;border:1px solid #e3eaf0;border-radius:18px;background:white}.billing-panel h3{margin-top:0}</style>
