import { useState } from 'react'
import { api, setToken } from './api'

export default function Login({ onLogin }) {
  const [register, setRegister] = useState(false)
  const [form, setForm] = useState({ name: '', email: '', password: '' })
  const [error, setError] = useState('')
  const field = (key) => ({ value: form[key], required: true, onChange: (e) => setForm({ ...form, [key]: e.target.value }) })

  async function submit(e) {
    e.preventDefault()
    setError('')
    try {
      if (register) await api('/auth/register', 'POST', form)
      const res = await api('/auth/login', 'POST', { email: form.email, password: form.password })
      setToken(res.token)
      onLogin()
    } catch (err) {
      setError(err.message)
    }
  }

  return (
    <div className="login-page">
      <section className="login-art">
        <div className="login-art-content">
          <div className="brand-mark">N</div>
          <h1>Automation, beautifully orchestrated.</h1>
          <p>Build intelligent workflows, monitor every execution, and keep your operations moving from one focused workspace.</p>
        </div>
      </section>
      <section className="login-form-wrap">
        <form className="login" onSubmit={submit}>
          <h1>{register ? 'Create account' : 'Welcome back'}</h1>
          <p className="muted">{register ? 'Start your NEXUS workspace.' : 'Sign in to your NEXUS workspace.'}</p>
          {register && <><label htmlFor="name">Name</label><input id="name" placeholder="Your name" {...field('name')} /></>}
          <label htmlFor="email">Email address</label>
          <input id="email" type="email" placeholder="you@company.com" {...field('email')} />
          <label htmlFor="password">Password</label>
          <input id="password" type="password" placeholder="Minimum 8 characters" minLength={8} {...field('password')} />
          {error && <p className="error">{error}</p>}
          <button className="primary" disabled={false}>{register ? 'Create account' : 'Log in'}</button>
          <button type="button" className="link" onClick={() => setRegister(!register)}>
            {register ? 'I already have an account' : 'Create a new account'}
          </button>
        </form>
      </section>
    </div>
  )
}
