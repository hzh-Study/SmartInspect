import { describe, expect, it } from 'vitest'
import { clearDraft, isNetworkError, migrateLegacyOffline, readDraft, readPreload, readQueue, removePending, upsertPending, writeDraft, writePreload } from './offline-store'
const memory=()=>{const data=new Map<string,string>();return{getItem:k=>data.get(k)??null,setItem:(k,v)=>data.set(k,v),removeItem:k=>data.delete(k)}}
describe('离线本地存储',()=>{
  it('按企业与账号隔离草稿、预加载和待同步队列',()=>{
    const storage=memory()
    writeDraft(storage,'tenant-a','alice',7,{outcome:'NORMAL'})
    writeDraft(storage,'tenant-a','bob',7,{outcome:'ABNORMAL'})
    expect(readDraft(storage,'tenant-a','alice',7,null)).toEqual({outcome:'NORMAL'})
    expect(readDraft(storage,'tenant-a','bob',7,null)).toEqual({outcome:'ABNORMAL'})
    expect(readDraft(storage,'tenant-b','alice',7,null)).toBeNull()
    writePreload(storage,{enterpriseCode:'tenant-a',employeeNo:'alice',tasks:[1],devices:['P-1'],repairs:[],fetchedAt:'2026-12-27T10:00:00+08:00'})
    expect(readPreload(storage,'tenant-a','alice')?.tasks).toEqual([1])
    expect(readPreload(storage,'tenant-b','alice')).toBeNull()
    clearDraft(storage,'tenant-a','alice',7)
    expect(readDraft(storage,'tenant-a','alice',7,null)).toBeNull()
  })
  it('待同步按任务去重并支持完成后移除',()=>{
    const storage=memory()
    const base={localId:'local-1',employeeNo:'alice',taskId:9,payload:{verifiedDeviceCode:'P-1'},photos:['photo'],status:'PENDING_SYNC' as const,createdAt:'2026-12-27T10:00:00+08:00',updatedAt:'2026-12-27T10:00:00+08:00'}
    upsertPending(storage,'tenant-a',base)
    upsertPending(storage,'tenant-a',{...base,localId:'local-2',photos:['photo','photo2']})
    expect(readQueue(storage,'tenant-a','alice')).toHaveLength(1)
    expect(readQueue(storage,'tenant-a','alice')[0].photos).toEqual(['photo','photo2'])
    removePending(storage,'tenant-a','alice','local-2')
    expect(readQueue(storage,'tenant-a','alice')).toHaveLength(0)
    expect(readQueue(storage,'tenant-b','alice')).toHaveLength(0)
  })
  it('仅把可确认属于默认企业原账号的旧队列和预加载迁入新命名空间',()=>{
    const storage=memory()
    storage.setItem('smartinspect.offline.queue.alice',JSON.stringify([{localId:'local-1',employeeNo:'alice',taskId:9,payload:{},photos:[],status:'PENDING_SYNC',createdAt:'x',updatedAt:'x'}]))
    storage.setItem('smartinspect.offline.preload.alice',JSON.stringify({employeeNo:'alice',tasks:[9],devices:[],repairs:[],fetchedAt:'x'}))
    expect(migrateLegacyOffline(storage,'default','alice')).toEqual({migrated:2,needsManualReview:false})
    expect(readQueue(storage,'default','alice')).toHaveLength(1)
    expect(readPreload(storage,'default','alice')?.tasks).toEqual([9])
  })
  it('不猜测其他企业或工号不匹配的旧记录归属，并保留旧记录',()=>{
    const storage=memory()
    storage.setItem('smartinspect.offline.queue.alice',JSON.stringify([{localId:'local-1',employeeNo:'other',taskId:9,payload:{},photos:[],status:'PENDING_SYNC',createdAt:'x',updatedAt:'x'}]))
    expect(migrateLegacyOffline(storage,'tenant-b','alice')).toEqual({migrated:0,needsManualReview:true})
    expect(storage.getItem('smartinspect.offline.queue.alice')).not.toBeNull()
    expect(readQueue(storage,'tenant-b','alice')).toHaveLength(0)
  })
  it('识别网络失败但不把业务冲突当成离线',()=>{
    expect(isNetworkError(new Error('request:fail timeout'))).toBe(true)
    expect(isNetworkError({errMsg:'request:fail'})).toBe(true)
    expect(isNetworkError(new Error('任务已提交'))).toBe(false)
  })
})
