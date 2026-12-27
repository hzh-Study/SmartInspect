export type StorageLike={getItem(key:string):string|null;setItem(key:string,value:string):void;removeItem(key:string):void}
export type PendingSubmission={localId:string;employeeNo:string;taskId:number;payload:Record<string,unknown>;photos:string[];status:'PENDING_SYNC'|'CONFLICT';createdAt:string;updatedAt:string;error?:string}
export type PreloadSnapshot<TTask=unknown,TDevice=unknown,TRepair=unknown>={employeeNo:string;tasks:TTask[];devices:TDevice[];repairs:TRepair[];fetchedAt:string}
const prefix='smartinspect.offline'
export function queueKey(employeeNo:string){return `${prefix}.queue.${employeeNo}`}
export function draftKey(employeeNo:string,taskId:number){return `${prefix}.draft.${employeeNo}.${taskId}`}
export function preloadKey(employeeNo:string){return `${prefix}.preload.${employeeNo}`}
function readJson<T>(storage:StorageLike,key:string,fallback:T):T{try{const raw=storage.getItem(key);if(!raw)return fallback;return JSON.parse(raw) as T}catch{return fallback}}
export function readQueue(storage:StorageLike,employeeNo:string):PendingSubmission[]{return readJson<PendingSubmission[]>(storage,queueKey(employeeNo),[]).filter(item=>item.employeeNo===employeeNo)}
export function writeQueue(storage:StorageLike,employeeNo:string,items:PendingSubmission[]):void{storage.setItem(queueKey(employeeNo),JSON.stringify(items.filter(item=>item.employeeNo===employeeNo)))}
export function upsertPending(storage:StorageLike,item:PendingSubmission):PendingSubmission[]{if(!item.employeeNo||!item.taskId)throw new Error('待同步记录缺少账号或任务');const items=readQueue(storage,item.employeeNo).filter(value=>value.taskId!==item.taskId);items.push(item);writeQueue(storage,item.employeeNo,items);return items}
export function removePending(storage:StorageLike,employeeNo:string,localId:string):PendingSubmission[]{const items=readQueue(storage,employeeNo).filter(value=>value.localId!==localId);writeQueue(storage,employeeNo,items);return items}
export function readDraft<T>(storage:StorageLike,employeeNo:string,taskId:number,fallback:T):T{return readJson<T>(storage,draftKey(employeeNo,taskId),fallback)}
export function writeDraft(storage:StorageLike,employeeNo:string,taskId:number,value:unknown):void{storage.setItem(draftKey(employeeNo,taskId),JSON.stringify(value))}
export function clearDraft(storage:StorageLike,employeeNo:string,taskId:number):void{storage.removeItem(draftKey(employeeNo,taskId))}
export function readPreload<TTask=unknown,TDevice=unknown,TRepair=unknown>(storage:StorageLike,employeeNo:string):PreloadSnapshot<TTask,TDevice,TRepair>|null{const value=readJson<PreloadSnapshot<TTask,TDevice,TRepair>|null>(storage,preloadKey(employeeNo),null);return value&&value.employeeNo===employeeNo?value:null}
export function writePreload<TTask=unknown,TDevice=unknown,TRepair=unknown>(storage:StorageLike,snapshot:PreloadSnapshot<TTask,TDevice,TRepair>):void{if(!snapshot.employeeNo)throw new Error('预加载记录缺少账号');storage.setItem(preloadKey(snapshot.employeeNo),JSON.stringify(snapshot))}
export function isNetworkError(error:unknown):boolean{if(!error)return false;const message=error instanceof Error?error.message:String(error);const code=(error as {errMsg?:string}).errMsg||'';return /network|timeout|fail|offline|unconnected|网络|超时|连接/i.test(`${message} ${code}`)}
