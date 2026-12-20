import { useEffect, useRef, useState } from 'react'
import api, { bearer, errorMessage } from '../api'

const limit = 5 * 1024 * 1024

export default function FoodLabelScanner({ token, scanning, onScanningChange, onExtracted, onImageChange, onUnauthorized, disabled }) {
  const [file, setFile] = useState(null)
  const [preview, setPreview] = useState('')
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const request = useRef(null)

  useEffect(() => {
    if (!file) {
      setPreview('')
      return
    }
    const url = URL.createObjectURL(file)
    setPreview(url)
    return () => URL.revokeObjectURL(url)
  }, [file])

  useEffect(() => () => request.current?.abort(), [])

  function selectFile(nextFile) {
    setMessage('')
    setError('')
    setFile(null)
    onImageChange()
    if (!nextFile) return
    if (!/\.(jpe?g|png)$/i.test(nextFile.name)) {
      setError('Choose a JPG, JPEG, or PNG image.')
    } else if (!nextFile.size || nextFile.size > limit) {
      setError('Choose a non-empty image up to 5 MB.')
    } else {
      setFile(nextFile)
    }
  }

  async function scan() {
    if (request.current || disabled) return
    if (!file) {
      setError('Choose a food-label image first.')
      return
    }
    const controller = new AbortController()
    request.current = controller
    setMessage('')
    setError('')
    onImageChange()
    onScanningChange(true)
    try {
      const form = new FormData()
      form.append('file', file)
      const { data } = await api.post('/ingredients/scan', form, {
        ...bearer(token),
        timeout: 35000,
        signal: controller.signal,
      })
      onExtracted(data.extractedText)
      setMessage(data.message)
    } catch (problem) {
      if (controller.signal.aborted) return
      if (problem.response?.status === 401) onUnauthorized()
      else setError(errorMessage(problem, 'The scan did not complete. Try a clearer image or enter the ingredients manually.'))
    } finally {
      request.current = null
      if (!controller.signal.aborted) onScanningChange(false)
    }
  }

  return (
    <section className="food-label-scanner" aria-labelledby="scanner-title">
      <h3 id="scanner-title">Scan a food label</h3>
      <label className="scan-drop"
        onDragOver={event => event.preventDefault()}
        onDrop={event => {
          event.preventDefault()
          if (!scanning && !disabled && event.dataTransfer.files.length) selectFile(event.dataTransfer.files[0])
        }}>
        <input type="file" accept=".jpg,.jpeg,.png,image/jpeg,image/png" disabled={scanning || disabled}
          onChange={event => {
            if (event.target.files.length) selectFile(event.target.files[0])
            event.target.value = ''
          }} />
        <span>{file ? 'Replace image' : 'Choose image'}</span>
        <small>Drop a JPG, JPEG, or PNG here. Maximum 5 MB.</small>
      </label>
      {file && (
        <div className="scan-preview">
          {preview && <img src={preview} alt="Selected food label preview" />}
          <span>{file.name}</span>
        </div>
      )}
      <div className="analysis-actions">
        <button type="button" className="button" disabled={scanning || disabled} onClick={scan}>
          {scanning ? 'Scanning…' : 'Scan Food Label'}
        </button>
        {file && <button type="button" className="button secondary" disabled={scanning || disabled}
          onClick={() => selectFile(null)}>Remove image</button>}
      </div>
      {scanning && <p className="muted" role="status">Extracting text from the image…</p>}
      {message && <p className="notice" role="status">{message}</p>}
      {error && <p className="notice error" role="alert">{error}</p>}
      <p className="muted scan-disclaimer">OCR may miss or incorrectly recognize ingredients. Always verify the original product label and manufacturer allergen statements. FoodMed cannot guarantee that a product is safe or detect cross-contact risks.</p>
    </section>
  )
}
