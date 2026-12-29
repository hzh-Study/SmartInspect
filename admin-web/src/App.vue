<script setup lang="ts">
import { computed, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import CatalogPanel from './CatalogPanel.vue'
import PlanPanel from './PlanPanel.vue'
import DispatchPanel from './DispatchPanel.vue'
import DeferredPanel from './DeferredPanel.vue'
import OrganizationPanel from './OrganizationPanel.vue'

type Session = { enterpriseCode?: string; employeeNo: string; name: string; roles: string[]; mustChangePassword: boolean }
type Account = { employeeNo: string; name: string; roles: string[]; enabled: boolean; mustChangePassword: boolean }
type Stats = { equipmentTotal:number; normal:number; fault:number; repairing:number; disabled:number; from:string; to:string; cutoff:string; dueTasks:number; onTimeTasks:number; lateTasks:number; missedTasks:number; notSubmittedTasks:number; completionRate:number|null; onTimeRate:number|null; missedRate:number|null; systemDelayedTasks:number; overdueTasks:number; completedRepairs:number; closedRepairs:number; averageRepairHours:number|null; newRepairs:number; overdueDetails:{id:number;executeDate:string;equipmentCode:string;assignee:string;status:string}[]; missedDetails:{id:number;executeDate:string;equipmentCode:string;assignee:string;status:string}[]; systemDelayDetails:{id:number;executeDate:string;equipmentCode:string;assignee:string;status:string}[]; pendingAcceptanceDetails:{ticketNo:string;deviceCode:string;status:string;reporter:string;createdAt:string}[]; newAssignmentDetails:{ticketNo:string;deviceCode:string;status:string;reporter:string;createdAt:string}[]; openRepairDetails:{ticketNo:string;deviceCode:string;status:string;reporter:string;createdAt:string}[] }
const enterpriseCode = ref('default')
const employeeNo = ref('admin')
const password = ref('')
const currentPassword = ref('')
const newPassword = ref('')
const session = ref<Session | null>(null)
const platformMode = ref(false), platformLoggedIn = ref(false)
const platformUsername = ref(''), platformPassword = ref('')
const createdEnterpriseCode = ref(''), createdEnterpriseName = ref(''), createdAdminNo = ref(''), createdAdminName = ref(''), createdAdminPassword = ref('')
const busy = ref(false)
let csrfToken = ''
const accounts = ref<Account[]>([])
const stats = ref<Stats | null>(null)
const newEmployeeNo = ref('')
const newName = ref('')
const newRoles = ref<string[]>(['EMPLOYEE'])
const roleOptions = ['EMPLOYEE', 'INSPECTOR', 'TECHNICIAN']
const firstPassword = ref('')
const accountReason = ref<Record<string,string>>({}),handoverInspector=ref<Record<string,string>>({}),handoverTechnician=ref<Record<string,string>>({}),handoverOwner=ref<Record<string,string>>({}),editRoles=ref<Record<string,string[]>>({})
const needsChange = computed(() => session.value?.mustChangePassword ?? false)

async function request<T>(path: string, body?: unknown, method?: 'POST' | 'PUT'): Promise<T> {
  if (!csrfToken) {
    const csrfResponse = await fetch('/api/auth/csrf', { credentials: 'same-origin' })
    const csrf = await csrfResponse.json()
    csrfToken = csrf.token
  }
  const response = await fetch(`/api${path}`, {
    method: body === undefined ? 'GET' : (method || 'POST'),
    headers: body === undefined ? {} : { 'Content-Type': 'application/json', 'X-CSRF-TOKEN': csrfToken },
    credentials: 'same-origin',
    body: body === undefined ? undefined : JSON.stringify(body),
  })
  if (!response.ok) {
    const detail = await response.json().catch(() => null)
    throw new Error(detail?.detail ?? detail?.message ?? `请求失败 (${response.status})`)
  }
  if (response.status === 204) return undefined as T
  return response.json() as Promise<T>
}

async function loadAccounts() { accounts.value = await request<Account[]>('/admin/accounts') }
async function loadStats() { stats.value = await request<Stats>('/admin/stats') }
async function disableAccount(account:Account){try{const reason=accountReason.value[account.employeeNo]?.trim();if(!reason)throw new Error('请填写禁用原因');await request(`/admin/accounts/${encodeURIComponent(account.employeeNo)}/disable`,{reason});await loadAccounts();ElMessage.success('账号已禁用')}catch(e){ElMessage.error((e as Error).message)}}
async function handoverAccount(account:Account){try{const reason=accountReason.value[account.employeeNo]?.trim();if(!reason)throw new Error('请填写交接原因');await request(`/admin/accounts/${encodeURIComponent(account.employeeNo)}/handover`,{inspector:handoverInspector.value[account.employeeNo]||null,technician:handoverTechnician.value[account.employeeNo]||null,owner:handoverOwner.value[account.employeeNo]||null,reason});await loadAccounts();ElMessage.success('职责已交接')}catch(e){ElMessage.error((e as Error).message)}}
async function updateRoles(account:Account){try{const reason=accountReason.value[account.employeeNo]?.trim();if(!reason)throw new Error('请填写角色调整原因');await request(`/admin/accounts/${encodeURIComponent(account.employeeNo)}/roles`,{roles:editRoles.value[account.employeeNo]||account.roles,reason});await loadAccounts();ElMessage.success('角色已更新')}catch(e){ElMessage.error((e as Error).message)}}
async function createAccount() {
  busy.value = true
  try {
    const created = await request<{ temporaryPassword: string }>('/admin/accounts', {
      employeeNo: newEmployeeNo.value, name: newName.value, roles: newRoles.value,
    })
    firstPassword.value = created.temporaryPassword
    newEmployeeNo.value = ''
    newName.value = ''
    newRoles.value = ['EMPLOYEE']
    await loadAccounts()
  } catch (error) { ElMessage.error((error as Error).message) }
  finally { busy.value = false }
}
async function resetPassword(no: string) {
  try {
    const result = await request<{ temporaryPassword: string }>(`/admin/accounts/${encodeURIComponent(no)}/reset-password`, {})
    await ElMessageBox.alert(`临时密码：${result.temporaryPassword}`, '已重置密码', { confirmButtonText: '我已记录' })
    await loadAccounts()
  } catch (error) { ElMessage.error((error as Error).message) }
}
async function login() {
  busy.value = true
  try {
    session.value = await request<Session>('/auth/login', { enterpriseCode: enterpriseCode.value, employeeNo: employeeNo.value, password: password.value, channel: 'ADMIN' })
    currentPassword.value = password.value
    if (!session.value.mustChangePassword && (!session.value.enterpriseCode || session.value.enterpriseCode === 'default')) { await loadAccounts(); await loadStats() }
    ElMessage.success('登录成功')
  } catch (error) { ElMessage.error((error as Error).message) }
  finally { busy.value = false }
}
async function platformLogin() {
  busy.value = true
  try { await request('/platform/login', { username: platformUsername.value, password: platformPassword.value }); platformLoggedIn.value = true; platformPassword.value = '' }
  catch (error) { ElMessage.error((error as Error).message) }
  finally { busy.value = false }
}
async function createEnterprise() {
  busy.value = true
  try {
    await request('/platform/enterprises', { code: createdEnterpriseCode.value, name: createdEnterpriseName.value, adminEmployeeNo: createdAdminNo.value, adminName: createdAdminName.value, adminPassword: createdAdminPassword.value })
    createdAdminPassword.value = ''
    ElMessage.success('企业已开通')
  } catch (error) { ElMessage.error((error as Error).message) }
  finally { busy.value = false }
}
async function platformLogout() { await request('/auth/logout', {}); platformLoggedIn.value = false; platformMode.value = false; csrfToken = '' }
async function changePassword() {
  busy.value = true
  try {
    await request('/auth/password', { currentPassword: currentPassword.value, newPassword: newPassword.value })
    session.value = { ...session.value!, mustChangePassword: false }
    password.value = ''
    currentPassword.value = ''
    newPassword.value = ''
    if (!session.value.enterpriseCode || session.value.enterpriseCode === 'default') await loadAccounts()
    ElMessage.success('密码已更新')
  } catch (error) { ElMessage.error((error as Error).message) }
  finally { busy.value = false }
}
async function logout() {
  await request('/auth/logout', {})
  session.value = null
  accounts.value = []
  csrfToken = ''
}
</script>

<template>
  <main class="page-shell">
    <section class="brand-panel">
      <div class="brand-mark">巡</div>
      <p class="eyebrow">SMARTINSPECT · CAMPUS OPERATIONS</p>
      <h1>让每一次巡检<br />都有迹可循</h1>
      <p class="brand-copy">设备巡检与维修管理平台</p>
      <div class="brand-foot"><span class="pulse"></span> 园区设备管理</div>
    </section>
    <section class="login-panel">
      <div class="form-wrap">
        <template v-if="platformMode">
          <h2>平台管理</h2>
          <el-form v-if="!platformLoggedIn" label-position="top" @submit.prevent="platformLogin">
            <el-input v-model="platformUsername" placeholder="平台账号" />
            <el-input v-model="platformPassword" type="password" show-password placeholder="平台密码" />
            <el-button type="primary" :loading="busy" @click="platformLogin">平台登录</el-button>
            <el-button @click="platformMode = false">返回企业登录</el-button>
          </el-form>
          <el-form v-else label-position="top" @submit.prevent="createEnterprise">
            <el-input v-model="createdEnterpriseCode" placeholder="新企业标识" />
            <el-input v-model="createdEnterpriseName" placeholder="新企业名称" />
            <el-input v-model="createdAdminNo" placeholder="初始管理员工号" />
            <el-input v-model="createdAdminName" placeholder="初始管理员姓名" />
            <el-input v-model="createdAdminPassword" type="password" show-password placeholder="初始管理员密码" />
            <el-button type="primary" :loading="busy" @click="createEnterprise">开通企业</el-button>
            <el-button @click="platformLogout">退出平台</el-button>
          </el-form>
        </template>
        <template v-else-if="!session">
          <p class="form-eyebrow">管理后台</p>
          <h2>欢迎回来</h2>
          <p class="form-copy">使用企业工号登录</p>
          <el-form label-position="top" @submit.prevent="login">
            <el-form-item label="企业标识"><el-input v-model="enterpriseCode" size="large" placeholder="请输入企业标识" /></el-form-item>
            <el-form-item label="企业工号"><el-input v-model="employeeNo" autocomplete="username" size="large" placeholder="请输入企业工号" /></el-form-item>
            <el-form-item label="密码"><el-input v-model="password" type="password" autocomplete="current-password" size="large" show-password placeholder="请输入密码" @keyup.enter="login" /></el-form-item>
            <el-button type="primary" size="large" class="submit" :loading="busy" @click="login">登录后台</el-button>
          </el-form>
          <p class="hint">首次启动请使用 API 启动日志中的一次性管理员密码。</p>
          <el-button text @click="platformMode = true">平台管理员入口</el-button>
        </template>
        <template v-else-if="needsChange">
          <p class="form-eyebrow">首次登录 · 安全设置</p>
          <h2>请先修改密码</h2>
          <p class="form-copy">{{ session.name }}，设置新密码后继续。</p>
          <el-form label-position="top" @submit.prevent="changePassword">
            <el-form-item label="当前密码"><el-input v-model="currentPassword" type="password" autocomplete="current-password" size="large" show-password /></el-form-item>
            <el-form-item label="新密码"><el-input v-model="newPassword" type="password" autocomplete="new-password" size="large" show-password placeholder="至少 12 个字符" @keyup.enter="changePassword" /></el-form-item>
            <el-button type="primary" size="large" class="submit" :loading="busy" @click="changePassword">保存新密码</el-button>
          </el-form>
        </template>
        <template v-else>
          <p class="form-eyebrow">管理员账户</p>
          <h2>账号与角色</h2>
          <p class="form-copy">{{ session.name }} · {{ session.employeeNo }} · {{ session.roles.join('、') }}</p>
          <OrganizationPanel :request="request" />
          <template v-if="!session.enterpriseCode || session.enterpriseCode === 'default'">
          <h3>开设员工账号</h3>
          <el-form label-position="top" @submit.prevent="createAccount">
            <el-form-item label="企业工号"><el-input v-model="newEmployeeNo" /></el-form-item>
            <el-form-item label="姓名"><el-input v-model="newName" /></el-form-item>
            <el-form-item label="角色"><el-checkbox-group v-model="newRoles"><el-checkbox v-for="role in roleOptions" :key="role" :value="role">{{ role }}</el-checkbox></el-checkbox-group></el-form-item>
            <el-button type="primary" :loading="busy" @click="createAccount">创建账号</el-button>
          </el-form>
          <el-alert v-if="firstPassword" :title="`临时密码：${firstPassword}`" type="warning" :closable="false" show-icon />
          <h3>运营统计与下钻</h3>
          <div v-if="stats" class="stats-grid">
            <div class="stat-card"><b>{{ stats.equipmentTotal }}</b><span>设备总数</span><small>正常 {{ stats.normal }} · 故障 {{ stats.fault }} · 维修中 {{ stats.repairing }} · 停用 {{ stats.disabled }}</small></div>
            <div class="stat-card"><b>{{ stats.completionRate ?? '—' }}%</b><span>完成率（{{ stats.from }} 至 {{ stats.to }}）</span><small>应检 {{ stats.dueTasks }} · 按时 {{ stats.onTimeTasks }} · 补交 {{ stats.lateTasks }} · 漏检 {{ stats.missedTasks }} · 尚未补交 {{ stats.notSubmittedTasks }}</small></div>
            <div class="stat-card"><b>{{ stats.onTimeRate ?? '—' }}%</b><span>按时率</span><small>漏检率 {{ stats.missedRate ?? '—' }}% · 系统延迟 {{ stats.systemDelayedTasks }} · 统计截止 {{ stats.cutoff }}</small></div>
             <div class="stat-card"><b>{{ stats.openRepairDetails.length }}</b><span>未结束工单</span><small>待验收 {{ stats.pendingAcceptanceDetails.length }} · 新受理 {{ stats.newRepairs }} · 已完成 {{ stats.completedRepairs }} · 已关闭 {{ stats.closedRepairs }}</small></div>
             <div class="stat-card"><b>{{ stats.averageRepairHours ?? '—' }}</b><span>平均维修小时</span><small>按首次接单至最终验收计算</small></div>
          </div>
          <details v-if="stats?.overdueDetails.length" class="drilldown"><summary>查看逾期任务明细（{{ stats.overdueDetails.length }}）</summary><div v-for="task in stats.overdueDetails" :key="task.id" class="account-row"><span>{{ task.executeDate }} · {{ task.equipmentCode }} · {{ task.assignee }} · {{ task.status }}</span></div></details>
          <details v-if="stats?.missedDetails.length" class="drilldown"><summary>查看漏检明细（{{ stats.missedDetails.length }}）</summary><div v-for="task in stats.missedDetails" :key="task.id" class="account-row"><span>{{ task.executeDate }} · {{ task.equipmentCode }} · {{ task.assignee }} · {{ task.status }}</span></div></details>
          <details v-if="stats?.systemDelayDetails.length" class="drilldown"><summary>查看系统延迟明细（{{ stats.systemDelayDetails.length }}）</summary><div v-for="task in stats.systemDelayDetails" :key="task.id" class="account-row"><span>{{ task.executeDate }} · {{ task.equipmentCode }} · {{ task.assignee }} · {{ task.status }}</span></div></details>
          <details v-if="stats?.newAssignmentDetails.length" class="drilldown"><summary>查看待派单明细（{{ stats.newAssignmentDetails.length }}）</summary><div v-for="order in stats.newAssignmentDetails" :key="order.ticketNo" class="account-row"><span>{{ order.ticketNo }} · {{ order.deviceCode }} · {{ order.createdAt }}</span></div></details>
          <details v-if="stats?.pendingAcceptanceDetails.length" class="drilldown"><summary>查看待验收工单（{{ stats.pendingAcceptanceDetails.length }}）</summary><div v-for="order in stats.pendingAcceptanceDetails" :key="order.ticketNo" class="account-row"><span>{{ order.ticketNo }} · {{ order.deviceCode }} · 报修人 {{ order.reporter }}</span></div></details>
          <details v-if="stats?.openRepairDetails.length" class="drilldown"><summary>查看未结束工单（{{ stats.openRepairDetails.length }}）</summary><div v-for="order in stats.openRepairDetails" :key="order.ticketNo" class="account-row"><span>{{ order.ticketNo }} · {{ order.deviceCode }} · {{ order.status }}</span></div></details>
          <h3>账号与角色</h3>
          <div v-for="account in accounts" :key="account.employeeNo" class="account-row">
            <div><b>{{ account.name }}</b><small>{{ account.employeeNo }} · {{ account.roles.join('、') }} · {{account.enabled?'启用':'禁用'}}</small><el-input v-model="accountReason[account.employeeNo]" placeholder="交接、角色调整或禁用原因"/><el-input v-model="handoverInspector[account.employeeNo]" placeholder="巡检接手人工号"/><el-input v-model="handoverTechnician[account.employeeNo]" placeholder="维修接手人工号"/><el-input v-model="handoverOwner[account.employeeNo]" placeholder="设备责任接手人工号"/><el-button @click="handoverAccount(account)">交接职责</el-button><el-select v-model="editRoles[account.employeeNo]" multiple placeholder="选择新角色"><el-option v-for="role in ['EMPLOYEE','INSPECTOR','TECHNICIAN','ADMIN']" :key="role" :label="role" :value="role"/></el-select><el-button @click="updateRoles(account)">更新角色</el-button><el-button v-if="account.enabled" @click="disableAccount(account)">禁用账号</el-button><el-button text type="primary" @click="resetPassword(account.employeeNo)">重置密码</el-button></div>
          </div>
          <CatalogPanel />
          <PlanPanel />
          <DispatchPanel />
          <DeferredPanel />
          </template>
          <el-button class="submit logout" size="large" @click="logout">退出登录</el-button>
        </template>
        <footer>© 2026 SmartInspect · 智巡云</footer>
      </div>
    </section>
  </main>
</template>

