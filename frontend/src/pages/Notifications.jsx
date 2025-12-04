import { useState, useEffect } from 'react'
import { useNavigate } from 'react-router-dom'
import { motion } from 'framer-motion'
import { notificationsAPI } from '../services/api'
import { Bell, Check, CheckCheck, AlertTriangle, Clock, Shield, X, ArrowLeft } from 'lucide-react'
import toast from 'react-hot-toast'

const Notifications = () => {
  const navigate = useNavigate()
  const [notifications, setNotifications] = useState([])
  const [unreadCount, setUnreadCount] = useState(0)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    fetchNotifications()
    fetchUnreadCount()
  }, [])

  const fetchNotifications = async () => {
    try {
      const response = await notificationsAPI.getUnread()
      setNotifications(response.data || [])
    } catch (error) {
      console.error('Failed to fetch notifications:', error)
      // Set empty array if API fails
      setNotifications([])
    } finally {
      setLoading(false)
    }
  }

  const fetchUnreadCount = async () => {
    try {
      const response = await notificationsAPI.getCount()
      setUnreadCount(response.data.count)
    } catch (error) {
      console.error('Failed to fetch notification count:', error)
      // Set default count if API fails
      setUnreadCount(0)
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
        return <Clock className="w-6 h-6 text-orange-400" />
      case 'REPORT_EXPIRED':
        return <AlertTriangle className="w-6 h-6 text-red-400" />
      case 'SYSTEM_ALERT':
        return <Shield className="w-6 h-6 text-blue-400" />
      default:
        return <Bell className="w-6 h-6 text-gray-400" />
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

  if (loading) {
    return (
      <div className="flex items-center justify-center min-h-[60vh]">
        <div className="relative">
          <div className="animate-spin rounded-full h-16 w-16 border-4 border-primary-500 border-t-transparent"></div>
          <div className="absolute inset-0 rounded-full border-4 border-primary-400/20 animate-pulse"></div>
        </div>
      </div>
    )
  }

  return (
    <motion.div
      initial={{ opacity: 0, y: 20 }}
      animate={{ opacity: 1, y: 0 }}
      className="relative overflow-hidden rounded-2xl bg-gradient-to-br from-dark-800/50 to-dark-900/50 border border-dark-700/50 backdrop-blur-xl shadow-2xl p-6 min-h-full"
    >
      <div className="space-y-8 max-w-4xl mx-auto">
        {/* Header */}
        <div className="text-center py-8">
          <Bell className="w-16 h-16 text-cyan-400 mx-auto mb-4" />
          <h3 className="text-2xl font-bold text-white mb-2">Notifications</h3>
          <p className="text-gray-400 mb-6">Stay updated with your VAPT reports</p>
        </div>

        <div className="flex justify-between items-center mb-6">
          <button
            onClick={() => navigate('/dashboard')}
            className="btn-secondary flex items-center"
          >
            ← Back to Dashboard
          </button>
          <div className="flex items-center space-x-4">
            {unreadCount > 0 && (
              <button
                onClick={markAllAsRead}
                disabled={loading}
                className="btn-secondary flex items-center disabled:opacity-50 disabled:cursor-not-allowed"
              >
                <CheckCheck className="w-4 h-4 mr-2" />
                Mark all read
              </button>
            )}
            <div className="flex items-center space-x-2 text-sm text-gray-400 bg-dark-800/50 px-4 py-2 rounded-full border border-dark-700">
              <Bell className="w-4 h-4" />
              <span>{unreadCount} unread</span>
            </div>
          </div>
        </div>

      {/* Notifications List */}
      {notifications.length === 0 ? (
        <div className="text-center py-16">
          <Bell className="w-16 h-16 text-gray-600 mx-auto mb-4" />
          <h3 className="text-xl font-semibold text-white mb-2">No new notifications</h3>
          <p className="text-gray-400">You're all caught up! Check back later for updates.</p>
        </div>
      ) : (
        <div className="space-y-4">
          {notifications.map((notification) => (
            <div
              key={notification.id}
              className={`relative overflow-hidden rounded-2xl border backdrop-blur-xl p-6 ${getPriorityColor(notification.priority)} shadow-2xl`}
            >
              {/* Priority indicator */}
              <div className={`absolute top-0 left-0 w-1 h-full ${
                notification.priority === 'CRITICAL' ? 'bg-red-500' :
                notification.priority === 'HIGH' ? 'bg-orange-500' :
                notification.priority === 'MEDIUM' ? 'bg-yellow-500' :
                'bg-blue-500'
              }`}></div>

              <div className="flex items-start space-x-4">
                <div className="flex-shrink-0 mt-1">
                  {getNotificationIcon(notification.type, notification.priority)}
                </div>
                <div className="flex-1 min-w-0">
                  <div className="flex items-start justify-between">
                    <div className="flex-1">
                      <h3 className="text-lg font-semibold text-white mb-2">
                        {notification.title}
                      </h3>
                      <p className="text-gray-300 mb-3 leading-relaxed">
                        {notification.message}
                      </p>
                      <div className="flex items-center space-x-4 text-sm text-gray-400">
                        <span className="flex items-center">
                          <Clock className="w-4 h-4 mr-1" />
                          {formatTimeAgo(notification.createdAt)}
                        </span>
                        <span className={`px-2 py-1 rounded-full text-xs font-medium ${
                          notification.priority === 'CRITICAL' ? 'bg-red-500/20 text-red-400' :
                          notification.priority === 'HIGH' ? 'bg-orange-500/20 text-orange-400' :
                          notification.priority === 'MEDIUM' ? 'bg-yellow-500/20 text-yellow-400' :
                          'bg-blue-500/20 text-blue-400'
                        }`}>
                          {notification.priority.toLowerCase()}
                        </span>
                      </div>
                    </div>
                    <button
                      onClick={() => markAsRead(notification.id)}
                      className="flex-shrink-0 p-2 text-gray-400 hover:text-green-400 transition-colors duration-200 rounded-lg hover:bg-dark-700"
                      title="Mark as read"
                    >
                      <Check className="w-5 h-5" />
                    </button>
                  </div>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Footer */}
      <div className="text-center py-8 border-t border-dark-700">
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
          className="btn-secondary"
        >
          Check for new notifications
        </button>
      </div>
      </div>
    </motion.div>
  )
}

export default Notifications