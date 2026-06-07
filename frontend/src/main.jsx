import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import { AuthProvider } from './context/AuthContext'
import { FavoritesProvider } from './context/FavoritesContext'
import App from './App'
import './index.css'

// Suppress noisy Chrome/Edge extension errors and style console outputs beautifully with RENT+ branding
const _originalConsoleLog = console.log
const _originalConsoleInfo = console.info
const _originalConsoleWarn = console.warn
const _originalConsoleError = console.error

console.log = (...args) => {
  const badgeStyle = 'background: #4f46e5; color: #ffffff; padding: 2px 6px; border-radius: 4px; font-weight: bold; font-size: 10px;'
  const textStyle = 'color: #4f46e5; font-weight: 600;'
  if (typeof args[0] === 'string') {
    _originalConsoleLog(`%cRENT+%c ${args[0]}`, badgeStyle, textStyle, ...args.slice(1))
  } else {
    _originalConsoleLog('%cRENT+:', badgeStyle, ...args)
  }
}

console.info = (...args) => {
  const badgeStyle = 'background: #06b6d4; color: #ffffff; padding: 2px 6px; border-radius: 4px; font-weight: bold; font-size: 10px;'
  const textStyle = 'color: #06b6d4; font-weight: 600;'
  if (typeof args[0] === 'string') {
    _originalConsoleInfo(`%cINFO%c ${args[0]}`, badgeStyle, textStyle, ...args.slice(1))
  } else {
    _originalConsoleInfo('%cINFO:', badgeStyle, ...args)
  }
}

console.warn = (...args) => {
  const badgeStyle = 'background: #d97706; color: #ffffff; padding: 2px 6px; border-radius: 4px; font-weight: bold; font-size: 10px;'
  const textStyle = 'color: #d97706; font-weight: 600;'
  if (typeof args[0] === 'string') {
    _originalConsoleWarn(`%cWARN%c ${args[0]}`, badgeStyle, textStyle, ...args.slice(1))
  } else {
    _originalConsoleWarn('%cWARN:', badgeStyle, ...args)
  }
}

console.error = (...args) => {
  const msg = args[0]?.toString?.() ?? ''
  if (msg.includes('Could not establish connection') || msg.includes('Receiving end does not exist')) return

  const badgeStyle = 'background: #dc2626; color: #ffffff; padding: 2px 6px; border-radius: 4px; font-weight: bold; font-size: 10px;'
  const textStyle = 'color: #dc2626; font-weight: 600;'
  if (typeof args[0] === 'string') {
    _originalConsoleError(`%cERROR%c ${args[0]}`, badgeStyle, textStyle, ...args.slice(1))
  } else {
    _originalConsoleError('%cERROR:', badgeStyle, ...args)
  }
}

// Override window.alert globally with a premium custom styled modal
window.alert = (message) => {
  const strMessage = message?.toString?.() || ''

  // Create container
  const container = document.createElement('div')
  container.style.position = 'fixed'
  container.style.inset = '0'
  container.style.zIndex = '999999'
  container.style.display = 'flex'
  container.style.alignItems = 'center'
  container.style.justifyContent = 'center'
  container.style.padding = '20px'
  container.style.fontFamily = "'Outfit', 'Inter', system-ui, sans-serif"

  // Backdrop
  const backdrop = document.createElement('div')
  backdrop.style.position = 'absolute'
  backdrop.style.inset = '0'
  backdrop.style.backgroundColor = 'rgba(15, 23, 42, 0.45)'
  backdrop.style.backdropFilter = 'blur(6px)'
  backdrop.style.transition = 'opacity 0.25s ease-out'
  backdrop.style.opacity = '0'
  container.appendChild(backdrop)

  // Card
  const card = document.createElement('div')
  card.style.position = 'relative'
  card.style.width = '100%'
  card.style.maxWidth = '380px'
  card.style.backgroundColor = '#ffffff'
  card.style.borderRadius = '24px'
  card.style.boxShadow = '0 25px 50px -12px rgba(15, 23, 42, 0.15), 0 0 1px rgba(0, 0, 0, 0.1)'
  card.style.padding = '28px 24px'
  card.style.display = 'flex'
  card.style.flexDirection = 'column'
  card.style.alignItems = 'center'
  card.style.textAlign = 'center'
  card.style.gap = '16px'
  card.style.transition = 'transform 0.25s cubic-bezier(0.34, 1.56, 0.64, 1), opacity 0.25s ease-out'
  card.style.transform = 'scale(0.9) translateY(12px)'
  card.style.opacity = '0'
  container.appendChild(card)

  // Icon (Information Circle SVG)
  const icon = document.createElement('div')
  icon.style.display = 'flex'
  icon.style.alignItems = 'center'
  icon.style.justifyContent = 'center'
  icon.style.width = '52px'
  icon.style.height = '52px'
  icon.style.borderRadius = '9999px'
  icon.style.backgroundColor = '#e0e7ff'
  icon.style.color = '#4f46e5'
  icon.innerHTML = `<svg width="28" height="28" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2.5"><path stroke-linecap="round" stroke-linejoin="round" d="M13 16h-1v-4h-1m1-4h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z" /></svg>`
  card.appendChild(icon)

  // Title
  const title = document.createElement('h3')
  title.style.fontSize = '16px'
  title.style.fontWeight = '700'
  title.style.color = '#0f172a'
  title.style.margin = '0'
  title.innerText = 'Thông báo hệ thống'
  card.appendChild(title)

  // Message
  const msgText = document.createElement('p')
  msgText.style.fontSize = '14px'
  msgText.style.color = '#475569'
  msgText.style.margin = '0'
  msgText.style.lineHeight = '1.5'
  msgText.innerText = strMessage
  card.appendChild(msgText)

  // Action Button
  const btn = document.createElement('button')
  btn.style.width = '100%'
  btn.style.padding = '11px 16px'
  btn.style.backgroundColor = '#4f46e5'
  btn.style.color = '#ffffff'
  btn.style.fontWeight = '600'
  btn.style.fontSize = '14px'
  btn.style.border = 'none'
  btn.style.borderRadius = '14px'
  btn.style.cursor = 'pointer'
  btn.style.transition = 'all 0.15s ease'
  btn.style.boxShadow = '0 4px 6px -1px rgba(79, 70, 229, 0.2)'
  btn.innerText = 'Đồng ý'
  btn.onmouseenter = () => {
    btn.style.backgroundColor = '#4338ca'
    btn.style.boxShadow = '0 6px 8px -1px rgba(79, 70, 229, 0.3)'
  }
  btn.onmouseleave = () => {
    btn.style.backgroundColor = '#4f46e5'
    btn.style.boxShadow = '0 4px 6px -1px rgba(79, 70, 229, 0.2)'
  }
  card.appendChild(btn)

  // Append to body
  document.body.appendChild(container)

  // Animate in
  setTimeout(() => {
    backdrop.style.opacity = '1'
    card.style.opacity = '1'
    card.style.transform = 'scale(1) translateY(0)'
  }, 10)

  // Close function
  const close = () => {
    backdrop.style.opacity = '0'
    card.style.opacity = '0'
    card.style.transform = 'scale(0.9) translateY(12px)'
    setTimeout(() => {
      document.body.removeChild(container)
    }, 250)
  }

  btn.onclick = close
  backdrop.onclick = close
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
