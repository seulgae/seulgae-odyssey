import { initializeApp } from 'firebase/app'
import { deleteToken, getMessaging, getToken, isSupported } from 'firebase/messaging'
import { registerPushDevice, unregisterPushDevice } from '../../api/odyssey.js'

/**
 * 이 기기의 모바일 푸시 등록·해제 (Firebase Web Messaging)
 * - Firebase 웹 설정과 VAPID 공개키는 빌드 환경변수(VITE_FIREBASE_*)로 받는다. (공개값, 비밀 아님)
 * - 알림 권한은 사용자가 버튼을 눌렀을 때만 요청한다. 거부됐으면 다시 묻지 않는다.
 * - 받은 FCM 토큰은 서버에 등록하고, 이 기기에도 기억해 로그아웃·해제 때 지운다.
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 */

const TOKEN_KEY = 'odsy.pushToken'
const SW_URL = '/sw.js'

const firebaseConfig = {
  apiKey: import.meta.env.VITE_FIREBASE_API_KEY,
  projectId: import.meta.env.VITE_FIREBASE_PROJECT_ID,
  messagingSenderId: import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID,
  appId: import.meta.env.VITE_FIREBASE_APP_ID,
}
const vapidKey = import.meta.env.VITE_FIREBASE_VAPID_KEY

let messagingPromise = null

/** 이 빌드에 Firebase 웹 설정이 들어 있는지 */
export const pushConfigured = Boolean(firebaseConfig.apiKey && firebaseConfig.projectId && firebaseConfig.appId && vapidKey)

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
  if (!pushConfigured || !('serviceWorker' in navigator) || !('Notification' in window)) return false
  try {
    return await isSupported()
  } catch {
    return false
  }
}

async function messaging() {
  if (!messagingPromise) {
    messagingPromise = (async () => getMessaging(initializeApp(firebaseConfig, 'odyssey')))()
  }
  return messagingPromise
}

async function currentToken() {
  const registration = await navigator.serviceWorker.register(SW_URL, { scope: '/' })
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
 * 앱을 열 때: 권한이 있고 이전에 등록했으면 토큰을 다시 받아 바뀌었으면 갱신한다.
 */
export async function refreshPushToken() {
  if (!storedToken() || permissionState() !== 'granted' || !(await pushSupported())) return
  try {
    const token = await currentToken()
    if (token && token !== storedToken()) {
      await registerPushDevice({ token, platform: platformName(), userAgent: navigator.userAgent.slice(0, 300) })
      localStorage.setItem(TOKEN_KEY, token)
    }
  } catch {
    // 네트워크 오류 등은 다음에 다시 시도
  }
}

function platformName() {
  const ua = navigator.userAgent
  if (/Android/i.test(ua)) return 'android'
  if (/iPhone|iPad/i.test(ua)) return 'ios'
  return 'desktop'
}
