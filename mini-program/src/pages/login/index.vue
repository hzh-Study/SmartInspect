<script setup lang="ts">
import { ref } from 'vue'
import { readQueue } from '../../offline-store'

type Session = { enterpriseCode:string; employeeNo: string; name: string; roles: string[]; mustChangePassword: boolean }
const enterpriseCode = ref('default')
const employeeNo = ref('')
const password = ref('')
const busy = ref(false)
const apiBase = import.meta.env.VITE_API_BASE_URL || 'http://127.0.0.1:8081'
function call<T>(path: string, method: 'GET' | 'POST', data?: unknown, token = ''): Promise<T> {
  return new Promise((resolve, reject) => uni.request({
    url: `${apiBase}/api${path}`, method, data,
    header: token ? { 'X-CSRF-TOKEN': token } : {},
    withCredentials: true,
    success: (response) => response.statusCode >= 200 && response.statusCode < 300 ? resolve(response.data as T) : reject(new Error(`登录失败 (${response.statusCode})`)),
    fail: reject,
  }))
}
async function login() {
  busy.value = true
  try {
    const current=uni.getStorageSync('smartinspect.session') as Session|undefined
    if(current&&(current.enterpriseCode!==enterpriseCode.value.trim()||current.employeeNo!==employeeNo.value.trim())){
      const storage={getItem:(key:string)=>{const value=uni.getStorageSync(key);return typeof value==='string'?value:value==null?'':JSON.stringify(value)},setItem:(key:string,value:string)=>uni.setStorageSync(key,value),removeItem:(key:string)=>uni.removeStorageSync(key)}
      const unsynced=readQueue(storage,current.enterpriseCode,current.employeeNo).length
      if(unsynced){const proceed=await new Promise<boolean>(resolve=>uni.showModal({title:'切换企业或账号',content:`当前账号还有 ${unsynced} 条未同步记录。切换后这些记录仍留在原企业和账号下。`,success:result=>resolve(result.confirm),fail:()=>resolve(false)}));if(!proceed)return}
    }
    const csrf = await call<{ token: string }>('/auth/csrf', 'GET')
    const session = await call<Session>('/auth/login', 'POST', { enterpriseCode: enterpriseCode.value, employeeNo: employeeNo.value, password: password.value, channel: "MOBILE" }, csrf.token)
    try {
      const miniProgramCode = await new Promise<string>((resolve, reject) => uni.login({ success: result => result.code ? resolve(result.code) : reject(new Error('微信未返回登录凭据')), fail: reject }))
      const authenticatedCsrf = await call<{ token: string }>('/auth/csrf', 'GET')
      await call<void>('/notifications/wechat/identity', 'POST', { code: miniProgramCode }, authenticatedCsrf.token)
    } catch { /* Identity binding is optional when platform credentials are not configured. */ }
    uni.setStorageSync('smartinspect.session', session)
    uni.reLaunch({ url: '/pages/workbench/index' })
  } catch (error) { uni.showToast({ title: (error as Error).message, icon: 'none' }) }
  finally { busy.value = false }
}
</script>

<template>
  <view class="screen">
    <view class="hero"><view class="mark">巡</view><text class="title">智巡云</text><text class="subtitle">园区设备巡检与维修</text></view>
    <view class="form">
      <text class="heading">员工登录</text>
      <input v-model="enterpriseCode" class="field" placeholder="企业标识" />
      <input v-model="employeeNo" class="field" placeholder="企业工号" />
      <input v-model="password" class="field" password placeholder="密码" @confirm="login" />
      <button class="submit" :loading="busy" @click="login">登录工作台</button>
      <text class="footnote">请使用管理员开设的企业账号</text>
    </view>
  </view>
</template>

<style scoped>
.screen { min-height: 100vh; padding: 90rpx 44rpx 50rpx; box-sizing: border-box; }
.hero { display:flex; flex-direction:column; align-items:center; padding:35rpx 0 70rpx; color:#fff; border-radius:28rpx; background:linear-gradient(145deg,#075ca2,#2085c8); }
.mark { display:grid; place-items:center; width:86rpx; height:86rpx; border-radius:25rpx; background:#ffffff28; font-size:48rpx; font-weight:700; }
.title { margin-top:20rpx; font-size:42rpx; font-weight:700; }.subtitle { margin-top:8rpx; color:#d4eafe; font-size:24rpx; }
.form { margin-top:42rpx; padding:38rpx 30rpx; border-radius:24rpx; background:#fff; box-shadow:0 12rpx 50rpx #163d6410; }
.heading { display:block; margin-bottom:30rpx; font-size:34rpx; font-weight:650; }.field { margin:18rpx 0; padding:25rpx 20rpx; border:1px solid #dce5ef; border-radius:12rpx; font-size:28rpx; }
.submit { margin-top:30rpx; color:#fff; background:#1677bd; font-size:30rpx; }.footnote { display:block; margin-top:25rpx; color:#8d9bad; text-align:center; font-size:22rpx; }
</style>

