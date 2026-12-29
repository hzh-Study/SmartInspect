import http from 'k6/http'
import { check, sleep } from 'k6'

const base = __ENV.API_BASE_URL || 'http://127.0.0.1:8081'
const employeeNo = __ENV.DEMO_ADMIN || 'admin'
const password = __ENV.DEMO_ADMIN_PASSWORD || 'change-me-too'

export const options = {
  scenarios: {
    equipment_search: { executor: 'constant-arrival-rate', rate: 20, timeUnit: '1s', duration: '10s', preAllocatedVUs: 30, maxVUs: 60 },
    task_list: { executor: 'constant-arrival-rate', rate: 10, timeUnit: '1s', duration: '10s', preAllocatedVUs: 20, maxVUs: 40 },
    repair_detail: { executor: 'constant-arrival-rate', rate: 10, timeUnit: '1s', duration: '10s', preAllocatedVUs: 20, maxVUs: 40 },
  },
  thresholds: {
    'http_req_duration{endpoint:equipment}': ['p(95)<2000'],
    'http_req_duration{endpoint:tasks}': ['p(95)<2000'],
    'http_req_duration{endpoint:repairs}': ['p(95)<2000'],
    'http_req_failed{endpoint:equipment}': ['rate<=0.05'],
    'http_req_failed{endpoint:tasks}': ['rate<=0.05'],
    'http_req_failed{endpoint:repairs}': ['rate<=0.05'],
    'http_reqs{endpoint:equipment}': ['count>=100'],
    'checks{endpoint:equipment}': ['rate>=0.95'],
    'http_reqs{endpoint:tasks}': ['count>=100'],
    'checks{endpoint:tasks}': ['rate>=0.95'],
    'http_reqs{endpoint:repairs}': ['count>=100'],
    'checks{endpoint:repairs}': ['rate>=0.95'],
    http_req_failed: ['rate<0.05'],
  },
}

function session() {
  const jar = new http.CookieJar()
  const csrf = http.get(`${base}/api/auth/csrf`, { jar }).json().token
  const login = http.post(`${base}/api/auth/login`, JSON.stringify({ employeeNo, password, channel: 'ADMIN' }), {
    jar, headers: { 'Content-Type': 'application/json', 'X-CSRF-TOKEN': csrf },
  })
  check(login, { 'admin login': r => r.status === 200 })
  return { jar, csrf }
}

export default function () {
  const s = session()
  const search = http.get(`${base}/api/admin/equipment`, { jar: s.jar, tags: { endpoint: 'equipment' } })
  check(search, { 'equipment list <2s': r => r.status === 200 && r.timings.duration < 2000 }, { endpoint: 'equipment' })
  const tasks = http.get(`${base}/api/admin/tasks`, { jar: s.jar, tags: { endpoint: 'tasks' } })
  check(tasks, { 'task list <2s': r => r.status === 200 && r.timings.duration < 2000 }, { endpoint: 'tasks' })
  const repairs = http.get(`${base}/api/admin/repairs`, { jar: s.jar, tags: { endpoint: 'repairs' } })
  check(repairs, { 'repair list <2s': r => r.status === 200 && r.timings.duration < 2000 }, { endpoint: 'repairs' })
  sleep(0.1)
}
