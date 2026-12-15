import { useCallback, useEffect, useState } from 'react'
import { api } from './api'

/** Loads a GET endpoint and reloads whenever `tick` changes (a live update arrived). */
export function useLoad(path, tick) {
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const reload = useCallback(() => {
    const controller = new AbortController()
    api(path, 'GET', undefined, controller.signal)
      .then((d) => { setData(d); setError('') })
      .catch((e) => { if (e.name !== 'AbortError') setError(e.message) })
    return () => controller.abort()
  }, [path])
  useEffect(() => {
    const cancel = reload()
    return cancel
  }, [reload, tick])
  return { data, error, reload }
}
