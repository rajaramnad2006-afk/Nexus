import { useState } from 'react'
import { useLoad } from './hooks'

export default function Executions({ tick, api }) {
  const { data, error, reload } = useLoad('/executions', tick)
  const [detail, setDetail] = useState(null)
  const [advice, setAdvice] = useState('')
  const [message, setMessage] = useState('')

  const open = async (id) => {
    try { setAdvice(''); setDetail(await api(`/executions/${id}`)) } catch (e) { setMessage(e.message) }
  }
  const action = async (id, name) => {
    try { await api(`/executions/${id}/${name}`, 'POST'); setMessage(''); reload(); open(id) } catch (e) { setMessage(e.message) }
  }
  const diagnose = async (id) => {
    try { setAdvice((await api(`/executions/${id}/advice`)).advice) } catch (e) { setMessage(e.message) }
  }

  return (
    <>
      {(message || error) && <p className="error">{message || error}</p>}
      {detail && (
        <div className="card">
          <h3>Execution #{detail.execution.id} <span className={`badge ${detail.execution.status}`}>{detail.execution.status}</span></h3>
          {detail.execution.errorMessage && <p className="error">{detail.execution.errorMessage}</p>}
          <ul>
            {detail.steps.map((s, i) => <li key={i}>{s.stepNo}. {s.stepType}: {s.status} ({s.durationMs} ms) {s.message}</li>)}
          </ul>
          {detail.retries.map((r, i) => (
            <p className="muted" key={i}>Retry of step {r.stepNo}, attempt {r.attempt}, waited {r.delayMs} ms: {r.error}</p>
          ))}
          {advice && <p className="notice">{advice}</p>}
          <div className="row">
            {detail.execution.status === 'FAILED' && <button onClick={() => action(detail.execution.id, 'retry')}>Retry</button>}
            {detail.execution.status === 'FAILED' && <button onClick={() => diagnose(detail.execution.id)}>Diagnose</button>}
            {['PENDING', 'RUNNING'].includes(detail.execution.status) && <button onClick={() => action(detail.execution.id, 'cancel')}>Cancel</button>}
            <button onClick={() => setDetail(null)}>Close</button>
          </div>
        </div>
      )}
      {data?.length === 0 && <p>No executions yet. Run a workflow first.</p>}
      {data?.length > 0 && (
        <table>
          <thead><tr><th>ID</th><th>Workflow</th><th>Status</th><th>Started</th><th>Duration</th><th>Retries</th></tr></thead>
          <tbody>
            {data.map((e) => (
              <tr key={e.id} onClick={() => open(e.id)}>
                <td>#{e.id}</td><td>{e.workflowId}</td>
                <td><span className={`badge ${e.status}`}>{e.status}</span></td>
                <td>{e.startedAt ? new Date(e.startedAt).toLocaleString() : '-'}</td>
                <td>{e.durationMs != null ? `${e.durationMs} ms` : '-'}</td>
                <td>{e.retryCount}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </>
  )
}
