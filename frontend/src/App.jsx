import { useState } from 'react'
import { Link, Navigate, NavLink, Outlet, Route, Routes } from 'react-router-dom'
import AuthLayout from './AuthLayout'
import AuthPage from './pages/AuthPage'
import Dashboard from './pages/Dashboard'
import AllergyProfile from './pages/AllergyProfile'
import ScanHistory, { ScanDetails } from './pages/ScanHistory'
import AdminDashboard from './pages/AdminDashboard'
import Icon from './Icon'

const sessionKey = 'foodmed.session'

function readSession() {
  try {
    const saved = JSON.parse(sessionStorage.getItem(sessionKey) || localStorage.getItem(sessionKey))
    return saved?.token && saved?.user?.name ? saved : null
  } catch {
    return null
  }
}

function Layout({ session, logout }) {
  if (!session) {
    return <AuthLayout />
  }

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <Link className="sidebar-brand" to="/dashboard">
          <span className="sidebar-mark"><Icon name="shield" /></span>
          FoodMed
        </Link>
        <nav className="sidebar-nav" aria-label="Main navigation">
          <NavLink to="/dashboard"><Icon name="dashboard" /> Dashboard</NavLink>
          <NavLink to="/profile"><Icon name="heart" /> My allergy profile</NavLink>
          <NavLink to="/history"><Icon name="list" /> Scan history</NavLink>
          {session.user.role === 'ADMIN' && <NavLink to="/admin"><Icon name="shield" /> Admin</NavLink>}
          <button type="button" onClick={logout}><Icon name="logout" /> Log out</button>
        </nav>
      </aside>
      <div className="app-body">
        <header className="account-bar">
          <span className="account-icon"><Icon name="user" /></span>
          <span className="account-name">{session.user.name}</span>
        </header>
        <main className="workspace"><Outlet /></main>
      </div>
    </div>
  )
}

export default function App() {
  const [session, setSession] = useState(readSession)

  function login(value, remember) {
    const storage = remember ? localStorage : sessionStorage
    const otherStorage = remember ? sessionStorage : localStorage
    storage.setItem(sessionKey, JSON.stringify(value))
    otherStorage.removeItem(sessionKey)
    setSession(value)
  }

  function logout() {
    sessionStorage.removeItem(sessionKey)
    localStorage.removeItem(sessionKey)
    setSession(null)
  }

  return (
    <Routes>
      <Route element={<Layout session={session} logout={logout} />}>
        <Route path="/login" element={session ? <Navigate to="/dashboard" replace /> : <AuthPage key="login" onLogin={login} />} />
        <Route path="/register" element={session ? <Navigate to="/dashboard" replace /> : <AuthPage key="register" register />} />
        <Route element={session ? <Outlet /> : <Navigate to="/login" replace />}>
          <Route path="/dashboard" element={<Dashboard session={session} onUnauthorized={logout} />} />
          <Route path="/profile" element={<AllergyProfile session={session} onUnauthorized={logout} />} />
          <Route path="/history" element={session && <ScanHistory token={session.token} onUnauthorized={logout} />} />
          <Route path="/history/:id" element={session && <ScanDetails token={session.token} onUnauthorized={logout} />} />
          <Route path="/admin" element={session?.user.role === 'ADMIN'
            ? <AdminDashboard token={session.token} onUnauthorized={logout} />
            : <Navigate to="/dashboard" replace />} />
        </Route>
        <Route path="*" element={<Navigate to={session ? '/dashboard' : '/login'} replace />} />
      </Route>
    </Routes>
  )
}
