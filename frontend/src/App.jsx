import { lazy, Suspense, useEffect, useState } from 'react'
import { api, getToken, setToken } from './api'
import Login from './Login.jsx'

const pages = {
  Dashboard: lazy(() => import('./Dashboard.jsx')),
  Workflows: lazy(() => import('./Workflows.jsx')),
  Executions: lazy(() => import('./Executions.jsx')),
  Notifications: lazy(() => import('./Notifications.jsx')),
}

const icons = {
  Dashboard: <><rect x="3" y="3" width="7" height="7" rx="2"/><rect x="14" y="3" width="7" height="7" rx="2"/><rect x="3" y="14" width="7" height="7" rx="2"/><rect x="14" y="14" width="7" height="7" rx="2"/></>,
  Workflows: <><circle cx="6" cy="6" r="2"/><circle cx="18" cy="6" r="2"/><circle cx="12" cy="18" r="2"/><path d="M8 6h8M6 8v4a6 6 0 0 0 6 6M18 8v4a6 6 0 0 1-6 6"/></>,
  Executions: <><path d="M5 3v18M19 3v18M5 7h14M5 17h14"/><circle cx="12" cy="12" r="3"/></>,
  Notifications: <><path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9"/><path d="M10 21h4"/></>,
}

export default function App() {
  const [signedIn, setSignedIn] = useState(!!getToken())
  const [page, setPage] = useState('Dashboard')
  const [tick, setTick] = useState(0)
  const [toast, setToast] = useState('')
  const [mobileNav, setMobileNav] = useState(false)

  useEffect(() => {
    if (!signedIn) return
    let socket
    let closed = false
    let timer
    const connect = () => {
      socket = new WebSocket(`${location.protocol === 'https:' ? 'wss' : 'ws'}://${location.host}/ws`)
      socket.onopen = () => socket.send(getToken())
      socket.onmessage = (event) => {
        const update = JSON.parse(event.data)
        if (update.type === 'notification') setToast(update.message)
        setTick((t) => t + 1)
      }
      socket.onclose = () => { if (!closed) timer = setTimeout(connect, 3000) }
    }
    connect()
    // fallback refresh in case a live message is missed
    const poll = setInterval(() => setTick((t) => t + 1), 10000)
    return () => { closed = true; clearTimeout(timer); clearInterval(poll); socket.close() }
  }, [signedIn])

  if (!signedIn) return <Login onLogin={() => setSignedIn(true)} />

  const Page = pages[page]
  const logout = () => { setToken(null); setSignedIn(false) }

  return (
    <div className="shell">
      <aside className={`sidebar ${mobileNav ? 'open' : ''}`}>
        <button className="brand" onClick={() => setPage('Dashboard')} aria-label="Go to dashboard">
          <span className="brand-mark">N</span><span>NEXUS</span>
        </button>
        <div className="nav-label">Workspace</div>
        <nav>
        {Object.keys(pages).map((name) => (
          <button key={name} className={name === page ? 'active' : ''} onClick={() => { setPage(name); setMobileNav(false) }}>
            <svg viewBox="0 0 24 24" aria-hidden="true">{icons[name]}</svg>
            <span>{name}</span>
          </button>
        ))}
        </nav>
        <button className="logout" onClick={logout}>
          <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M10 17l5-5-5-5M15 12H3M14 3h5a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-5"/></svg>
          <span>Log out</span>
        </button>
      </aside>
      {mobileNav && <button className="nav-backdrop" aria-label="Close menu" onClick={() => setMobileNav(false)} />}
      <main className="main">
        <header className="topbar">
          <button className="menu-button" onClick={() => setMobileNav(true)} aria-label="Open menu">
            <svg viewBox="0 0 24 24"><path d="M4 7h16M4 12h16M4 17h16"/></svg>
          </button>
          <div>
            <p className="eyebrow">Nexus workspace</p>
            <h1>{page}</h1>
          </div>
          <button className="status-button" onClick={() => setPage('Notifications')} title="View notifications">
            <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9"/><path d="M10 21h4"/></svg>
          </button>
        </header>
        <section className="page-content">
          <Suspense fallback={<div className="loading-card"><span/><span/><span/></div>}>
            <Page tick={tick} api={api} />
          </Suspense>
        </section>
      </main>
      {toast && <button className="toast" onClick={() => setToast('')}><span className="toast-dot"/> {toast}</button>}
    </div>
  )
}
