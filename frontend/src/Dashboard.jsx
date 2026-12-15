import { useLoad } from './hooks'

export default function Dashboard({ tick }) {
  const { data, error } = useLoad('/analytics', tick)
  if (error) return <p className="error">{error}</p>
  if (!data) return <p>Loading...</p>
  const tiles = [
    ['Total workflows', data.totalWorkflows, 'workflows'],
    ['Active workflows', data.activeWorkflows, 'active'],
    ['Successful runs', data.successful, 'success'],
    ['Failed runs', data.failed, 'failed'],
    ['Pending runs', data.pending, 'pending'],
    ['Average duration', `${Math.round(data.averageDurationMs)} ms`, 'duration'],
    ['AI steps run', data.aiCalls, 'ai'],
    ['AI step failures', data.aiFailures, 'failure'],
    ['Average AI step time', `${Math.round(data.averageAiMs)} ms`, 'ai-time'],
  ]
  return (
    <div className="dashboard">
      <div className="overview-heading">
        <div><p className="eyebrow">Live overview</p><h2>Operations at a glance</h2></div>
        <span className="live-pill"><i/> System live</span>
      </div>
      <div className="metric-grid">
        {tiles.map(([label, value, tone]) => (
          <article className={`metric-card metric-${tone}`} key={label}>
            <div className="metric-icon" aria-hidden="true">
              {tone === 'success' ? '✓' : tone === 'failed' || tone === 'failure' ? '!' : tone === 'pending' ? '◷' : '↗'}
            </div>
            <div><span>{label}</span><strong>{value}</strong></div>
          </article>
        ))}
      </div>
    </div>
  )
}
