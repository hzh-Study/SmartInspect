<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
type Deferred={taskItemId:number;deviceCode:string;employeeNo:string;description:string;decisionReason:string;followedUp:boolean}
const items=ref<Deferred[]>([]),onlyPending=ref(true)
async function load(){try{const response=await fetch('/api/admin/inspections/deferred',{credentials:'same-origin'});if(!response.ok)throw new Error(`加载失败 (${response.status})`);items.value=await response.json()}catch(e){ElMessage.error((e as Error).message)}}
onMounted(load)
</script>
<template><section><h3>暂不报修异常</h3><el-checkbox v-model="onlyPending">仅显示待跟进</el-checkbox><el-button @click="load">刷新</el-button><div v-for="item in items.filter(i=>!onlyPending||!i.followedUp)" :key="item.taskItemId" class="account-row"><div><b>{{item.deviceCode}} · {{item.employeeNo}}</b><small>{{item.description}} · 原因：{{item.decisionReason}} · {{item.followedUp?'已补报或关联':'待跟进'}}</small></div></div></section></template>
