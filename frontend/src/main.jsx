import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import App from './app/App.jsx'
import { packagedAndroid } from './offline/storage.js'
import './styles/global.css'

if (packagedAndroid && 'serviceWorker' in navigator) {
  navigator.serviceWorker.getRegistrations().then((registrations) => {
    for (const registration of registrations) {
      const worker = registration.active ?? registration.waiting ?? registration.installing
      if (worker && new URL(worker.scriptURL).pathname === '/research-offline.js') {
        registration.unregister().catch(() => {})
      }
    }
  }).catch(() => {})
}

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <App />
  </StrictMode>,
)
