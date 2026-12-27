import { readFileSync, writeFileSync } from 'node:fs'
import { resolve } from 'node:path'

const modulePath = resolve('node_modules/@dcloudio/uni-app/dist/uni-app.es.js')
let source = readFileSync(modulePath, 'utf8')
const original = "import { shallowRef, ref, getCurrentInstance, isInSSRComponentSetup, injectHook } from 'vue';"
const intermediate = "import { shallowRef, ref, getCurrentInstance, injectHook } from 'vue';\nconst isInSSRComponentSetup = false;"
const patched = "import { shallowRef, ref, getCurrentInstance } from 'vue';\nconst isInSSRComponentSetup = false;\nconst injectHook = (lifecycle, hook, target) => { if (target) { (target[lifecycle] || (target[lifecycle] = [])).push(hook); } };"
if (source.includes(original)) source = source.replace(original, patched)
else if (source.includes(intermediate)) source = source.replace(intermediate, patched)
else if (!source.includes('const injectHook = (lifecycle, hook, target)')) throw new Error('The DCloud Vue compatibility patch no longer matches the installed uni-app runtime.')
writeFileSync(modulePath, source)
