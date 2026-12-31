<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import QRCode from 'qrcode'
type Location = { id: number; name: string }
type Category = { id: number; name: string }
type Equipment = { id: number; code: string; name: string; category: string; location: string; status: string; repairStatus: string }
type Impact = { futureTasks: { id:number; executeDate:string; windowEnd:string; status:string }[]; overdueTasks: { id:number; executeDate:string; windowEnd:string; status:string }[]; openRepairTickets: string[] }
type Attachment = { id:number; kind:string; name:string; uploadedBy:string; uploadedAt:string }
type StatusEvent = { previousStatus:string; newStatus:string; actor:string; reason:string; createdAt:string }
const locations = ref<Location[]>([])
const categories = ref<Category[]>([])
const equipment = ref<Equipment[]>([])
const locationName = ref('')
const categoryName = ref('')
const deviceCode = ref('')
const deviceName = ref('')
const ownerEmployeeNo = ref('')
const categoryId = ref<number | undefined>()
const locationId = ref<number | undefined>()
const itemName = ref<Record<number, string>>({})
const itemStandard = ref<Record<number, string>>({})
const busy = ref(false)
const searchQ = ref('')
const searchStatus = ref('')
const searchOwner = ref('')
const searchCategory = ref<number | undefined>()
const searchLocation = ref<number | undefined>()
const impact = ref<Impact | null>(null)
const impactDevice = ref<Equipment | null>(null)
const actionReason = ref('')
const selectedDevice=ref<Equipment|null>(null),attachments=ref<Attachment[]>([]),statusHistory=ref<StatusEvent[]>([]),attachmentKind=ref('MANUAL')
const warrantyProvider=ref(''),warrantyExpiry=ref(''),warrantyNotes=ref('')
let token = ''
async function call<T>(path: string, data?: unknown, method: 'GET'|'POST'|'PUT'|'DELETE' = data === undefined ? 'GET' : 'POST'): Promise<T> {
  if (!token) token = (await fetch('/api/auth/csrf', { credentials: 'same-origin' }).then(r => r.json())).token
  const response = await fetch(`/api${path}`, {
    method, credentials: 'same-origin',
    headers: data === undefined ? {} : { 'Content-Type': 'application/json', 'X-CSRF-TOKEN': token },
    body: data === undefined ? undefined : JSON.stringify(data),
  })
  if (!response.ok) { const body = await response.json().catch(() => null); throw new Error(body?.detail ?? `请求失败 (${response.status})`) }
  return response.status === 204 ? undefined as T : response.json() as Promise<T>
}
async function load() {
  try {
    const query = new URLSearchParams()
    if (searchQ.value.trim()) query.set('q', searchQ.value.trim())
    if (searchStatus.value) query.set('status', searchStatus.value)
    if (searchOwner.value.trim()) query.set('ownerEmployeeNo', searchOwner.value.trim())
    if (searchCategory.value) query.set('categoryId', String(searchCategory.value))
    if (searchLocation.value) query.set('locationId', String(searchLocation.value))
    const equipmentPath: string = query.toString() ? `/admin/equipment/search?${query.toString()}` : '/admin/equipment'
    locations.value = await call<Location[]>('/admin/locations'); categories.value = await call<Category[]>('/admin/categories'); equipment.value = await call<Equipment[]>(equipmentPath)
  } catch (error) { ElMessage.error((error as Error).message) }
}
async function printLabels(devices: Equipment[]) {
  if (!devices.length) { ElMessage.warning('没有可打印的设备'); return }
  const printWindow = window.open('', '_blank')
  if (!printWindow) { ElMessage.error('浏览器阻止了打印窗口'); return }
  try {
    printWindow.document.title='设备二维码标签'
    const style=printWindow.document.createElement('style');style.textContent='body{display:flex;flex-wrap:wrap;gap:12px;font:14px sans-serif}.label{border:1px solid #444;padding:10px;break-inside:avoid;text-align:center;width:180px}canvas{display:block;margin:auto}';printWindow.document.head.appendChild(style)
    for(const device of devices){
      const label=await call<{code:string;name:string;category:string;location:string;qrPayload:string}>(`/admin/equipment/${device.id}/label`)
      const box=printWindow.document.createElement('div');box.className='label';const canvas=printWindow.document.createElement('canvas');await QRCode.toCanvas(canvas,label.qrPayload,{width:160,margin:1});box.appendChild(canvas)
      for(const text of [label.code,label.name,`${label.category} · ${label.location}`]){const line=printWindow.document.createElement('div');line.textContent=text;box.appendChild(line)}printWindow.document.body.appendChild(box)
    }
    printWindow.focus();printWindow.print()
  } catch (error) { printWindow.close(); ElMessage.error((error as Error).message) }
}
async function showLabel(device: Equipment) { await printLabels([device]) }
async function removeCategory(category: Category) {
  try {
    if (!(await ElMessageBox.confirm(`删除分类 ${category.name}？`, '确认', { type: 'warning' }))) return
    await call(`/admin/categories/${category.id}`, undefined, 'DELETE')
    await load(); ElMessage.success('分类已删除')
  } catch (error) { ElMessage.error((error as Error).message) }
}
async function removeLocation(location: Location) {
  try {
    if (!(await ElMessageBox.confirm(`删除位置 ${location.name}？`, '确认', { type: 'warning' }))) return
    await call(`/admin/locations/${location.id}`, undefined, 'DELETE')
    await load(); ElMessage.success('位置已删除')
  } catch (error) { ElMessage.error((error as Error).message) }
}
async function createLocation() { await save(async () => { await call('/admin/locations', { name: locationName.value }); locationName.value = ''; await load() }) }
async function createCategory() { await save(async () => { await call('/admin/categories', { name: categoryName.value }); categoryName.value = ''; await load() }) }
async function createDevice() { await save(async () => { await call('/admin/equipment', { code: deviceCode.value, name: deviceName.value, categoryId: categoryId.value, locationId: locationId.value, ownerEmployeeNo: ownerEmployeeNo.value }); deviceCode.value = ''; deviceName.value = ''; ownerEmployeeNo.value = ''; await load() }) }
async function createItem(device: Equipment) { await save(async () => { await call(`/admin/equipment/${device.id}/inspection-items`, { name: itemName.value[device.id], standard: itemStandard.value[device.id], sortOrder: 1 }); itemName.value[device.id] = ''; itemStandard.value[device.id] = '' }) }
async function save(action: () => Promise<void>) { busy.value = true; try { await action(); ElMessage.success('已保存') } catch (error) { ElMessage.error((error as Error).message) } finally { busy.value = false } }
async function showImpact(device: Equipment) { try { impactDevice.value = device; impact.value = await call<Impact>(`/admin/equipment/${device.id}/disable-impact`); actionReason.value = '' } catch (error) { ElMessage.error((error as Error).message) } }
async function disableDevice(device: Equipment) { if (!actionReason.value.trim()) { ElMessage.warning('请填写停用原因'); return } await save(async () => { await call(`/admin/equipment/${device.id}/disable`, { reason: actionReason.value }); impact.value = null; impactDevice.value = null; await load() }) }
async function enableDevice(device: Equipment) { await save(async () => { await call(`/admin/equipment/${device.id}/enable`, {}); await load() }) }
async function archiveDevice(device: Equipment) { await save(async () => { await call(`/admin/equipment/${device.id}/archive`, {}); await load() }) }
async function scrapDevice(device:Equipment){try{const {value}=await ElMessageBox.prompt('报废后不能恢复，请填写原因',device.name,{inputPattern:/\S+/,inputErrorMessage:'请填写原因'});await call(`/admin/equipment/${device.id}/scrap`,{reason:value.trim()});await load();ElMessage.success('设备已报废')}catch(error){if(error!=='cancel')ElMessage.error((error as Error).message)}}
async function showDetails(device:Equipment){try{selectedDevice.value=device;const [warranty,files,history]=await Promise.all([call<{provider:string|null;expiresOn:string|null;notes:string|null}>(`/admin/equipment/${device.id}/warranty`),call<Attachment[]>(`/admin/equipment/${device.id}/attachments`),call<StatusEvent[]>(`/admin/equipment/${device.id}/status-history`)]);warrantyProvider.value=warranty.provider||'';warrantyExpiry.value=warranty.expiresOn||'';warrantyNotes.value=warranty.notes||'';attachments.value=files;statusHistory.value=history}catch(error){ElMessage.error((error as Error).message)}}
async function saveWarranty(){if(!selectedDevice.value)return;await save(async()=>{await call(`/admin/equipment/${selectedDevice.value!.id}/warranty`,{provider:warrantyProvider.value||null,expiresOn:warrantyExpiry.value||null,notes:warrantyNotes.value||null},'PUT');await showDetails(selectedDevice.value!)})}
async function uploadAttachment(event:Event){const file=(event.target as HTMLInputElement).files?.[0],device=selectedDevice.value;if(!file||!device)return;try{if(!token)token=(await fetch('/api/auth/csrf').then(r=>r.json())).token;const body=new FormData();body.append('kind',attachmentKind.value);body.append('file',file);const result=await fetch(`/api/admin/equipment/${device.id}/attachments`,{method:'POST',credentials:'same-origin',headers:{'X-CSRF-TOKEN':token},body});if(!result.ok)throw new Error(`上传失败 (${result.status})`);await showDetails(device);ElMessage.success('附件已上传')}catch(error){ElMessage.error((error as Error).message)}finally{(event.target as HTMLInputElement).value=''}}
async function downloadAttachment(file:Attachment){if(!selectedDevice.value)return;try{const result=await fetch(`/api/admin/equipment/${selectedDevice.value.id}/attachments/${file.id}`,{credentials:'same-origin'});if(!result.ok)throw new Error(`下载失败 (${result.status})`);const url=URL.createObjectURL(await result.blob()),a=document.createElement('a');a.href=url;a.download=file.name;a.click();URL.revokeObjectURL(url)}catch(error){ElMessage.error((error as Error).message)}}
onMounted(load)
</script>
<template>
  <section class="catalog">
    <h2>园区与设备档案</h2>
    <div class="catalog-grid">
      <div class="catalog-card"><h3>新增位置</h3><el-input v-model="locationName" placeholder="例如：地下车库 B2"/><el-button type="primary" :loading="busy" @click="createLocation">保存位置</el-button><small v-for="item in locations" :key="item.id">{{ item.name }} <el-button text type="danger" @click="removeLocation(item)">删除</el-button></small></div>
      <div class="catalog-card"><h3>新增设备分类</h3><el-input v-model="categoryName" placeholder="例如：排水泵"/><el-button type="primary" :loading="busy" @click="createCategory">保存分类</el-button><small v-for="item in categories" :key="item.id">{{ item.name }} <el-button text type="danger" @click="removeCategory(item)">删除</el-button></small></div>
      <div class="catalog-card"><h3>新增设备</h3><el-input v-model="deviceCode" placeholder="设备编号"/><el-input v-model="deviceName" placeholder="设备名称"/><el-input v-model="ownerEmployeeNo" placeholder="责任人工号"/><el-select v-model="categoryId" placeholder="选择分类"><el-option v-for="item in categories" :key="item.id" :label="item.name" :value="item.id"/></el-select><el-select v-model="locationId" placeholder="选择位置"><el-option v-for="item in locations" :key="item.id" :label="item.name" :value="item.id"/></el-select><el-button type="primary" :loading="busy" @click="createDevice">保存设备</el-button></div>
    </div>
    <div class="search-bar"><el-input v-model="searchQ" placeholder="按名称、编号、分类或位置搜索" clearable /><el-select v-model="searchStatus" placeholder="状态"><el-option label="启用" value="ENABLED"/><el-option label="停用" value="DISABLED"/><el-option label="归档" value="ARCHIVED"/><el-option label="报废" value="SCRAPPED"/></el-select><el-input v-model="searchOwner" placeholder="责任人工号" clearable /><el-select v-model="searchCategory" placeholder="分类（含下级）" clearable><el-option v-for="item in categories" :key="item.id" :label="item.name" :value="item.id"/></el-select><el-select v-model="searchLocation" placeholder="位置（含下级）" clearable><el-option v-for="item in locations" :key="item.id" :label="item.name" :value="item.id"/></el-select><el-button type="primary" @click="load">搜索</el-button></div>
    <el-button @click="printLabels(equipment)">打印当前筛选结果的二维码标签</el-button><h3>检查项</h3>
    <div v-if="selectedDevice" class="catalog-card"><h3>{{selectedDevice.code}} · 设备资料</h3><el-input v-model="warrantyProvider" placeholder="保修厂商"/><el-date-picker v-model="warrantyExpiry" type="date" value-format="YYYY-MM-DD" placeholder="保修到期日"/><el-input v-model="warrantyNotes" placeholder="保修说明"/><el-button @click="saveWarranty">保存保修信息</el-button><el-select v-model="attachmentKind"><el-option label="说明书" value="MANUAL"/><el-option label="图纸" value="DRAWING"/><el-option label="其他" value="OTHER"/></el-select><input type="file" accept="application/pdf,image/png,image/jpeg" @change="uploadAttachment"/><small>附件支持 PDF、PNG、JPEG，最大 1 MB</small><div v-for="file in attachments" :key="file.id"><el-button text @click="downloadAttachment(file)">{{file.kind}} · {{file.name}}</el-button></div><h3>设备状态记录</h3><small v-for="(event,index) in statusHistory" :key="index">{{event.createdAt}} · {{event.previousStatus}} → {{event.newStatus}} · {{event.actor}} · {{event.reason}}</small><el-button text @click="selectedDevice=null">关闭资料</el-button></div>
    <div v-for="device in equipment" :key="device.id" class="device-row"><div><b>{{ device.name }}</b><small>{{ device.code }} · {{ device.category }} · {{ device.location }} · {{ device.status }} · {{ device.repairStatus }}</small><div class="item-form"><el-input v-model="itemName[device.id]" placeholder="检查项名称"/><el-input v-model="itemStandard[device.id]" placeholder="检查标准"/><el-button text type="primary" @click="createItem(device)">添加检查项</el-button><el-button text @click="showLabel(device)">打印标签</el-button><el-button text @click="showDetails(device)">资料与状态</el-button><el-button v-if="device.status==='DISABLED'" text type="danger" @click="scrapDevice(device)">报废</el-button><el-button v-if="device.status==='ENABLED'" text type="danger" @click="showImpact(device)">停用</el-button><el-button v-if="device.status==='DISABLED'" text type="primary" @click="enableDevice(device)">恢复</el-button><el-button v-if="device.status==='DISABLED'" text type="warning" @click="archiveDevice(device)">归档</el-button></div></div>
      <div v-if="impactDevice?.id===device.id && impact" class="impact-panel"><b>停用影响预览</b><p>将取消 {{ impact.futureTasks.length }} 条未到期任务；保留 {{ impact.overdueTasks.length }} 条逾期记录；未结束工单 {{ impact.openRepairTickets.length }} 张（归档前必须处理）。</p><p v-if="impact.futureTasks.length">未来任务：{{ impact.futureTasks.map(t=>`${t.executeDate} ${t.windowEnd}`).join('、') }}</p><p v-if="impact.overdueTasks.length">逾期记录：{{ impact.overdueTasks.map(t=>t.executeDate).join('、') }}</p><p v-if="impact.openRepairTickets.length">工单：{{ impact.openRepairTickets.join('、') }}</p><div class="item-form"><el-input v-model="actionReason" placeholder="停用原因（必填）"/><el-button type="danger" :loading="busy" @click="disableDevice(device)">确认停用</el-button><el-button text @click="impact=null;impactDevice=null">取消</el-button></div></div>
    </div>
  </section>
</template>
<style scoped>
.catalog { margin-top:38px; border-top:1px solid #e8eef5; padding-top:12px; }.catalog h2 { font-size:21px; }.catalog h3 { font-size:15px; margin:5px 0 12px; }.search-bar{display:flex;gap:8px;margin:12px 0}.search-bar .el-input,.search-bar .el-select{flex:1}.catalog-grid { display:grid; grid-template-columns:repeat(2,minmax(0,1fr)); gap:12px; }.catalog-card { display:flex; flex-direction:column; gap:10px; padding:16px; border:1px solid #e5edf5; border-radius:12px; }.catalog-card small,.device-row small { display:block; color:#8090a2; margin-top:5px; }.device-row { padding:13px 0; border-bottom:1px solid #e8eef5; }.item-form { display:flex; gap:8px; margin-top:11px; }.item-form .el-input { max-width:160px; }.impact-panel{margin-top:10px;padding:10px;border:1px solid #f3d19c;border-radius:8px;background:#fffaf0}.impact-panel p{margin:5px 0;color:#80653a}@media(max-width:740px){.catalog-grid{grid-template-columns:1fr}.item-form{flex-wrap:wrap}}
</style>

