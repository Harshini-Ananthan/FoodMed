import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import api, { bearer, errorMessage } from '../api'
import AnalysisFeedback, { analysisTitle } from '../AnalysisFeedback'
import Pagination from '../Pagination'

const scanSource = source => source === 'OCR' ? 'Scanned label' : 'Manual entry'
const scanDate = date => new Date(date).toLocaleString()

export default function ScanHistory({ token, onUnauthorized }) {
  const [page, setPage] = useState(0)
  const [data, setData] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    api.get('/user/scans', { ...bearer(token), params: { page }, signal: controller.signal })
      .then(({ data }) => {
        if (data.totalPages > 0 && page >= data.totalPages) setPage(data.totalPages - 1)
        else setData(data)
      })
      .catch(problem => {
        if (controller.signal.aborted) return
        if (problem.response?.status === 401) onUnauthorized()
        else setError(errorMessage(problem, 'Could not load your scan history.'))
      })
    return () => controller.abort()
  }, [token, page, onUnauthorized])

  function changePage(next) {
    setData(null)
    setError('')
    setPage(next)
  }

  return (
    <>
      <div className="intro"><h1>Scan history</h1><p className="muted">Review your completed ingredient analyses.</p></div>
      <section className="card">
        {error ? <p className="notice error" role="alert">{error}</p>
          : !data ? <p role="status">Loading your scans…</p>
          : data.items.length === 0 ? <p className="muted">No scans yet. <Link to="/dashboard">Analyze ingredients</Link> to start.</p>
          : <ul className="record-list">{data.items.map(scan => (
            <li key={scan.id}>
              <div>
                <strong>{analysisTitle(scan.status)}</strong>
                <p className="muted">{scanDate(scan.scannedAt)} · {scanSource(scan.source)}</p>
                <p>{scan.preview}</p>
              </div>
              <Link className="button secondary" to={'/history/' + scan.id}>View details</Link>
            </li>
          ))}</ul>}
        <Pagination data={data} onPage={changePage} label="Scan history pages" />
      </section>
    </>
  )
}

export function ScanDetails({ token, onUnauthorized }) {
  const { id } = useParams()
  const navigate = useNavigate()
  const [scan, setScan] = useState(null)
  const [error, setError] = useState('')
  const [deleting, setDeleting] = useState(false)

  useEffect(() => {
    const controller = new AbortController()
    api.get('/user/scans/' + encodeURIComponent(id), { ...bearer(token), signal: controller.signal })
      .then(({ data }) => setScan(data))
      .catch(problem => {
        if (controller.signal.aborted) return
        if (problem.response?.status === 401) onUnauthorized()
        else setError(errorMessage(problem, 'Could not load this scan.'))
      })
    return () => controller.abort()
  }, [id, token, onUnauthorized])

  async function remove() {
    if (deleting || !window.confirm('Delete this scan from your history?')) return
    setDeleting(true)
    setError('')
    try {
      await api.delete('/user/scans/' + scan.id, bearer(token))
      navigate('/history', { replace: true })
    } catch (problem) {
      if (problem.response?.status === 401) onUnauthorized()
      else setError(errorMessage(problem, 'Could not delete this scan.'))
    } finally {
      setDeleting(false)
    }
  }

  return (
    <>
      <div className="intro"><Link to="/history">Back to scan history</Link><h1>Scan details</h1></div>
      <section className="card">
        {error && <p className="notice error" role="alert">{error}</p>}
        {!scan ? !error && <p role="status">Loading scan…</p> : (
          <>
            <p className="muted">{scanDate(scan.scannedAt)} · {scanSource(scan.source)}</p>
            <h2 className="record-heading">Ingredients</h2>
            <p className="saved-ingredients">{scan.ingredients}</p>
            <AnalysisFeedback result={scan} />
            <div className="analysis-actions record-heading">
              <button type="button" className="button danger" onClick={remove} disabled={deleting}>{deleting ? 'Deleting…' : 'Delete scan'}</button>
            </div>
          </>
        )}
      </section>
    </>
  )
}
