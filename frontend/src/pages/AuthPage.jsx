import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import api, { errorMessage } from '../api'
import Icon from '../Icon'

export default function AuthPage({ register = false, onLogin }) {
  const [error, setError] = useState('')
  const [fields, setFields] = useState({})
  const [busy, setBusy] = useState(false)
  const [visiblePassword, setVisiblePassword] = useState(false)
  const [showPasswordHelp, setShowPasswordHelp] = useState(false)
  const navigate = useNavigate()
  const location = useLocation()

  async function submit(event) {
    event.preventDefault()
    const values = Object.fromEntries(new FormData(event.currentTarget))
    const remember = values.remember === 'on'
    delete values.remember
    values.email = values.email.trim()
    if (register) values.name = values.name.trim()
    setError('')
    setFields({})
    setBusy(true)
    try {
      if (register) {
        await api.post('/auth/register', values)
        navigate('/login', { replace: true, state: { registered: true, email: values.email } })
      } else {
        const { data } = await api.post('/auth/login', values)
        onLogin(data, remember)
      }
    } catch (problem) {
      setError(errorMessage(problem, 'Could not reach FoodMed. Try again.'))
      setFields(problem.response?.data?.fields || {})
    } finally {
      setBusy(false)
    }
  }

  const attributes = name => ({
    id: name, name, required: true,
    'aria-invalid': Boolean(fields[name]),
    'aria-describedby': fields[name] ? name + '-error' : register && name === 'password' ? 'password-help' : undefined,
  })
  const fieldError = name => fields[name] && <small id={name + '-error'} className="field-error">{fields[name]}</small>

  return (
    <section className="auth-card" aria-labelledby="auth-title">
      <div className="auth-avatar" aria-hidden="true">
        {register ? <Icon name="userPlus" /> : (
          <svg viewBox="0 0 48 48" fill="currentColor">
            <circle cx="24" cy="13" r="11" />
            <path d="M4 43c0-10.5 7.5-17 20-17s20 6.5 20 17c0 1.7-1.1 2.5-2.8 2.5H6.8C5.1 45.5 4 44.7 4 43Z" />
          </svg>
        )}
        {!register && <span><Icon name="shield" /></span>}
      </div>
      <h1 id="auth-title">{register ? 'Create Your Account' : 'Welcome Back!'}</h1>
      <p className="auth-subtitle">{register ? 'Set up your FoodMed account' : 'Sign in to your FoodMed account'}</p>
      {!register && location.state?.registered && <p className="notice" role="status">Account created. Sign in to continue.</p>}
      {error && <p className="notice error" role="alert">{error}</p>}
      <form onSubmit={submit}>
        {register && <div>
          <label htmlFor="name" className="auth-sr-only">Name</label>
          <div className="auth-field"><Icon name="user" />
            <input {...attributes('name')} maxLength={100} autoComplete="name" placeholder="Full Name" />
          </div>
          {fieldError('name')}
        </div>}
        <div>
          <label htmlFor="email" className="auth-sr-only">Email Address</label>
          <div className="auth-field"><Icon name="mail" />
            <input {...attributes('email')} type="email" autoComplete="email" maxLength={254}
              defaultValue={location.state?.email} placeholder="Email Address" />
          </div>
          {fieldError('email')}
        </div>
        <div>
          <label htmlFor="password" className="auth-sr-only">Password</label>
          <div className="auth-field"><Icon name="lock" />
            <input {...attributes('password')} type={visiblePassword ? 'text' : 'password'}
              minLength={register ? 8 : undefined} maxLength={72} placeholder="Password"
              autoComplete={register ? 'new-password' : 'current-password'} />
            <button type="button" className="auth-reveal" aria-label={visiblePassword ? 'Hide password' : 'Show password'}
              onClick={() => setVisiblePassword(value => !value)}><Icon name={visiblePassword ? 'eyeOff' : 'eye'} /></button>
          </div>
          {fieldError('password')}
          {register && <small id="password-help" className="muted auth-hint">Use at least 8 characters.</small>}
        </div>
        {!register && <div className="auth-options">
          <label><input type="checkbox" name="remember" /> Remember Me</label>
          <button type="button" className="auth-help" aria-expanded={showPasswordHelp}
            onClick={() => setShowPasswordHelp(value => !value)}>Forgot Password?</button>
        </div>}
        {!register && showPasswordHelp && <p className="notice" role="status">Online password reset is unavailable. Contact your FoodMed administrator for help.</p>}
        <button className="button auth-primary" disabled={busy}>
          <Icon name={register ? 'userPlus' : 'login'} />
          {busy ? (register ? 'Creating account…' : 'Signing in…') : (register ? 'Register' : 'Login')}
        </button>
      </form>
      <div className="auth-divider">or</div>
      <Link className="button auth-secondary" to={register ? '/login' : '/register'}>
        <Icon name={register ? 'login' : 'userPlus'} />
        {register ? 'Sign In' : 'Create New Account'}
      </Link>
      <p className="auth-footer"><Icon name="shield" /> <span>Your health. Our priority.</span></p>
    </section>
  )
}
