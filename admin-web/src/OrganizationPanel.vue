<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
type Item = { id:number; name:string; parentId?:number|null }
type Role = Item & { permissions:string[]; departmentIds:number[]; locationIds:number[] }
type Account = { employeeNo:string; name:string; departmentId:number }
const props = defineProps<{ request:<T>(path:string,body?:unknown,method?:'POST'|'PUT')=>Promise<T> }>()
const departments=ref<Item[]>([]), locations=ref<Item[]>([]), roles=ref<Role[]>([]), permissions=ref<string[]>([]), accounts=ref<Account[]>([])
const departmentName=ref(''), parentId=ref<number|null>(null), locationName=ref(''), parentLocationId=ref<number|null>(null), roleName=ref(''), selectedPermissions=ref<string[]>([]), selectedDepartments=ref<number[]>([]), selectedLocations=ref<number[]>([])
const employeeNo=ref(''), employeeName=ref(''), employeeDepartment=ref<number|null>(null), temporaryPassword=ref('')
const assignments=ref<Record<string,number[]>>({})
const editingRole=ref<number|null>(null)
async function load() {
  [departments.value,locations.value,roles.value,permissions.value,accounts.value]=await Promise.all([props.request<Item[]>('/org/departments'),props.request<Item[]>('/org/locations'),props.request<Role[]>('/org/roles'),props.request<string[]>('/org/permissions'),props.request<Account[]>('/org/accounts')])
  const current = await Promise.all(accounts.value.map(a=>props.request<Item[]>(`/org/accounts/${encodeURIComponent(a.employeeNo)}/roles`)))
  assignments.value = Object.fromEntries(accounts.value.map((a,i)=>[a.employeeNo,current[i].map(role=>role.id)]))
}
async function perform(action:()=>Promise<void>) { try { await action(); await load() } catch (e) { ElMessage.error((e as Error).message) } }
async function addDepartment() { await perform(async()=>{await props.request('/org/departments',{name:departmentName.value,parentId:parentId.value});departmentName.value=''}) }
async function moveDepartment(d:Item,parent:number|null) { await perform(async()=>{await props.request(`/org/departments/${d.id}`,{name:d.name,parentId:parent},'PUT')}) }
async function addLocation() { await perform(async()=>{await props.request('/org/locations',{name:locationName.value,parentId:parentLocationId.value});locationName.value=''}) }
async function moveLocation(l:Item,parent:number|null) { await perform(async()=>{await props.request(`/org/locations/${l.id}`,{name:l.name,parentId:parent},'PUT')}) }
function editRole(role:Role) { editingRole.value=role.id; roleName.value=role.name; selectedPermissions.value=[...role.permissions]; selectedDepartments.value=[...role.departmentIds]; selectedLocations.value=[...role.locationIds] }
async function addRole() { await perform(async()=>{const body={name:roleName.value,permissions:selectedPermissions.value,departmentIds:selectedDepartments.value,locationIds:selectedLocations.value};if(editingRole.value)await props.request(`/org/roles/${editingRole.value}`,body,'PUT');else await props.request('/org/roles',body);editingRole.value=null;roleName.value='';selectedPermissions.value=[];selectedDepartments.value=[];selectedLocations.value=[]}) }
async function addEmployee() { await perform(async()=>{const result=await props.request<{temporaryPassword:string}>('/org/accounts',{employeeNo:employeeNo.value,name:employeeName.value,departmentId:employeeDepartment.value});temporaryPassword.value=result.temporaryPassword;employeeNo.value='';employeeName.value=''}) }
async function saveRoles(no:string) { await perform(async()=>{await props.request(`/org/accounts/${encodeURIComponent(no)}/roles`,{roleIds:assignments.value[no]||[]})}) }
async function moveEmployee(a:Account,departmentId:number) { await perform(async()=>{await props.request(`/org/accounts/${encodeURIComponent(a.employeeNo)}/department`,{departmentId})}) }
onMounted(()=>load().catch(e=>ElMessage.error((e as Error).message)))
</script>
<template>
  <section>
    <h3>部门管理</h3>
    <el-input v-model="departmentName" placeholder="部门名称" />
    <el-select v-model="parentId" clearable placeholder="上级部门（可空）"><el-option v-for="d in departments" :key="d.id" :label="d.name" :value="d.id" /></el-select>
    <el-button @click="addDepartment">添加部门</el-button>
    <div v-for="d in departments" :key="d.id" class="account-row"><span>{{ d.name }}</span><el-select :model-value="d.parentId ?? null" clearable placeholder="上级部门" @change="moveDepartment(d,$event ?? null)"><el-option v-for="p in departments.filter(v=>v.id!==d.id)" :key="p.id" :label="p.name" :value="p.id" /></el-select></div>
    <h3>区域管理</h3>
    <el-input v-model="locationName" placeholder="区域名称" />
    <el-select v-model="parentLocationId" clearable placeholder="上级区域（可空）"><el-option v-for="l in locations" :key="l.id" :label="l.name" :value="l.id" /></el-select>
    <el-button @click="addLocation">添加区域</el-button>
    <div v-for="l in locations" :key="l.id" class="account-row"><span>{{ l.name }}</span><el-select :model-value="l.parentId ?? null" clearable placeholder="上级区域" @change="moveLocation(l,$event ?? null)"><el-option v-for="p in locations.filter(v=>v.id!==l.id)" :key="p.id" :label="p.name" :value="p.id" /></el-select></div>
    <h3>自定义角色</h3>
    <el-input v-model="roleName" placeholder="角色名称" />
    <el-select v-model="selectedPermissions" multiple placeholder="功能权限"><el-option v-for="p in permissions" :key="p" :label="p" :value="p" /></el-select>
    <el-select v-model="selectedDepartments" multiple placeholder="部门范围"><el-option v-for="d in departments" :key="d.id" :label="d.name" :value="d.id" /></el-select>
    <el-select v-model="selectedLocations" multiple placeholder="区域范围"><el-option v-for="l in locations" :key="l.id" :label="l.name" :value="l.id" /></el-select>
    <el-button @click="addRole">{{ editingRole ? '保存角色配置' : '创建角色' }}</el-button>
    <div v-for="role in roles" :key="role.id"><span>{{ role.name }}</span><el-button :aria-label="`编辑${role.name}`" @click="editRole(role)">编辑</el-button></div>
    <h3>企业员工</h3>
    <el-input v-model="employeeNo" placeholder="员工工号" /><el-input v-model="employeeName" placeholder="员工姓名" />
    <el-select v-model="employeeDepartment" placeholder="员工部门"><el-option v-for="d in departments" :key="d.id" :label="d.name" :value="d.id" /></el-select>
    <el-button @click="addEmployee">添加员工</el-button>
    <el-alert v-if="temporaryPassword" :title="`临时密码：${temporaryPassword}`" type="warning" :closable="false" />
    <div v-for="a in accounts" :key="a.employeeNo" class="account-row">
      <span>{{ a.name }} · {{ a.employeeNo }}</span>
      <el-select :model-value="a.departmentId" placeholder="员工部门" @change="moveEmployee(a,$event)"><el-option v-for="d in departments" :key="d.id" :label="d.name" :value="d.id" /></el-select>
      <el-select v-model="assignments[a.employeeNo]" multiple placeholder="分配角色"><el-option v-for="r in roles" :key="r.id" :label="r.name" :value="r.id" /></el-select>
      <el-button @click="saveRoles(a.employeeNo)">保存角色</el-button>
    </div>
  </section>
</template>
