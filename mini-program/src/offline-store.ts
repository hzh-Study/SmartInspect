export type StorageLike={getItem(key:string):string|null;setItem(key:string,value:string):void;removeItem(key:string):void}
export type PendingSubmission={localId:string;employeeNo:string;taskId:number;payload:Record<string,unknown>;photos:string[];status:'PENDING_SYNC'|'CONFLICT';createdAt:string;updatedAt:string;error?:string}
export type PreloadSnapshot<TTask=unknown,TDevice=unknown,TRepair=unknown>={enterpriseCode:string;employeeNo:string;tasks:TTask[];devices:TDevice[];repairs:TRepair[];fetchedAt:string}
const prefix='smartinspect.offline.v2'
const legacyPrefix='smartinspect.offline'
export function queueKey(enterpriseCode:string,employeeNo:string){return `${prefix}.queue.${encodeURIComponent(enterpriseCode)}.${encodeURIComponent(employeeNo)}`}
export function draftKey(enterpriseCode:string,employeeNo:string,taskId:number){return `${prefix}.draft.${encodeURIComponent(enterpriseCode)}.${encodeURIComponent(employeeNo)}.${taskId}`}
export function preloadKey(enterpriseCode:string,employeeNo:string){return `${prefix}.preload.${encodeURIComponent(enterpriseCode)}.${encodeURIComponent(employeeNo)}`}
function readJson<T>(storage:StorageLike,key:string,fallback:T):T{try{const raw=storage.getItem(key);if(!raw)return fallback;return JSON.parse(raw) as T}catch{return fallback}}
export function readQueue(storage:StorageLike,enterpriseCode:string,employeeNo:string):PendingSubmission[]{return readJson<PendingSubmission[]>(storage,queueKey(enterpriseCode,employeeNo),[]).filter(item=>item.employeeNo===employeeNo)}
export function writeQueue(storage:StorageLike,enterpriseCode:string,employeeNo:string,items:PendingSubmission[]):void{storage.setItem(queueKey(enterpriseCode,employeeNo),JSON.stringify(items.filter(item=>item.employeeNo===employeeNo)))}
export function upsertPending(storage:StorageLike,enterpriseCode:string,item:PendingSubmission):PendingSubmission[]{if(!enterpriseCode||!item.employeeNo||!item.taskId)throw new Error('待同步记录缺少企业、账号或任务');const items=readQueue(storage,enterpriseCode,item.employeeNo).filter(value=>value.taskId!==item.taskId);items.push(item);writeQueue(storage,enterpriseCode,item.employeeNo,items);return items}
export function removePending(storage:StorageLike,enterpriseCode:string,employeeNo:string,localId:string):PendingSubmission[]{const items=readQueue(storage,enterpriseCode,employeeNo).filter(value=>value.localId!==localId);writeQueue(storage,enterpriseCode,employeeNo,items);return items}
export function readDraft<T>(storage:StorageLike,enterpriseCode:string,employeeNo:string,taskId:number,fallback:T):T{return readJson<T>(storage,draftKey(enterpriseCode,employeeNo,taskId),fallback)}
export function writeDraft(storage:StorageLike,enterpriseCode:string,employeeNo:string,taskId:number,value:unknown):void{storage.setItem(draftKey(enterpriseCode,employeeNo,taskId),JSON.stringify(value))}
export function clearDraft(storage:StorageLike,enterpriseCode:string,employeeNo:string,taskId:number):void{storage.removeItem(draftKey(enterpriseCode,employeeNo,taskId))}
export function readPreload<TTask=unknown,TDevice=unknown,TRepair=unknown>(storage:StorageLike,enterpriseCode:string,employeeNo:string):PreloadSnapshot<TTask,TDevice,TRepair>|null{const value=readJson<PreloadSnapshot<TTask,TDevice,TRepair>|null>(storage,preloadKey(enterpriseCode,employeeNo),null);return value&&value.enterpriseCode===enterpriseCode&&value.employeeNo===employeeNo?value:null}
export function writePreload<TTask=unknown,TDevice=unknown,TRepair=unknown>(storage:StorageLike,snapshot:PreloadSnapshot<TTask,TDevice,TRepair>):void{if(!snapshot.enterpriseCode||!snapshot.employeeNo)throw new Error('预加载记录缺少企业或账号');storage.setItem(preloadKey(snapshot.enterpriseCode,snapshot.employeeNo),JSON.stringify(snapshot))}
export function migrateLegacyOffline(storage:StorageLike,enterpriseCode:string,employeeNo:string):{migrated:number;needsManualReview:boolean}{
  const legacyQueueKey=`${legacyPrefix}.queue.${employeeNo}`,legacyPreloadKey=`${legacyPrefix}.preload.${employeeNo}`
  const rawQueue=storage.getItem(legacyQueueKey),rawPreload=storage.getItem(legacyPreloadKey)
  if(rawQueue===null&&rawPreload===null)return{migrated:0,needsManualReview:false}
  if(enterpriseCode!=='default')return{migrated:0,needsManualReview:true}
  let migrated=0,needsManualReview=false
  if(rawQueue!==null){try{const items=JSON.parse(rawQueue) as PendingSubmission[];if(Array.isArray(items)&&items.every(item=>item?.employeeNo===employeeNo&&item?.taskId)){writeQueue(storage,enterpriseCode,employeeNo,items);migrated+=items.length}else needsManualReview=true}catch{needsManualReview=true}}
  let snapshot:PreloadSnapshot|null=null
  if(rawPreload!==null){try{const value=JSON.parse(rawPreload) as Partial<PreloadSnapshot>;if(value.employeeNo===employeeNo&&Array.isArray(value.tasks)&&Array.isArray(value.devices)&&Array.isArray(value.repairs)){snapshot={...value,enterpriseCode,employeeNo} as PreloadSnapshot;writePreload(storage,snapshot);migrated++}else needsManualReview=true}catch{needsManualReview=true}}
  if(snapshot){for(const task of snapshot.tasks){const taskId=(task as {id?:number})?.id;if(!Number.isFinite(taskId))continue;const legacyDraftKey=`${legacyPrefix}.draft.${employeeNo}.${taskId}`;const draft=storage.getItem(legacyDraftKey);if(draft!==null)storage.setItem(draftKey(enterpriseCode,employeeNo,taskId as number),draft);const oldLate=storage.getItem(`${legacyPrefix}.draft.${employeeNo}.${(taskId as number)+1000000}`);if(oldLate!==null)storage.setItem(draftKey(enterpriseCode,employeeNo,(taskId as number)+1000000),oldLate)}}
  return{migrated,needsManualReview}
}
export function isNetworkError(error:unknown):boolean{if(!error)return false;const message=error instanceof Error?error.message:String(error);const code=(error as {errMsg?:string}).errMsg||'';return /network|timeout|fail|offline|unconnected|网络|超时|连接/i.test(`${message} ${code}`)}
