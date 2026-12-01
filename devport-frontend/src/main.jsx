const API_BASE = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8086';
const originalFetch = window.fetch;
window.fetch = (input, init) => {
  const url = typeof input === 'string' && input.startsWith('http://localhost:8086')
    ? input.replace('http://localhost:8086', API_BASE)
    : input;
  return originalFetch(url, init);
};


import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './App.jsx'

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <App />
  </StrictMode>,
)
