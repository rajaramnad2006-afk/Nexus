import { useState } from 'react'
import { useLoad } from './hooks'

const EVENTS = ['COMPLAINT_RECEIVED', 'CUSTOMER_REGISTERED', 'ORDER_CREATED', 'PAYMENT_SUCCESS', 'TASK_COMPLETED', 'MANUAL']
const EXAMPLE = 'Classify every customer complaint, save it to the database and notify the department if it is urgent.'

export default function Workflows({ tick, api }) {
  const { data, error, reload } = useLoad('/workflows', tick)
  const [form, setForm] = useState({ name: '', instruction: EXAMPLE, triggerEvent: 'COMPLAINT_RECEIVED' })
  const [definition, setDefinition] = useState(null)
  const [editing, setEditing] = useState(null)
  const [message, setMessage] = useState('')
  const [input, setInput] = useState('My payment was deducted twice')

  const act = (fn, done = '') => async () => {
    try { await fn(); setMessage(done); reload() } catch (e) { setMessage(e.message) }
  }
  const change = (key) => (e) => {
    setForm({ ...form, [key]: e.target.value })
    if (key === 'instruction') setDefinition(null)
  }
  const reset = () => { setEditing(null); setDefinition(null); setForm({ ...form, name: '' }) }

  const generate = act(async () =>
    setDefinition(await api('/ai/generate-workflow', 'POST', { instruction: form.instruction })))

  const save = act(async () => {
    await api(editing ? `/workflows/${editing}` : '/workflows', editing ? 'PUT' : 'POST', { ...form, definition })
    reset()
  }, 'Saved. Activate the workflow so events can trigger it.')

  const edit = (w) => {
    setEditing(w.id)
    setForm({ name: w.name, instruction: w.instruction, triggerEvent: w.triggerEvent })
    setDefinition(w.definition)
  }

  const steps = (d) => d.steps.map((s) => (
    <span className="chip" key={s.step}>{s.step}. {s.type}{s.condition ? ` (${s.condition})` : ''}</span>
  ))

  return (
    <>
      <div className="card">
        <h3>{editing ? 'Edit workflow' : 'New workflow'}</h3>
        <input placeholder="Workflow name" value={form.name} onChange={change('name')} />
        <textarea rows={3} value={form.instruction} onChange={change('instruction')} />
        <select value={form.triggerEvent} onChange={change('triggerEvent')}>
          {EVENTS.map((e) => <option key={e}>{e}</option>)}
        </select>
        {definition && <div>{steps(definition)}</div>}
        <div className="row">
          <button onClick={generate}>Preview steps</button>
          <button className="primary" onClick={save} disabled={!form.name || !form.instruction}>Save</button>
          {editing && <button onClick={reset}>Cancel edit</button>}
        </div>
      </div>
      {(message || error) && <p className="notice">{message || error}</p>}
      <div className="card">
        <label>Test input used by "Run" and "Send event"</label>
        <input value={input} onChange={(e) => setInput(e.target.value)} />
      </div>
      {data?.length === 0 && <p>No workflows yet.</p>}
      {data?.map((w) => (
        <div className="card" key={w.id}>
          <h3>{w.name} <span className={`badge ${w.status}`}>{w.status}</span></h3>
          <p className="muted">{w.triggerEvent}: {w.instruction}</p>
          <div>{steps(w.definition)}</div>
          <div className="row">
            <button onClick={act(() => api(`/workflows/${w.id}/${w.status === 'ACTIVE' ? 'deactivate' : 'activate'}`, 'PATCH'))}>
              {w.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
            </button>
            <button onClick={act(() => api(`/workflows/${w.id}/execute`, 'POST', { message: input }), 'Started')}>Run</button>
            {w.triggerEvent !== 'MANUAL' && w.status === 'ACTIVE' && (
              <button onClick={act(() => api('/events', 'POST', { eventType: w.triggerEvent, message: input }), 'Event sent')}>Send event</button>
            )}
            <button onClick={() => edit(w)}>Edit</button>
            <button onClick={() => { if (confirm('Delete this workflow?')) act(() => api(`/workflows/${w.id}`, 'DELETE'))() }}>Delete</button>
          </div>
        </div>
      ))}
    </>
  )
}
