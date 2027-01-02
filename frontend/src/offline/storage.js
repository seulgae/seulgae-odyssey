const identityKey = 'odyssey-offline-member'
const dataCache = 'odyssey-research-data-v1'
export const OFFLINE_CHANGED = 'odyssey:research-offline-changed'
export const isAndroid = () => / Odyssey(?:Offline)?Android$/.test(navigator.userAgent)
export const offlineAvailable = () => isAndroid() && 'caches' in window && 'serviceWorker' in navigator
export const connectionFailed = (error) => error instanceof TypeError || error.name === 'TimeoutError' || error.status >= 500

let account = null
let usingLocal = false
let scheduled = Promise.resolve()
const snapshotPath = (id) => '/_odyssey/research-data/' + encodeURIComponent(id)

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
  if (!snapshot) return null
  return snapshot.member
}

export const localResearchActive = () => usingLocal
export const offlineAccount = () => account

export function showLocalResearch(active) {
  if (usingLocal === active) return
  usingLocal = active
  window.dispatchEvent(new Event(OFFLINE_CHANGED))
}

export async function readSnapshot(id = account?.memberId) {
  if (id == null || !offlineAvailable()) return null
  const data = await caches.open(dataCache)
  return (await data.match(snapshotPath(id)))?.json() ?? null
}

export async function writeSnapshot(snapshot) {
  if (account?.memberId !== snapshot.member.memberId) throw new Error('로그인 계정이 바뀌었습니다.')
  const data = await caches.open(dataCache)
  await data.put(snapshotPath(snapshot.member.memberId), new Response(JSON.stringify(snapshot), {
    headers: { 'Content-Type': 'application/json' },
  }))
  if (account?.memberId === snapshot.member.memberId) {
    localStorage.setItem(identityKey, String(snapshot.member.memberId))
    window.dispatchEvent(new Event(OFFLINE_CHANGED))
  }
}

export function serializedWork(task) {
  const next = scheduled.then(task)
  scheduled = next.catch(() => {})
  return next
}

export async function prepareShell() {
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
