import { useEffect, useState } from 'react'
import api, { bearer, errorMessage } from '../api'

export default function AllergyProfile({ session, onUnauthorized }) {
  const [catalog, setCatalog] = useState(null)
  const [saved, setSaved] = useState(new Set())
  const [checked, setChecked] = useState(new Set())
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [status, setStatus] = useState('')

  useEffect(() => {
    const request = new AbortController()
    Promise.all([
      api.get('/allergies', { signal: request.signal }),
      api.get('/user/allergies', { ...bearer(session.token), signal: request.signal }),
    ]).then(([available, selected]) => {
      const ids = new Set(selected.data.map(allergy => allergy.id))
      setCatalog(available.data)
      setSaved(ids)
      setChecked(ids)
    }).catch(problem => {
      if (request.signal.aborted) return
      if (problem.response?.status === 401) onUnauthorized()
      else setError(errorMessage(problem, 'Could not load your profile. Refresh to try again.'))
    })
    return () => request.abort()
  }, [session, onUnauthorized])

  const added = [...checked].filter(id => !saved.has(id))
  const removed = [...saved].filter(id => !checked.has(id))

  function toggle(id, selected) {
    setStatus('')
    setError('')
    setChecked(previous => {
      const next = new Set(previous)
      if (selected) next.add(id)
      else next.delete(id)
      return next
    })
  }

  async function save(event) {
    event.preventDefault()
    setSaving(true)
    setError('')
    setStatus('')
    const auth = bearer(session.token)
    const changes = [...added.map(id => ({ id, add: true })), ...removed.map(id => ({ id, add: false }))]

    try {
      for (const { id, add } of changes) {
        const path = '/user/allergies/' + id
        try {
          if (add) await api.post(path, null, auth)
          else await api.delete(path, auth)
        } catch (problem) {
          // Another tab or an earlier retry may already have saved this change.
          if (problem.response?.status !== (add ? 409 : 404)) throw problem
        }
        setSaved(previous => {
          const next = new Set(previous)
          if (add) next.add(id)
          else next.delete(id)
          return next
        })
      }
      setStatus('Allergy profile saved.')
    } catch (problem) {
      if (problem.response?.status === 401) onUnauthorized()
      else setError(errorMessage(problem, 'Some changes could not be saved. Try saving again.'))
    } finally {
      setSaving(false)
    }
  }

  return (
    <>
      <div className="intro">
        <h1>My allergy profile</h1>
        <p className="muted">Check the allergens you want to track and uncheck any you want to remove.</p>
      </div>
      <section className="card">
        {error && <p className="notice error" role="alert">{error}</p>}
        {catalog === null ? !error && <p role="status">Loading allergens…</p> : (
          <form onSubmit={save}>
            <fieldset disabled={saving}>
              <legend>Available allergens</legend>
              <div className="allergen-grid">
                {catalog.map(allergy => (
                  <label key={allergy.id} className="allergen">
                    <input type="checkbox" checked={checked.has(allergy.id)}
                      onChange={event => toggle(allergy.id, event.target.checked)} />
                    <span><strong>{allergy.name}</strong><small className="muted">{allergy.description}</small></span>
                  </label>
                ))}
              </div>
            </fieldset>
            <div className="form-actions">
              <span className="muted">{checked.size} selected</span>
              <button className="button" disabled={saving || added.length + removed.length === 0}>
                {saving ? 'Saving…' : 'Save changes'}
              </button>
            </div>
            {status && <p className="notice" role="status">{status}</p>}
          </form>
        )}
      </section>
    </>
  )
}
