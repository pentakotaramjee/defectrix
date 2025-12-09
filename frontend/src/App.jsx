import { Routes, Route, Navigate } from 'react-router-dom'
import { useState } from 'react'
import Login from './pages/Login'
import Register from './pages/Register'
import Dashboard from './pages/Dashboard'
import Clients from './pages/Clients'
import Applications from './pages/Applications'
import TestPlans from './pages/TestPlans'
import VaptReports from './pages/VaptReports'
import Defects from './pages/Defects'
import Settings from './pages/Settings'
import Notifications from './pages/Notifications'
import UserManagement from './pages/UserManagement'
import Sidebar from './components/Sidebar'
import Header from './components/Header'
import { AuthProvider, useAuth } from './hooks/useAuth'

function AppContent() {
  const { user, loading } = useAuth()
  const [sidebarOpen, setSidebarOpen] = useState(false)
  const [sidebarCollapsed, setSidebarCollapsed] = useState(true)
  const showSidebar = true

  if (loading) {
    return (
      <div className="min-h-screen bg-dark-900 flex items-center justify-center">
        <div className="animate-spin rounded-full h-32 w-32 border-b-2 border-primary-500"></div>
      </div>
    )
  }

  if (!user) {
    return (
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />
        <Route path="*" element={<Navigate to="/login" replace />} />
      </Routes>
    )
  }

  // Route protection based on user permissions
  const canAccessRoute = (path) => {
    if (user?.role === 'ADMIN') return true // Admin has access to all

    // Dashboard is always accessible
    if (path === '/dashboard' || path === '/notifications' || path === '/settings') return true

    // Check specific permissions
    switch (path) {
      case '/clients':
        return user?.canAccessClients
      case '/applications':
        return user?.canAccessApplications
      case '/test-plans':
        return user?.canAccessTestPlans
      case '/vapt-reports':
        return user?.canAccessVaptReports || user?.canViewOnlyVaptReports
      case '/defects':
        return user?.canAccessDefects
      case '/user-management':
      case '/user-registration':
        return user?.canAccessUserManagement
      default:
        return false
    }
  }

  return (
    <div className="min-h-screen bg-dark-900 flex">
      {showSidebar && <Sidebar isOpen={sidebarOpen} setIsOpen={setSidebarOpen} collapsed={sidebarCollapsed} setCollapsed={setSidebarCollapsed} />}
      <div className="flex-1 flex flex-col">
        <Header onMenuClick={() => setSidebarOpen(!sidebarOpen)} />
        <main className="flex-1 min-h-screen">
          <Routes>
            <Route path="/" element={<Navigate to="/dashboard" replace />} />
            <Route path="/dashboard" element={<Dashboard />} />
            <Route path="/user-registration" element={canAccessRoute('/user-registration') ? <UserManagement /> : <Navigate to="/dashboard" replace />} />
            <Route path="/notifications" element={<Notifications />} />
            <Route path="/settings" element={<Settings />} />
            <Route path="/clients" element={canAccessRoute('/clients') ? <Clients /> : <Navigate to="/dashboard" replace />} />
            <Route path="/applications" element={canAccessRoute('/applications') ? <Applications /> : <Navigate to="/dashboard" replace />} />
            <Route path="/test-plans" element={canAccessRoute('/test-plans') ? <TestPlans /> : <Navigate to="/dashboard" replace />} />
            <Route path="/vapt-reports" element={canAccessRoute('/vapt-reports') ? <VaptReports /> : <Navigate to="/dashboard" replace />} />
            <Route path="/defects" element={canAccessRoute('/defects') ? <Defects /> : <Navigate to="/dashboard" replace />} />
            <Route path="/user-management" element={canAccessRoute('/user-management') ? <UserManagement /> : <Navigate to="/dashboard" replace />} />
            <Route path="*" element={<Navigate to="/dashboard" replace />} />
          </Routes>
        </main>
      </div>
    </div>
  )
}

function App() {
  return (
    <AuthProvider>
      <AppContent />
    </AuthProvider>
  )
}

export default App