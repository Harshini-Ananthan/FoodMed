import { useEffect, useState } from 'react'
import api, { bearer, errorMessage } from '../api'
import Pagination from '../Pagination'

const blank = { term: '', allergyId: '' }

export default function AdminDashboard({ token, onUnauthorized }) {
  const [data, setData] = useState(null)
  const [userPage, setUserPage] = useState(0)
  const [termPage, setTermPage] = useState(0)
  const [revision, setRevision] = useState(0)
  const [editing, setEditing] = useState(null)
  const [form, setForm] = useState(blank)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [actionError, setActionError] = useState('')
  const [message, setMessage] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    const auth = { ...bearer(token), signal: controller.signal }
    Promise.all([
      api.get('/admin/overview', auth),
      api.get('/admin/users', { ...auth, params: { page: userPage } }),
      api.get('/admin/terms', { ...auth, params: { page: termPage } }),
      api.get('/allergies', auth),
    ]).then(([overview, users, terms, allergies]) => {
      const lastTermPage = Math.max(0, terms.data.totalPages - 1)
      if (termPage > lastTermPage) {
        setTermPage(lastTermPage)
        return
      }
      setData({ overview: overview.data, users: users.data, terms: terms.data, allergies: allergies.data })
      setError('')
    }).catch(problem => {
      if (controller.signal.aborted) return
      if (problem.response?.status === 401) onUnauthorized()
      else {
        setData(null)
        setError(errorMessage(problem, 'Could not load the admin dashboard.'))
      }
    })
    return () => controller.abort()
  }, [token, userPage, termPage, revision, onUnauthorized])

  function edit(term) {
    setEditing(term?.id ?? null)
    setForm(term ? { term: term.term, allergyId: String(term.allergyId) } : blank)
    setMessage('')
    setActionError('')
  }

  async function changeTerm(removeId) {
    if (busy) return
    setBusy(true)
    setActionError('')
    setMessage('')
    const auth = bearer(token)
    try {
      if (removeId) {
        await api.delete('/admin/terms/' + removeId, auth)
        if (removeId === editing) edit(null)
        setMessage('Ingredient term deleted.')
      } else {
        const payload = { term: form.term.trim(), allergyId: Number(form.allergyId) }
        if (editing) await api.put('/admin/terms/' + editing, payload, auth)
        else await api.post('/admin/terms', payload, auth)
        edit(null)
        setMessage('Ingredient term saved.')
      }
      setRevision(value => value + 1)
    } catch (problem) {
      if (problem.response?.status === 401) onUnauthorized()
      else {
        const fields = problem.response?.data?.fields
        setActionError(fields?.term || fields?.allergyId || errorMessage(problem, 'Could not update the ingredient term.'))
      }
    } finally {
      setBusy(false)
    }
  }

  return (
    <>
      <div className="intro"><h1>Admin dashboard</h1><p className="muted">View project activity and manage the ingredient dictionary.</p></div>
      {error ? <p className="notice error" role="alert">{error}</p>
        : !data ? <p role="status">Loading administration…</p> : (
          <div className="admin-grid">
            <div className="admin-totals">
              <section className="card"><h2>Total users</h2><p>{data.overview.totalUsers}</p></section>
              <section className="card"><h2>Total scans</h2><p>{data.overview.totalScans}</p></section>
            </div>
            <section className="card">
              <h2>Ingredient terms</h2>
              <form className="term-form" onSubmit={event => { event.preventDefault(); changeTerm() }}>
                <label>Ingredient term<input required maxLength={100} value={form.term}
                  onChange={event => setForm({ ...form, term: event.target.value })} disabled={busy} /></label>
                <label><span id="term-allergen-label">Allergen</span><select aria-labelledby="term-allergen-label"
                  required value={form.allergyId} disabled={busy}
                  onChange={event => setForm({ ...form, allergyId: event.target.value })}>
                  <option value="">Choose an allergen</option>
                  {data.allergies.map(allergy => <option key={allergy.id} value={allergy.id}>{allergy.name}</option>)}
                </select></label>
                <div className="analysis-actions">
                  <button className="button" disabled={busy}>{editing ? 'Save term' : 'Add term'}</button>
                  {editing && <button type="button" className="button secondary" disabled={busy} onClick={() => edit(null)}>Cancel edit</button>}
                </div>
              </form>
              {message && <p className="notice" role="status">{message}</p>}
              {actionError && <p className="notice error" role="alert">{actionError}</p>}
              {data.terms.items.length === 0 && <p className="muted">No ingredient terms.</p>}
              <ul className="record-list">{data.terms.items.map(term => (
                <li key={term.id}>
                  <div><strong>{term.term}</strong><p className="muted">{term.allergy}</p></div>
                  <div className="analysis-actions">
                    <button className="button secondary" disabled={busy} onClick={() => edit(term)} aria-label={'Edit ' + term.term}>Edit</button>
                    <button className="button danger" disabled={busy} aria-label={'Delete ' + term.term} onClick={() => {
                      if (window.confirm('Delete ingredient term “' + term.term + '”?')) changeTerm(term.id)
                    }}>Delete</button>
                  </div>
                </li>
              ))}</ul>
              <Pagination data={data.terms} onPage={setTermPage} label="Ingredient term pages" />
            </section>
            <section className="card">
              <h2>Registered users</h2>
              <ul className="record-list">{data.users.items.map(user => (
                <li key={user.id}><strong>{user.name}</strong><span className="muted">#{user.id} · {user.role}</span></li>
              ))}</ul>
              <Pagination data={data.users} onPage={setUserPage} label="Registered user pages" />
            </section>
          </div>
        )}
    </>
  )
}
