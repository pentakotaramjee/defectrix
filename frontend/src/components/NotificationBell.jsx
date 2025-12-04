import { useState, useEffect } from 'react'
import { Bell, X, Check, CheckCheck, AlertTriangle, Clock, Shield } from 'lucide-react'
import { motion } from 'framer-motion'
import { notificationsAPI } from '../services/api'
import toast from 'react-hot-toast'

const NotificationBell = () => {
  const [notifications, setNotifications] = useState([])
  const [unreadCount, setUnreadCount] = useState(0)
  const [isOpen, setIsOpen] = useState(false)
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    fetchNotifications()
    fetchUnreadCount()

    // Auto-refresh every 30 seconds
    const interval = setInterval(() => {
      fetchUnreadCount()
    }, 30000)

    return () => clearInterval(interval)
  }, [])

  const fetchNotifications = async () => {
    try {
      const response = await notificationsAPI.getUnread()
      setNotifications(response.data)
    } catch (error) {
      console.error('Failed to fetch notifications:', error)
    }
  }

  const fetchUnreadCount = async () => {
    try {
      const response = await notificationsAPI.getCount()
      setUnreadCount(response.data.count)
    } catch (error) {
      console.error('Failed to fetch notification count:', error)
    }
  }

  const markAsRead = async (notificationId) => {
    try {
      await notificationsAPI.markAsRead(notificationId)
      setNotifications(notifications.filter(n => n.id !== notificationId))
      setUnreadCount(prev => Math.max(0, prev - 1))
      toast.success('Notification marked as read')
    } catch (error) {
      console.error('Failed to mark notification as read:', error)
      toast.error('Failed to mark notification as read')
    }
  }

  const markAllAsRead = async () => {
    try {
      setLoading(true)
      await notificationsAPI.markAllAsRead()
      setNotifications([])
      setUnreadCount(0)
      toast.success('All notifications marked as read')
    } catch (error) {
      console.error('Failed to mark all notifications as read:', error)
      toast.error('Failed to mark all notifications as read')
    } finally {
      setLoading(false)
    }
  }

  const getNotificationIcon = (type, priority) => {
    switch (type) {
      case 'REPORT_EXPIRY_WARNING':
        return <Clock className="w-5 h-5 text-orange-400" />
      case 'REPORT_EXPIRED':
        return <AlertTriangle className="w-5 h-5 text-red-400" />
      case 'SYSTEM_ALERT':
        return <Shield className="w-5 h-5 text-blue-400" />
      default:
        return <Bell className="w-5 h-5 text-gray-400" />
    }
  }

  const getPriorityColor = (priority) => {
    switch (priority) {
      case 'CRITICAL':
        return 'border-red-500/30 bg-red-500/10'
      case 'HIGH':
        return 'border-orange-500/30 bg-orange-500/10'
      case 'MEDIUM':
        return 'border-yellow-500/30 bg-yellow-500/10'
      case 'LOW':
        return 'border-blue-500/30 bg-blue-500/10'
      default:
        return 'border-gray-500/30 bg-gray-500/10'
    }
  }

  const formatTimeAgo = (dateString) => {
    const now = new Date()
    const date = new Date(dateString)
    const diffInMinutes = Math.floor((now - date) / (1000 * 60))

    if (diffInMinutes < 1) return 'Just now'
    if (diffInMinutes < 60) return `${diffInMinutes}m ago`

    const diffInHours = Math.floor(diffInMinutes / 60)
    if (diffInHours < 24) return `${diffInHours}h ago`

    const diffInDays = Math.floor(diffInHours / 24)
    return `${diffInDays}d ago`
  }

  return (
    <div className="relative">
      {/* Notification Bell Button */}
      <motion.button
        whileHover={{ scale: 1.1 }}
        whileTap={{ scale: 0.9 }}
        onClick={() => setIsOpen(!isOpen)}
        className="relative p-3 text-gray-400 hover:text-cyan-400 transition-all duration-300 rounded-xl hover:bg-slate-700/50 border border-slate-600/30 hover:border-cyan-400/50 backdrop-blur-sm group"
      >
        <Bell className="w-6 h-6 group-hover:animate-bounce" />
        {unreadCount > 0 && (
          <motion.span
            initial={{ scale: 0 }}
            animate={{ scale: 1 }}
            className="absolute -top-1 -right-1 bg-gradient-to-r from-red-500 to-pink-500 text-white text-xs rounded-full h-6 w-6 flex items-center justify-center font-bold shadow-lg shadow-red-500/50 animate-pulse"
          >
            {unreadCount > 99 ? '99+' : unreadCount}
          </motion.span>
        )}
        {/* Glow effect */}
        <div className="absolute inset-0 bg-cyan-400/20 rounded-xl opacity-0 group-hover:opacity-100 transition-opacity duration-300 blur-sm"></div>
      </motion.button>

      {/* Notification Dropdown */}
      {isOpen && (
        <motion.div
          initial={{ opacity: 0, y: -20, scale: 0.95 }}
          animate={{ opacity: 1, y: 0, scale: 1 }}
          exit={{ opacity: 0, y: -20, scale: 0.95 }}
          className="fixed right-4 top-20 w-96 bg-gradient-to-br from-slate-800/95 to-slate-900/95 border border-slate-700/50 rounded-2xl shadow-2xl backdrop-blur-xl z-[99999] max-h-96 overflow-hidden"
        >
          {/* Animated background */}
          <div className="absolute inset-0 bg-gradient-to-br from-cyan-500/10 via-transparent to-purple-500/10 rounded-2xl"></div>

          {/* Header */}
          <div className="relative flex items-center justify-between p-6 border-b border-slate-700/50">
            <div className="flex items-center space-x-3">
              <div className="p-2 bg-cyan-500/20 rounded-lg">
                <Bell className="w-5 h-5 text-cyan-400" />
              </div>
              <h3 className="text-lg font-bold bg-gradient-to-r from-cyan-400 to-purple-400 bg-clip-text text-transparent">Notifications</h3>
            </div>
            <div className="flex items-center space-x-2">
              {unreadCount > 0 && (
                <motion.button
                  whileHover={{ scale: 1.05 }}
                  whileTap={{ scale: 0.95 }}
                  onClick={markAllAsRead}
                  disabled={loading}
                  className="text-sm bg-gradient-to-r from-cyan-500/20 to-purple-500/20 text-cyan-400 hover:text-white px-3 py-1.5 rounded-lg border border-cyan-500/30 hover:border-cyan-400/50 transition-all duration-200 disabled:opacity-50 disabled:cursor-not-allowed flex items-center"
                >
                  <CheckCheck className="w-4 h-4 mr-1" />
                  Mark all read
                </motion.button>
              )}
              <motion.button
                whileHover={{ scale: 1.1 }}
                whileTap={{ scale: 0.9 }}
                onClick={() => setIsOpen(false)}
                className="p-2 text-gray-400 hover:text-white hover:bg-slate-700/50 rounded-lg transition-all duration-200"
              >
                <X className="w-5 h-5" />
              </motion.button>
            </div>
          </div>

          {/* Notifications List */}
          <div className="max-h-80 overflow-y-auto">
            {notifications.length === 0 ? (
              <div className="p-8 text-center text-gray-400">
                <Bell className="w-12 h-12 mx-auto mb-4 opacity-50" />
                <p>No new notifications</p>
              </div>
            ) : (
              notifications.map((notification) => (
                <div
                  key={notification.id}
                  className={`p-4 border-b border-dark-700 hover:bg-dark-700/50 transition-colors duration-200 ${getPriorityColor(notification.priority)}`}
                >
                  <div className="flex items-start space-x-3">
                    <div className="flex-shrink-0 mt-1">
                      {getNotificationIcon(notification.type, notification.priority)}
                    </div>
                    <div className="flex-1 min-w-0">
                      <div className="flex items-start justify-between">
                        <div className="flex-1">
                          <p className="text-sm font-medium text-white">
                            {notification.title}
                          </p>
                          <p className="text-sm text-gray-300 mt-1">
                            {notification.message}
                          </p>
                          <p className="text-xs text-gray-500 mt-2">
                            {formatTimeAgo(notification.createdAt)}
                          </p>
                        </div>
                        <button
                          onClick={() => markAsRead(notification.id)}
                          className="flex-shrink-0 ml-2 p-1 text-gray-400 hover:text-green-400 transition-colors duration-200"
                          title="Mark as read"
                        >
                          <Check className="w-4 h-4" />
                        </button>
                      </div>
                    </div>
                  </div>
                </div>
              ))
            )}
          </div>

          {/* Footer */}
          {notifications.length > 0 && (
            <div className="p-3 border-t border-dark-700 bg-dark-800/50">
              <button
                onClick={async () => {
                  try {
                    await notificationsAPI.triggerCheck()
                    toast.success('Notification check triggered')
                    fetchNotifications()
                    fetchUnreadCount()
                  } catch (error) {
                    console.error('Failed to trigger notification check:', error)
                    toast.error('Failed to trigger notification check')
                  }
                }}
                className="w-full text-sm text-blue-400 hover:text-blue-300 py-2"
              >
                Check for new notifications
              </button>
            </div>
          )}
        </motion.div>
      )}
    </div>
  )
}

export default NotificationBell