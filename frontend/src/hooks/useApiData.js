import { useCallback, useEffect, useState } from 'react'

/**
 * 목록·대시보드 조회용 훅.
 * load 는 컴포넌트 밖에서 정의된 함수(참조가 바뀌지 않는 함수)를 넘긴다.
 * reload() 를 부르면 기존 데이터를 유지한 채 다시 불러온다. (깜빡임 방지)
 */
export default function useApiData(load) {
  const [state, setState] = useState({ data: null, error: null, loading: true })
  const [version, setVersion] = useState(0)

  useEffect(() => {
    let alive = true
    load().then(
      (data) => alive && setState({ data, error: null, loading: false }),
      (error) => alive && setState((prev) => ({ ...prev, error, loading: false })),
    )
    return () => {
      alive = false
    }
  }, [load, version])

  const reload = useCallback(() => setVersion((v) => v + 1), [])

  return { ...state, reload }
}
