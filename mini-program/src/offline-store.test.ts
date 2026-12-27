import { describe, expect, it } from 'vitest'
import { clearDraft, isNetworkError, readDraft, readPreload, readQueue, removePending, upsertPending, writeDraft, writePreload } from './offline-store'
const memory=()=>{const data=new Map<string,string>();return{getItem:k=>data.get(k)??null,setItem:(k,v)=>data.set(k,v),removeItem:k=>data.delete(k)}}
describe('离线本地存储',()=>{
  it('按账号隔离草稿、预加载和待同步队列',()=>{
    const storage=memory()
    writeDraft(storage,'alice',7,{outcome:'NORMAL'})
    writeDraft(storage,'bob',7,{outcome:'ABNORMAL'})
    expect(readDraft(storage,'alice',7,null)).toEqual({outcome:'NORMAL'})
    expect(readDraft(storage,'bob',7,null)).toEqual({outcome:'ABNORMAL'})
    writePreload(storage,{employeeNo:'alice',tasks:[1],devices:['P-1'],repairs:[],fetchedAt:'2026-12-27T10:00:00+08:00'})
    expect(readPreload(storage,'alice')?.tasks).toEqual([1])
    expect(readPreload(storage,'bob')).toBeNull()
    clearDraft(storage,'alice',7)
    expect(readDraft(storage,'alice',7,null)).toBeNull()
  })
  it('待同步按任务去重并支持完成后移除',()=>{
    const storage=memory()
    const base={localId:'local-1',employeeNo:'alice',taskId:9,payload:{verifiedDeviceCode:'P-1'},photos:['photo'],status:'PENDING_SYNC' as const,createdAt:'2026-12-27T10:00:00+08:00',updatedAt:'2026-12-27T10:00:00+08:00'}
    upsertPending(storage,base)
    upsertPending(storage,{...base,localId:'local-2',photos:['photo','photo2']})
    expect(readQueue(storage,'alice')).toHaveLength(1)
    expect(readQueue(storage,'alice')[0].photos).toEqual(['photo','photo2'])
    removePending(storage,'alice','local-2')
    expect(readQueue(storage,'alice')).toHaveLength(0)
    expect(readQueue(storage,'bob')).toHaveLength(0)
  })
  it('识别网络失败但不把业务冲突当成离线',()=>{
    expect(isNetworkError(new Error('request:fail timeout'))).toBe(true)
    expect(isNetworkError({errMsg:'request:fail'})).toBe(true)
    expect(isNetworkError(new Error('任务已提交'))).toBe(false)
  })
})
