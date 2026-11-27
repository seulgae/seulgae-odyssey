import { useAuth } from '../auth/authContext.js'
import useApiData from './useApiData.js'

// 로그인 상태 확인 중에는 끝나지 않는 요청으로 '불러오는 중' 을 유지한다.
const pending = () => new Promise(() => {})
const guestLoaders = new Map()

function guestLoader(empty) {
  if (!guestLoaders.has(empty)) {
    guestLoaders.set(empty, () => Promise.resolve(empty))
  }
  return guestLoaders.get(empty)
}

/**
 * 회원 데이터 조회 훅.
 * - 로그인했으면 load 로 서버에서 불러온다.
 * - 로그인 전(둘러보기)이면 서버에 요청하지 않고 empty 를 그대로 쓴다. (401 이 나지 않도록)
 * - 로그인·로그아웃하면 자동으로 다시 불러온다.
 * load 와 empty 는 컴포넌트 밖에서 만든 값(참조가 바뀌지 않는 값)을 넘긴다.
 * @author seulgae
 * @version 1.0, 둘러보기 후 필요할 때 로그인
 * @see "useApiData"
 * @param {() => Promise<any>} load 회원 데이터 조회 함수
 * @param {any} empty 로그인 전에 보여줄 빈 데이터
 * @returns {{ data: any, error: any, loading: boolean, reload: () => void, isGuest: boolean }} 조회 결과
 */
export default function useMemberData(load, empty) {
  const { status } = useAuth()
  const loader = status === 'member' ? load : status === 'guest' ? guestLoader(empty) : pending
  return { ...useApiData(loader), isGuest: status === 'guest' }
}
