const identityKey = 'odyssey-offline-member'
const dataCache = 'odyssey-research-data-v1'
export const OFFLINE_CHANGED = 'odyssey:research-offline-changed'
export const packagedAndroid = import.meta.env.VITE_ODYSSEY_ANDROID_BUNDLE === 'true'
export const isAndroid = () => / Odyssey(?:Offline)?Android$/.test(navigator.userAgent)
export const offlineAvailable = () => 'caches' in window && (packagedAndroid || (isAndroid() && 'serviceWorker' in navigator))
export const connectionFailed = (error) => error instanceof TypeError || error.name === 'TimeoutError' || error.status >= 500

let account = null
let usingLocal = false
let scheduled = Promise.resolve()
const snapshotPath = (id) => '/_odyssey/research-data/' + encodeURIComponent(id)
const jobsPath = (id) => '/_odyssey/jobs-data/' + encodeURIComponent(id)

export function setOfflineAccount(member, local = false) {
  if (!offlineAvailable()) return
  account = member
  usingLocal = local
  if (member == null || String(member.memberId) !== localStorage.getItem(identityKey)) {
    localStorage.removeItem(identityKey)
  }
}

export async function restoreOfflineAccount() {
  if (!offlineAvailable()) return null
  const id = localStorage.getItem(identityKey)
  if (!id) return null
  const snapshot = await readSnapshot(id)
  return snapshot?.member ?? (packagedAndroid ? (await readSavedJobs(id))?.member : null)
}

export const localResearchActive = () => usingLocal
export const offlineAccount = () => account

export function showLocalResearch(active) {
  if (usingLocal === active) return
  usingLocal = active
  window.dispatchEvent(new Event(OFFLINE_CHANGED))
}

export async function readSnapshot(id = account?.memberId) {
  return readLocalData(snapshotPath, id)
}

export async function readSavedJobs(id = account?.memberId) {
  return readLocalData(jobsPath, id)
}

async function readLocalData(path, id) {
  if (id == null || !offlineAvailable()) return null
  const data = await caches.open(dataCache)
  return (await data.match(path(id)))?.json() ?? null
}

export async function writeSnapshot(snapshot) {
  await writeLocalData(snapshotPath, snapshot)
  window.dispatchEvent(new Event(OFFLINE_CHANGED))
}

export async function writeSavedJobs(member, items) {
  await writeLocalData(jobsPath, { member, items })
}

async function writeLocalData(path, record) {
  if (account?.memberId !== record.member.memberId) throw new Error('로그인 계정이 바뀌었습니다.')
  const data = await caches.open(dataCache)
  await data.put(path(record.member.memberId), new Response(JSON.stringify(record), {
    headers: { 'Content-Type': 'application/json' },
  }))
  if (account?.memberId === record.member.memberId) {
    localStorage.setItem(identityKey, String(record.member.memberId))
  }
}

export function serializedWork(task) {
  const next = scheduled.then(task)
  scheduled = next.catch(() => {})
  return next
}

export async function prepareShell() {
  if (packagedAndroid) return
  const registration = await navigator.serviceWorker.register('/research-offline.js')
  if (registration.active) return
  const worker = registration.installing ?? registration.waiting
  if (!worker) throw new Error('오프라인 화면을 준비하지 못했습니다.')
  await new Promise((resolve, reject) => {
    const check = () => {
      if (worker.state === 'activated') {
        worker.removeEventListener('statechange', check)
        resolve()
      }
      if (worker.state === 'redundant') {
        worker.removeEventListener('statechange', check)
        reject(new Error('오프라인 화면을 준비하지 못했습니다.'))
      }
    }
    worker.addEventListener('statechange', check)
    check()
  })
}
