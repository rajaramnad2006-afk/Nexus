import { useLoad } from './hooks'

export default function Notifications({ tick, api }) {
  const { data, error, reload } = useLoad('/notifications', tick)
  const read = async (id) => { await api(`/notifications/${id}/read`, 'PATCH'); reload() }
  if (error) return <p className="error">{error}</p>
  if (data?.length === 0) return <p>No notifications yet.</p>
  return data?.map((n) => (
    <div className={`card ${n.read ? 'muted' : ''}`} key={n.id}>
      <p>{n.message}</p>
      <small>{new Date(n.createdAt).toLocaleString()} - execution #{n.executionId}</small>
      {!n.read && <div className="row"><button onClick={() => read(n.id)}>Mark as read</button></div>}
    </div>
  )) ?? <p>Loading...</p>
}
