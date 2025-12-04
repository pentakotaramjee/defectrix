import { useAuth } from '../hooks/useAuth'
import { LogOut, User, Shield, Settings, Menu } from 'lucide-react'
import { motion } from 'framer-motion'
import NotificationBell from './NotificationBell'
import { useState } from 'react'
import { Link } from 'react-router-dom'

const Header = ({ onMenuClick }) => {
  const { user, logout } = useAuth()
  const [navMenuOpen, setNavMenuOpen] = useState(false)

  return (
    <motion.header
      initial={{ y: -100, opacity: 0 }}
      animate={{ y: 0, opacity: 1 }}
      className="relative overflow-hidden bg-gradient-to-r from-dark-900 via-dark-800 to-dark-900 border-b border-dark-700/50 backdrop-blur-xl"
    >
      {/* Animated background */}
      <div className="absolute inset-0 bg-gradient-to-r from-cyan-500/5 via-purple-500/5 to-pink-500/5 animate-pulse"></div>
      <div className="absolute inset-0 bg-[radial-gradient(circle_at_30%_20%,rgba(59,130,246,0.1),transparent_50%)]"></div>
      <div className="absolute inset-0 bg-[radial-gradient(circle_at_70%_80%,rgba(168,85,247,0.1),transparent_50%)]"></div>

      <div className="relative px-6 py-4">
        <div className="flex items-center justify-between">
          <div className="flex items-center space-x-4">
            <motion.button
              whileHover={{ scale: 1.05 }}
              whileTap={{ scale: 0.95 }}
              onClick={onMenuClick}
              className="lg:hidden p-2 rounded-lg bg-dark-700/50 border border-dark-600/50 text-gray-400 hover:text-white hover:bg-dark-700/70 transition-all duration-200 backdrop-blur-sm"
            >
              <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M4 6h16M4 12h16M4 18h16" />
              </svg>
            </motion.button>

            <div className="flex items-center space-x-3">
              <div className="relative">
                <Shield className="w-8 h-8 text-cyan-400 drop-shadow-lg" />
                <div className="absolute -top-1 -right-1 w-3 h-3 bg-green-400 rounded-full border-2 border-dark-800 animate-pulse"></div>
              </div>
              <div>
                <h1 className="text-xl font-bold bg-gradient-to-r from-cyan-400 via-blue-400 to-purple-400 bg-clip-text text-transparent">
                  D E F E C T R I X
                </h1>
                <p className="text-xs text-gray-400 -mt-1">VAPT Portal</p>
              </div>
            </div>

            {/* Desktop Navigation Menu */}
            <div className="hidden lg:block relative">
              <motion.button
                whileHover={{ scale: 1.05 }}
                whileTap={{ scale: 0.95 }}
                onClick={() => setNavMenuOpen(!navMenuOpen)}
                className="flex items-center space-x-2 px-3 py-2 rounded-lg bg-dark-700/50 border border-dark-600/50 text-gray-400 hover:text-white hover:bg-dark-700/70 transition-all duration-200 backdrop-blur-sm"
              >
                <Menu className="w-5 h-5" />
                <span className="text-sm font-medium">Menu</span>
              </motion.button>

              {/* Navigation Dropdown */}
              {navMenuOpen && (
                <motion.div
                  initial={{ opacity: 0, y: -10 }}
                  animate={{ opacity: 1, y: 0 }}
                  exit={{ opacity: 0, y: -10 }}
                  className="absolute top-full left-0 mt-2 w-48 bg-dark-800/95 backdrop-blur-xl rounded-lg border border-dark-700/50 shadow-xl z-50"
                >
                  <div className="p-2 space-y-1">
                    <Link
                      to="/dashboard"
                      onClick={() => setNavMenuOpen(false)}
                      className="flex items-center space-x-3 px-3 py-2 text-sm text-gray-300 hover:text-white hover:bg-dark-700/50 rounded-md transition-colors duration-200"
                    >
                      <Shield className="w-4 h-4" />
                      <span>Dashboard</span>
                    </Link>
                    <Link
                      to="/clients"
                      onClick={() => setNavMenuOpen(false)}
                      className="flex items-center space-x-3 px-3 py-2 text-sm text-gray-300 hover:text-white hover:bg-dark-700/50 rounded-md transition-colors duration-200"
                    >
                      <User className="w-4 h-4" />
                      <span>Clients</span>
                    </Link>
                    <Link
                      to="/applications"
                      onClick={() => setNavMenuOpen(false)}
                      className="flex items-center space-x-3 px-3 py-2 text-sm text-gray-300 hover:text-white hover:bg-dark-700/50 rounded-md transition-colors duration-200"
                    >
                      <Settings className="w-4 h-4" />
                      <span>Applications</span>
                    </Link>
                    <Link
                      to="/test-plans"
                      onClick={() => setNavMenuOpen(false)}
                      className="flex items-center space-x-3 px-3 py-2 text-sm text-gray-300 hover:text-white hover:bg-dark-700/50 rounded-md transition-colors duration-200"
                    >
                      <Menu className="w-4 h-4" />
                      <span>Test Plans</span>
                    </Link>
                    <Link
                      to="/vapt-reports"
                      onClick={() => setNavMenuOpen(false)}
                      className="flex items-center space-x-3 px-3 py-2 text-sm text-gray-300 hover:text-white hover:bg-dark-700/50 rounded-md transition-colors duration-200"
                    >
                      <Shield className="w-4 h-4" />
                      <span>VAPT Reports</span>
                    </Link>
                    <Link
                      to="/defects"
                      onClick={() => setNavMenuOpen(false)}
                      className="flex items-center space-x-3 px-3 py-2 text-sm text-gray-300 hover:text-white hover:bg-dark-700/50 rounded-md transition-colors duration-200"
                    >
                      <User className="w-4 h-4" />
                      <span>Defects</span>
                    </Link>
                    <Link
                      to="/user-management"
                      onClick={() => setNavMenuOpen(false)}
                      className="flex items-center space-x-3 px-3 py-2 text-sm text-gray-300 hover:text-white hover:bg-dark-700/50 rounded-md transition-colors duration-200"
                    >
                      <User className="w-4 h-4" />
                      <span>UM</span>
                    </Link>
                  </div>
                </motion.div>
              )}
            </div>
          </div>

          <div className="flex items-center space-x-4">
            {/* Notifications */}
            <NotificationBell />

            {/* Settings */}
            <motion.button
              whileHover={{ scale: 1.05 }}
              whileTap={{ scale: 0.95 }}
              onClick={() => window.location.href = '/settings'}
              className="lg:hidden p-2 rounded-lg bg-dark-700/50 border border-dark-600/50 text-gray-400 hover:text-white hover:bg-dark-700/70 transition-all duration-200 backdrop-blur-sm"
            >
              <Settings className="w-5 h-5" />
            </motion.button>

            {/* User Profile */}
            <div className="flex items-center space-x-3 pl-4 border-l border-dark-700/50">
              <div className="flex items-center space-x-3">
                <div className="relative">
                  <div className="w-10 h-10 rounded-full bg-gradient-to-br from-cyan-400 to-purple-500 flex items-center justify-center ring-2 ring-dark-700/50">
                    <User className="w-5 h-5 text-white" />
                  </div>
                  <div className="absolute -bottom-1 -right-1 w-4 h-4 bg-green-400 rounded-full border-2 border-dark-800 flex items-center justify-center">
                    <div className="w-2 h-2 bg-white rounded-full"></div>
                  </div>
                </div>

                <div className="hidden md:block">
                  <p className="text-sm font-medium text-white">
                    {user?.firstName || user?.username}
                  </p>
                  <div className="flex items-center space-x-2">
                    <span className={`text-xs px-2 py-1 rounded-full font-medium ${
                      user?.role === 'ADMIN' ? 'bg-red-500/20 text-red-400 border border-red-500/30' :
                      user?.role === 'MANAGER' ? 'bg-purple-500/20 text-purple-400 border border-purple-500/30' :
                      user?.role === 'DEVELOPER' ? 'bg-blue-500/20 text-blue-400 border border-blue-500/30' :
                      'bg-gray-500/20 text-gray-400 border border-gray-500/30'
                    }`}>
                      {user?.role}
                    </span>
                  </div>
                </div>
              </div>

              <motion.button
                whileHover={{ scale: 1.05 }}
                whileTap={{ scale: 0.95 }}
                onClick={logout}
                className="flex items-center space-x-2 p-2 rounded-lg bg-red-500/10 border border-red-500/20 text-red-400 hover:text-white hover:bg-red-500/20 transition-all duration-200 backdrop-blur-sm"
              >
                <LogOut className="w-4 h-4" />
                <span className="hidden sm:inline text-sm font-medium">Logout</span>
              </motion.button>
            </div>
          </div>
        </div>
      </div>

      {/* Bottom glow effect */}
      <div className="absolute bottom-0 left-0 right-0 h-px bg-gradient-to-r from-transparent via-cyan-400/50 to-transparent"></div>
    </motion.header>
  )
}

export default Header