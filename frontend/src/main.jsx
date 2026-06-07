import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import { AuthProvider } from './context/AuthContext'
import { FavoritesProvider } from './context/FavoritesContext'
import App from './App'
import './index.css'

// Suppress noisy Chrome/Edge extension errors that are not related to the app.
// "Could not establish connection. Receiving end does not exist." is a Chrome
// Extension internal messaging error (e.g. MetaMask, Grammarly) injected into
// every tab – it does NOT indicate an application bug.
const _originalConsoleError = console.error
console.error = (...args) => {
  const msg = args[0]?.toString?.() ?? ''
  if (msg.includes('Could not establish connection') || msg.includes('Receiving end does not exist')) return
  _originalConsoleError(...args)
}

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <BrowserRouter>
      <AuthProvider>
        <FavoritesProvider>
          <App />
        </FavoritesProvider>
      </AuthProvider>
    </BrowserRouter>
  </StrictMode>,
)
