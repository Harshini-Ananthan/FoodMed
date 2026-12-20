import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import api, { bearer, errorMessage } from '../api'
import Icon from '../Icon'
import IngredientAnalysis from './IngredientAnalysis'

const allergenIcons = {
  Milk: '🥛',
  Peanuts: '🥜',
  'Tree Nuts': '🌰',
  Eggs: '🥚',
  Soy: '🫘',
  Wheat: '🌾',
  Fish: '🐟',
  Shellfish: '🦐',
}

export default function Dashboard({ session, onUnauthorized }) {
  const [allergies, setAllergies] = useState(null)
  const [error, setError] = useState('')
  const firstName = session.user.name.trim().split(/\s+/)[0]

  useEffect(() => {
    const request = new AbortController()
    api.get('/user/allergies', { ...bearer(session.token), signal: request.signal })
      .then(({ data }) => setAllergies(data))
      .catch(problem => {
        if (request.signal.aborted) return
        if (problem.response?.status === 401) onUnauthorized()
        else setError(errorMessage(problem, 'Could not load your allergies. Refresh to try again.'))
      })
    return () => request.abort()
  }, [session, onUnauthorized])

  return (
    <div className="dashboard">
      <div className="dashboard-hero">
        <div className="hero-content">
          <div className="intro dashboard-intro">
            <h1>Welcome back, {firstName}!</h1>
            <p className="muted">Keep track of the food allergens in your profile.</p>
          </div>
          <section className="profile-summary" aria-labelledby="summary-title">
            <h2 id="summary-title"><span className="summary-icon"><Icon name="shield" /></span> Your allergy profile</h2>
            {error ? <p className="notice error" role="alert">{error}</p> :
              allergies === null ? <p role="status">Loading your allergies…</p> :
              allergies.length === 0 ? <p className="muted">Your profile has no selected allergies yet.</p> :
              <ul className="allergy-chips" aria-label="Selected allergies">{allergies.map(allergy => (
                <li key={allergy.id}>
                  <span aria-hidden="true">{allergenIcons[allergy.name] || '✦'}</span> {allergy.name}
                </li>
              ))}</ul>}
            <Link className="button manage-button" to="/profile">Manage allergies <Icon name="arrow" /></Link>
          </section>
        </div>
        <img className="hero-art" src="/allergy-hero.png" alt="" />
      </div>
      <IngredientAnalysis token={session.token} onUnauthorized={onUnauthorized} />
      {allergies?.length > 0 && (
        <section className="card allergy-details" aria-labelledby="details-title">
          <h2 id="details-title"><Icon name="list" /> About your selected allergens</h2>
          <ul>{allergies.map(allergy => (
            <li key={allergy.id}>
              <strong>{allergy.name}</strong>
              <span className="muted">{allergy.description}</span>
            </li>
          ))}</ul>
        </section>
      )}
    </div>
  )
}
