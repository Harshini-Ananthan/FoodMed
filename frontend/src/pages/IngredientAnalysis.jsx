import { useState } from 'react'
import { Link } from 'react-router-dom'
import api, { bearer, errorMessage } from '../api'
import Icon from '../Icon'
import FoodLabelScanner from './FoodLabelScanner'
import AnalysisFeedback from '../AnalysisFeedback'

const maxLength = 5000

export default function IngredientAnalysis({ token, onUnauthorized }) {
  const [ingredients, setIngredients] = useState('')
  const [result, setResult] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  const [scanning, setScanning] = useState(false)
  const [fromScan, setFromScan] = useState(false)

  function update(value) {
    setIngredients(value)
    setResult(null)
    setError('')
  }

  async function analyze(event) {
    event.preventDefault()
    if (loading || scanning) return
    setResult(null)
    setError('')
    if (!/\p{L}/u.test(ingredients)) {
      setResult({ status: 'UNABLE_TO_DETERMINE', matches: [], warning: 'Enter at least one ingredient name and try again.' })
      return
    }
    if (ingredients.length > maxLength) {
      setResult({ status: 'UNABLE_TO_DETERMINE', matches: [], warning: 'Review and shorten the ingredient list to 5,000 characters before analyzing.' })
      return
    }

    setLoading(true)
    try {
      const { data } = await api.post('/ingredients/analyze',
        { ingredients, source: fromScan ? 'OCR' : 'MANUAL' }, bearer(token))
      setResult(data)
    } catch (problem) {
      if (problem.response?.status === 401) onUnauthorized()
      else setError(errorMessage(problem, 'Ingredient analysis is unavailable. Try again.'))
    } finally {
      setLoading(false)
    }
  }

  return (
    <section className="card ingredient-analysis" aria-labelledby="analysis-title">
      <h2 id="analysis-title"><Icon name="list" /> Check a food product</h2>
      <FoodLabelScanner token={token} scanning={scanning} onScanningChange={setScanning}
        onUnauthorized={onUnauthorized} disabled={loading}
        onImageChange={() => {
          setResult(null)
          setError('')
          if (fromScan) {
            setFromScan(false)
            setIngredients('')
          }
        }}
        onExtracted={text => {
          update(text)
          setFromScan(true)
        }} />
      <form onSubmit={analyze}>
        <label htmlFor="ingredient-text">{fromScan ? 'Review extracted ingredients' : 'Ingredients'}</label>
        <textarea id="ingredient-text" value={ingredients} maxLength={maxLength} rows={5}
          disabled={loading || scanning} onChange={event => update(event.target.value)}
          placeholder="Enter ingredients separated by commas..." aria-describedby="ingredient-help" />
        <p id="ingredient-help" className="muted">{fromScan
          ? 'Compare with the original label and correct any missing or incorrect text before analyzing.'
          : 'Paste up to 5,000 characters from the ingredient list.'}</p>
        <div className="analysis-actions">
          <button className="button" disabled={loading || scanning}>{loading ? 'Analyzing…' : 'Analyze Ingredients'}</button>
          <button type="button" className="button secondary" disabled={loading || scanning} onClick={() => {
            setFromScan(false)
            update('')
          }}>Clear</button>
        </div>
      </form>
      {loading && <p className="analysis-feedback" role="status">Checking your saved allergies…</p>}
      {error && <p className="notice error" role="alert">{error}</p>}
      {result && (
        <>
          <AnalysisFeedback result={result} />
          {result.scanId && <p className="record-heading"><Link to={'/history/' + result.scanId}>View saved scan</Link></p>}
        </>
      )}
    </section>
  )
}
