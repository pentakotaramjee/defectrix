import { useState, useEffect } from 'react'
import { motion } from 'framer-motion'
import { Users, Edit, Save, X, Check, UserCheck } from 'lucide-react'
import api from '../services/api'

const UserManagement = () => {
  const [users, setUsers] = useState([])
  const [clients, setClients] = useState([])
  const [applications, setApplications] = useState([])
  const [selectedUser, setSelectedUser] = useState(null)
  const [editingPermissions, setEditingPermissions] = useState(false)
  const [permissions, setPermissions] = useState({
    canViewClients: false,
    canDownloadClientReports: false,
    canPrepareReports: false,
    canEditReports: false,
    canDownloadReports: false,
    canAddClientApplications: false,
    canAccessClients: false,
    canAccessApplications: false,
    canAccessTestPlans: false,
    canAccessVaptReports: false,
    canViewOnlyVaptReports: false,
    canAccessDefects: false,
    canAccessUserManagement: false,
    accessibleClientIds: [],
    accessibleApplicationIds: []
  })
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [deleting, setDeleting] = useState(false)

  useEffect(() => {
    fetchUsers()
    fetchClients()
    fetchApplications()
  }, [])

  const fetchUsers = async () => {
    try {
      const response = await api.get('/users')
      setUsers(response.data)
    } catch (error) {
      console.error('Error fetching users:', error)
    } finally {
      setLoading(false)
    }
  }

  const fetchClients = async () => {
    try {
      const response = await api.get('/users/clients')
      setClients(response.data)
    } catch (error) {
      console.error('Error fetching clients:', error)
    }
  }

  const fetchApplications = async () => {
    try {
      const response = await api.get('/users/applications')
      setApplications(response.data)
    } catch (error) {
      console.error('Error fetching applications:', error)
    }
  }

  const handleUserSelect = (user) => {
    setSelectedUser(user)
    setPermissions({
      canViewClients: user.canViewClients || false,
      canDownloadClientReports: user.canDownloadClientReports || false,
      canPrepareReports: user.canPrepareReports || false,
      canEditReports: user.canEditReports || false,
      canDownloadReports: user.canDownloadReports || false,
      canAddClientApplications: user.canAddClientApplications || false,
      canAccessClients: user.canAccessClients || false,
      canAccessApplications: user.canAccessApplications || false,
      canAccessTestPlans: user.canAccessTestPlans || false,
      canAccessVaptReports: user.canAccessVaptReports || false,
      canViewOnlyVaptReports: user.canViewOnlyVaptReports || false,
      canAccessDefects: user.canAccessDefects || false,
      canAccessUserManagement: user.canAccessUserManagement || false,
      accessibleClientIds: user.accessibleClients?.map(client => client.id) || [],
      accessibleApplicationIds: user.accessibleApplications?.map(app => app.id) || []
    })
    setEditingPermissions(false)
  }

  const handlePermissionChange = (permission, value) => {
    setPermissions(prev => ({
      ...prev,
      [permission]: value
    }))
  }

  const handleClientAccessChange = (clientId, checked) => {
    setPermissions(prev => ({
      ...prev,
      accessibleClientIds: checked
        ? [...prev.accessibleClientIds, clientId]
        : prev.accessibleClientIds.filter(id => id !== clientId)
    }))
  }

  const handleApplicationAccessChange = (applicationId, checked) => {
    setPermissions(prev => ({
      ...prev,
      accessibleApplicationIds: checked
        ? [...prev.accessibleApplicationIds, applicationId]
        : prev.accessibleApplicationIds.filter(id => id !== applicationId)
    }))
  }

  const savePermissions = async () => {
    if (!selectedUser) return

    setSaving(true)
    try {
      console.log('Sending permissions:', permissions)
      const response = await api.put(`/users/${selectedUser.id}/permissions`, permissions)
      console.log('Permissions saved successfully:', response.data)

      // Refresh users list
      await fetchUsers()
      setEditingPermissions(false)

      // Fetch updated user details
      const userResponse = await api.get(`/users/${selectedUser.id}`)
      console.log('Fetched updated user:', userResponse.data)
      const updatedUser = userResponse.data
      setSelectedUser(updatedUser)

      // Update permissions state to reflect the saved changes
      setPermissions({
        canViewClients: updatedUser.canViewClients || false,
        canDownloadClientReports: updatedUser.canDownloadClientReports || false,
        canPrepareReports: updatedUser.canPrepareReports || false,
        canEditReports: updatedUser.canEditReports || false,
        canDownloadReports: updatedUser.canDownloadReports || false,
        canAddClientApplications: updatedUser.canAddClientApplications || false,
        canAccessClients: updatedUser.canAccessClients || false,
        canAccessApplications: updatedUser.canAccessApplications || false,
        canAccessTestPlans: updatedUser.canAccessTestPlans || false,
        canAccessVaptReports: updatedUser.canAccessVaptReports || false,
        canViewOnlyVaptReports: updatedUser.canViewOnlyVaptReports || false,
        canAccessDefects: updatedUser.canAccessDefects || false,
        canAccessUserManagement: updatedUser.canAccessUserManagement || false,
        accessibleClientIds: updatedUser.accessibleClients?.map(client => client.id) || [],
        accessibleApplicationIds: updatedUser.accessibleApplications?.map(app => app.id) || []
      })

      console.log('User data updated successfully')
    } catch (error) {
      console.error('Error saving permissions:', error)
      console.error('Error response:', error.response?.data)
      alert('Failed to save permissions: ' + (error.response?.data?.error || error.message))
    } finally {
      setSaving(false)
    }
  }

  const cancelEditing = () => {
    if (selectedUser) {
      setPermissions({
        canViewClients: selectedUser.canViewClients || false,
        canDownloadClientReports: selectedUser.canDownloadClientReports || false,
        canPrepareReports: selectedUser.canPrepareReports || false,
        canEditReports: selectedUser.canEditReports || false,
        canDownloadReports: selectedUser.canDownloadReports || false,
        canAddClientApplications: selectedUser.canAddClientApplications || false,
        canAccessClients: selectedUser.canAccessClients || false,
        canAccessApplications: selectedUser.canAccessApplications || false,
        canAccessTestPlans: selectedUser.canAccessTestPlans || false,
        canAccessVaptReports: selectedUser.canAccessVaptReports || false,
        canViewOnlyVaptReports: selectedUser.canViewOnlyVaptReports || false,
        canAccessDefects: selectedUser.canAccessDefects || false,
        canAccessUserManagement: selectedUser.canAccessUserManagement || false,
        accessibleClientIds: selectedUser.accessibleClients?.map(client => client.id) || [],
        accessibleApplicationIds: selectedUser.accessibleApplications?.map(app => app.id) || []
      })
    }
    setEditingPermissions(false)
  }

  const deleteUser = async () => {
    if (!selectedUser) return

    if (!window.confirm(`Are you sure you want to delete user ${selectedUser.firstName} ${selectedUser.lastName}?`)) {
      return
    }

    setDeleting(true)
    try {
      await api.delete(`/users/${selectedUser.id}`)
      setUsers(users.filter(u => u.id !== selectedUser.id))
      setSelectedUser(null)
    } catch (error) {
      console.error('Error deleting user:', error)
      alert('Failed to delete user')
    } finally {
      setDeleting(false)
    }
  }

  if (loading) {
    return (
      <div className="flex items-center justify-center min-h-96">
        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-cyan-400"></div>
      </div>
    )
  }

  return (
    <motion.div
      initial={{ opacity: 0, y: 20 }}
      animate={{ opacity: 1, y: 0 }}
      className="relative overflow-hidden rounded-2xl bg-gradient-to-br from-dark-800/50 to-dark-900/50 border border-dark-700/50 backdrop-blur-xl shadow-2xl p-6 min-h-full"
    >
      <div className="space-y-6">
        {/* Header */}
        <div className="text-center py-8">
          <Users className="w-16 h-16 text-cyan-400 mx-auto mb-4" />
          <h3 className="text-2xl font-bold text-white mb-2">User Management</h3>
          <p className="text-gray-400 mb-6">Manage user permissions and access controls</p>
        </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Users List */}
        <div className="lg:col-span-1">
          <div className="bg-dark-800/50 backdrop-blur-sm rounded-xl border border-dark-700/50 p-6">
            <h2 className="text-lg font-semibold text-white mb-4">Registered Users</h2>
            <div className="space-y-2 max-h-96 overflow-y-auto">
              {users.map((user) => (
                <div
                  key={user.id}
                  onClick={() => handleUserSelect(user)}
                  className={`p-3 rounded-lg cursor-pointer transition-all duration-200 ${
                    selectedUser?.id === user.id
                      ? 'bg-cyan-500/20 border border-cyan-400/50'
                      : 'bg-dark-700/50 hover:bg-dark-700/70 border border-transparent'
                  }`}
                >
                  <div className="flex items-center space-x-3">
                    <div className="w-8 h-8 bg-cyan-500/20 rounded-full flex items-center justify-center">
                      <UserCheck className="w-4 h-4 text-cyan-400" />
                    </div>
                    <div className="flex-1 min-w-0">
                      <p className="text-sm font-medium text-white truncate">
                        {user.firstName} {user.lastName}
                      </p>
                      <p className="text-xs text-gray-400 truncate">{user.username}</p>
                    </div>
                    <div className={`px-2 py-1 rounded-full text-xs font-medium ${
                      user.role === 'ADMIN' ? 'bg-red-500/20 text-red-400' :
                      user.role === 'MANAGER' ? 'bg-yellow-500/20 text-yellow-400' :
                      'bg-blue-500/20 text-blue-400'
                    }`}>
                      {user.role}
                    </div>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>

        {/* User Details and Permissions */}
        <div className="lg:col-span-2">
          {selectedUser ? (
            <div className="space-y-6">
              {/* User Info */}
              <div className="bg-dark-800/50 backdrop-blur-sm rounded-xl border border-dark-700/50 p-6">
                <div className="flex items-center justify-between mb-4">
                  <h2 className="text-lg font-semibold text-white">User Details</h2>
                  <div className="flex space-x-2">
                    {!editingPermissions && (
                      <button
                        onClick={() => setEditingPermissions(true)}
                        className="flex items-center space-x-2 px-3 py-1.5 bg-cyan-500/20 hover:bg-cyan-500/30 text-cyan-400 rounded-lg transition-colors duration-200"
                      >
                        <Edit className="w-4 h-4" />
                        <span className="text-sm">Edit Permissions</span>
                      </button>
                    )}
                    <button
                      onClick={deleteUser}
                      disabled={deleting}
                      className="flex items-center space-x-2 px-3 py-1.5 bg-red-500/20 hover:bg-red-500/30 text-red-400 rounded-lg transition-colors duration-200 disabled:opacity-50"
                    >
                      {deleting ? (
                        <div className="animate-spin rounded-full h-4 w-4 border-b-2 border-red-400"></div>
                      ) : (
                        <X className="w-4 h-4" />
                      )}
                      <span className="text-sm">Delete User</span>
                    </button>
                  </div>
                </div>

                <div className="grid grid-cols-2 gap-4 mb-4">
                  <div>
                    <label className="block text-sm font-medium text-gray-400 mb-1">Name</label>
                    <p className="text-white">{selectedUser.firstName} {selectedUser.lastName}</p>
                  </div>
                  <div>
                    <label className="block text-sm font-medium text-gray-400 mb-1">Username</label>
                    <p className="text-white">{selectedUser.username}</p>
                  </div>
                  <div>
                    <label className="block text-sm font-medium text-gray-400 mb-1">Email</label>
                    <p className="text-white">{selectedUser.email}</p>
                  </div>
                  <div>
                    <label className="block text-sm font-medium text-gray-400 mb-1">Role</label>
                    <p className="text-white">{selectedUser.role}</p>
                  </div>
                </div>
              </div>

              {/* Permissions */}
              <div className="bg-dark-800/50 backdrop-blur-sm rounded-xl border border-dark-700/50 p-6">
                <h3 className="text-lg font-semibold text-white mb-4">Permissions</h3>

                <div className="grid grid-cols-1 md:grid-cols-2 gap-4 mb-6">
                  {[
                    { key: 'canViewClients', label: 'Can View Clients' },
                    { key: 'canDownloadClientReports', label: 'Can Download Client Reports' },
                    { key: 'canPrepareReports', label: 'Can Prepare Reports' },
                    { key: 'canEditReports', label: 'Can Edit Reports' },
                    { key: 'canDownloadReports', label: 'Can Download Reports' },
                    { key: 'canAddClientApplications', label: 'Can Add Client Applications' },
                    { key: 'canAccessClients', label: 'Can Access Clients Tab' },
                    { key: 'canAccessApplications', label: 'Can Access Applications Tab' },
                    { key: 'canAccessTestPlans', label: 'Can Access Test Plans Tab' },
                    { key: 'canAccessVaptReports', label: 'Can Access VAPT Reports Tab' },
                    { key: 'canViewOnlyVaptReports', label: 'Can View Only VAPT Reports (Assigned Projects)' },
                    { key: 'canAccessDefects', label: 'Can Access Defects Tab' },
                    { key: 'canAccessUserManagement', label: 'Can Access User Management Tab' }
                  ].map(({ key, label }) => (
                    <div key={key} className="flex items-center space-x-3">
                      <input
                        type="checkbox"
                        id={key}
                        checked={permissions[key]}
                        onChange={(e) => handlePermissionChange(key, e.target.checked)}
                        disabled={!editingPermissions}
                        className="w-4 h-4 text-cyan-400 bg-dark-700 border-dark-600 rounded focus:ring-cyan-400 focus:ring-2"
                      />
                      <label htmlFor={key} className="text-sm text-gray-300">
                        {label}
                      </label>
                    </div>
                  ))}
                </div>

                {/* Client Access */}
                <div className="mb-6">
                  <h4 className="text-md font-medium text-white mb-3">Accessible Clients</h4>
                  <div className="grid grid-cols-1 md:grid-cols-2 gap-2 max-h-48 overflow-y-auto">
                    {clients.map((client) => (
                      <div key={client.id} className="flex items-center space-x-3">
                        <input
                          type="checkbox"
                          id={`client-${client.id}`}
                          checked={permissions.accessibleClientIds.includes(client.id)}
                          onChange={(e) => handleClientAccessChange(client.id, e.target.checked)}
                          disabled={!editingPermissions}
                          className="w-4 h-4 text-cyan-400 bg-dark-700 border-dark-600 rounded focus:ring-cyan-400 focus:ring-2"
                        />
                        <label htmlFor={`client-${client.id}`} className="text-sm text-gray-300">
                          {client.clientName}
                        </label>
                      </div>
                    ))}
                  </div>
                </div>

                {/* Application Access */}
                <div className="mb-6">
                  <h4 className="text-md font-medium text-white mb-3">Assigned Projects (Applications)</h4>
                  <div className="grid grid-cols-1 md:grid-cols-2 gap-2 max-h-48 overflow-y-auto">
                    {applications.map((app) => (
                      <div key={app.id} className="flex items-center space-x-3">
                        <input
                          type="checkbox"
                          id={`app-${app.id}`}
                          checked={permissions.accessibleApplicationIds.includes(app.id)}
                          onChange={(e) => handleApplicationAccessChange(app.id, e.target.checked)}
                          disabled={!editingPermissions}
                          className="w-4 h-4 text-cyan-400 bg-dark-700 border-dark-600 rounded focus:ring-cyan-400 focus:ring-2"
                        />
                        <label htmlFor={`app-${app.id}`} className="text-sm text-gray-300">
                          {app.applicationName} ({app.client.clientName})
                        </label>
                      </div>
                    ))}
                  </div>
                </div>

                {/* Action Buttons */}
                {editingPermissions && (
                  <div className="flex space-x-3">
                    <button
                      onClick={savePermissions}
                      disabled={saving}
                      className="flex items-center space-x-2 px-4 py-2 bg-green-500/20 hover:bg-green-500/30 text-green-400 rounded-lg transition-colors duration-200 disabled:opacity-50"
                    >
                      {saving ? (
                        <div className="animate-spin rounded-full h-4 w-4 border-b-2 border-green-400"></div>
                      ) : (
                        <Save className="w-4 h-4" />
                      )}
                      <span>Save</span>
                    </button>
                    <button
                      onClick={cancelEditing}
                      className="flex items-center space-x-2 px-4 py-2 bg-gray-500/20 hover:bg-gray-500/30 text-gray-400 rounded-lg transition-colors duration-200"
                    >
                      <X className="w-4 h-4" />
                      <span>Cancel</span>
                    </button>
                  </div>
                )}
              </div>
            </div>
          ) : (
            <div className="bg-dark-800/50 backdrop-blur-sm rounded-xl border border-dark-700/50 p-12 text-center">
              <Users className="w-16 h-16 text-gray-600 mx-auto mb-4" />
              <h3 className="text-lg font-medium text-gray-400 mb-2">Select a User</h3>
              <p className="text-gray-500">Choose a user from the list to view and manage their permissions</p>
            </div>
          )}
        </div>
      </div>
      </div>
    </motion.div>
  )
}

export default UserManagement