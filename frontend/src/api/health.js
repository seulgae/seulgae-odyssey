import { apiGet } from './client.js'

export function getHealth(options) {
  return apiGet('/api/v1/health', options)
}
