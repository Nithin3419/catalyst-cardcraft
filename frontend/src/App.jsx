import { Link, NavLink, Route, Routes } from 'react-router-dom'
import { USE_MOCKS } from './api/config.js'
import ApplicationPage from './pages/ApplicationPage.jsx'
import StatusPage from './pages/StatusPage.jsx'
import FirstLoginPage from './pages/FirstLoginPage.jsx'
import ChangePinPage from './pages/ChangePinPage.jsx'
import NotFoundPage from './pages/NotFoundPage.jsx'

export default function App() {
  return (
    <>
      <header className="site-header">
        <Link to="/" className="brand">CardCraft</Link>
        <nav aria-label="Main">
          <NavLink to="/" end>Apply</NavLink>
          <NavLink to="/first-login">First login</NavLink>
        </nav>
      </header>
      {USE_MOCKS && <p className="mock-banner">Using mock data. No backend is being called.</p>}
      <main>
        <Routes>
          <Route path="/" element={<ApplicationPage />} />
          <Route path="/applications/:applicationId" element={<StatusPage />} />
          <Route path="/first-login" element={<FirstLoginPage />} />
          <Route path="/change-pin" element={<ChangePinPage />} />
          <Route path="*" element={<NotFoundPage />} />
        </Routes>
      </main>
    </>
  )
}
