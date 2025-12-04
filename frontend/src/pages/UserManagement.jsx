import { useState, useEffect } from 'react'
import { Users, Edit, Save, X, Check, UserCheck } from 'lucide-react'
import api from '../services/api'

const UserManagement = () => {
  const [users, setUsers] = useState([])
  const [clients, setClients] = useState([])
  const [selectedUser, setSelectedUser] = useState(null)
  const [editingPermissions, setEditingPermissions] = useState(false)
  const [permissions, setPermissions] = useState({
    canViewClients: false,
    canDownloadClientReports: false,
    canPrepareReports: false,
    canEditReports: false,
    canDownloadReports: false,
    canAddClientApplications: false,
    accessibleClientIds: []
  })
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    fetchUsers()
    fetchClients()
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

  const handleUserSelect = (user) => {
    setSelectedUser(user)
    setPermissions({
      canViewClients: user.canViewClients || false,
      canDownloadClientReports: user.canDownloadClientReports || false,
      canPrepareReports: user.canPrepareReports || false,
      canEditReports: user.canEditReports || false,
      canDownloadReports: user.canDownloadReports || false,
      canAddClientApplications: user.canAddClientApplications || false,
      accessibleClientIds: user.accessibleClients?.map(client => client.id) || []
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

  const savePermissions = async () => {
    if (!selectedUser) return

    setSaving(true)
    try {
      await api.put(`/users/${selectedUser.id}/permissions`, permissions)
      // Refresh users list
      await fetchUsers()
      setEditingPermissions(false)
      // Update selected user
      const updatedUser = users.find(u => u.id === selectedUser.id)
      if (updatedUser) {
        setSelectedUser(updatedUser)
      }
    } catch (error) {
      console.error('Error saving permissions:', error)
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
        accessibleClientIds: selectedUser.accessibleClients?.map(client => client.id) || []
      })
    }
    setEditingPermissions(false)
  }

  if (loading) {
    return (
      <div className="flex items-center justify-center min-h-96">
        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-cyan-400"></div>
      </div>
    )
  }

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex items-center space-x-3">
        <div className="p-2 bg-cyan-500/10 rounded-lg">
          <Users className="w-6 h-6 text-cyan-400" />
        </div>
        <div>
          <h1 className="text-2xl font-bold text-white">User Management (UM)</h1>
          <p className="text-gray-400">Manage user permissions and access controls</p>
        </div>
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
                  {!editingPermissions && (
                    <button
                      onClick={() => setEditingPermissions(true)}
                      className="flex items-center space-x-2 px-3 py-1.5 bg-cyan-500/20 hover:bg-cyan-500/30 text-cyan-400 rounded-lg transition-colors duration-200"
                    >
                      <Edit className="w-4 h-4" />
                      <span className="text-sm">Edit Permissions</span>
                    </button>
                  )}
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
                    { key: 'canAddClientApplications', label: 'Can Add Client Applications' }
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
  )
}

export default UserManagement