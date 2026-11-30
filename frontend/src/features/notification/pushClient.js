import { initializeApp } from 'firebase/app'
import { deleteToken, getMessaging, getToken, isSupported } from 'firebase/messaging'
import { fetchPushConfig, registerPushDevice, unregisterPushDevice } from '../../api/odyssey.js'

/**
 * 이 기기의 모바일 푸시 등록·해제 (Firebase Web Messaging)
 * - Firebase 웹 설정과 VAPID 공개키는 서버(/api/v1/push/config)에서 받는다. (공개값, 서버마다 다른 Firebase 프로젝트)
 * - 알림 권한은 사용자가 버튼을 눌렀을 때만 요청한다. 거부됐으면 다시 묻지 않는다.
 * - 받은 FCM 토큰은 서버에 등록하고, 이 기기에도 기억해 로그아웃·해제 때 지운다.
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 */

const TOKEN_KEY = 'odsy.pushToken'
const SW_URL = '/sw.js'

let configPromise = null
let messagingPromise = null

/**
 * 서버가 내려주는 Firebase 웹 설정 (없으면 null). 한 번만 받는다.
 * @returns {Promise<object|null>} { apiKey, projectId, messagingSenderId, appId, vapidKey }
 */
export async function webConfig() {
  if (!configPromise) {
    configPromise = fetchPushConfig().then(
      (config) => config?.web ?? null,
      () => {
        configPromise = null
        return null
      },
    )
  }
  return configPromise
}

/** 이 브라우저의 알림 권한 상태: granted / denied / default / unsupported */
export function permissionState() {
  return typeof window !== 'undefined' && 'Notification' in window ? Notification.permission : 'unsupported'
}

/** 이 기기에 등록해 둔 토큰 (없으면 null) */
export function storedToken() {
  return localStorage.getItem(TOKEN_KEY)
}

/**
 * 이 브라우저에서 웹 푸시를 쓸 수 있는지 (서비스 워커·Push API·Firebase 지원)
 * @returns {Promise<boolean>} 지원하면 true
 */
export async function pushSupported() {
  if (!('serviceWorker' in navigator) || !('Notification' in window) || !(await webConfig())) return false
  try {
    return await isSupported()
  } catch {
    return false
  }
}

async function messaging() {
  if (!messagingPromise) {
    messagingPromise = (async () => {
      const { apiKey, projectId, messagingSenderId, appId } = await webConfig()
      return getMessaging(initializeApp({ apiKey, projectId, messagingSenderId, appId }, 'odyssey'))
    })()
  }
  return messagingPromise
}

async function currentToken() {
  const registration = await navigator.serviceWorker.register(SW_URL, { scope: '/' })
  const { vapidKey } = await webConfig()
  return getToken(await messaging(), { vapidKey, serviceWorkerRegistration: registration })
}

/**
 * 버튼을 눌렀을 때: 권한을 요청하고 이 기기를 서버에 등록한다.
 * @returns {Promise<'registered'|'denied'|'unsupported'>} 결과
 */
export async function enablePushOnThisDevice() {
  if (!(await pushSupported())) return 'unsupported'
  if (Notification.permission === 'denied') return 'denied'
  if (Notification.permission !== 'granted') {
    const result = await Notification.requestPermission()
    if (result !== 'granted') return 'denied'
  }
  const token = await currentToken()
  await registerPushDevice({ token, platform: platformName(), userAgent: navigator.userAgent.slice(0, 300) })
  localStorage.setItem(TOKEN_KEY, token)
  return 'registered'
}

/**
 * 이 기기를 해제한다. (푸시 끄기·로그아웃) 서버 해제가 실패해도 이 기기의 기록은 지운다.
 */
export async function disablePushOnThisDevice() {
  const token = storedToken()
  localStorage.removeItem(TOKEN_KEY)
  if (!token) return
  try {
    await unregisterPushDevice(token)
  } catch {
    // 이미 해제됐거나 다른 계정으로 옮겨진 기기
  }
  try {
    if (await pushSupported()) await deleteToken(await messaging())
  } catch {
    // 토큰 삭제 실패는 무시 (서버에서는 이미 해제됨)
  }
}

/**
 * 로그인할 때: 권한이 있고 이 기기를 등록했던 적이 있으면 토큰을 다시 받아 **지금 로그인한 계정으로** 다시 등록한다.
 * 토큰이 같아도 등록한다. (세션 만료 뒤 다른 계정이 같은 기기로 로그인하면 소유를 옮겨야 하므로)
 */
export async function refreshPushToken() {
  if (!storedToken() || permissionState() !== 'granted' || !(await pushSupported())) return
  try {
    const token = await currentToken()
    if (!token) return
    await registerPushDevice({ token, platform: platformName(), userAgent: navigator.userAgent.slice(0, 300) })
    localStorage.setItem(TOKEN_KEY, token)
  } catch {
    // 네트워크 오류 등은 다음 로그인 때 다시 시도
  }
}

function platformName() {
  const ua = navigator.userAgent
  if (/Android/i.test(ua)) return 'android'
  if (/iPhone|iPad/i.test(ua)) return 'ios'
  return 'desktop'
}
