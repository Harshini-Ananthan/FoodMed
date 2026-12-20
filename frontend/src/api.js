import axios from 'axios'

const apiUrl = import.meta.env.VITE_API_URL || 'http://localhost:8080/api'

const api = axios.create({
  baseURL: apiUrl,
  timeout: 10000,
})

export const bearer = token => ({ headers: { Authorization: 'Bearer ' + token } })

export function errorMessage(error, fallback) {
  if (error.code === 'ERR_NETWORK') {
    return 'Could not reach the FoodMed API at ' + apiUrl + '. Check that the backend is running.'
  }
  return error.response?.data?.message || fallback
}

export default api
