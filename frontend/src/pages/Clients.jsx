import { useState, useEffect } from 'react'
import { useNavigate } from 'react-router-dom'
import { motion } from 'framer-motion'
import { clientsAPI } from '../services/api'
import { Plus, Search, Edit, Trash2, Upload, Users } from 'lucide-react'
import toast from 'react-hot-toast'
import Papa from 'papaparse'

const Clients = () => {
  const navigate = useNavigate()
  const [clients, setClients] = useState([])
  const [loading, setLoading] = useState(true)
  const [searchTerm, setSearchTerm] = useState('')
  const [showModal, setShowModal] = useState(false)
  const [editingClient, setEditingClient] = useState(null)
  const [formData, setFormData] = useState({
    clientName: '',
    email: '',
    contactNumber: '',
    manager: ''
  })
  const [bulkUploading, setBulkUploading] = useState(false)

  useEffect(() => {
    fetchClients()
  }, [])

  const fetchClients = async () => {
    try {
      const response = await clientsAPI.getAll()
      setClients(response.data)
    } catch (error) {
      console.error('Failed to fetch clients:', error)
      toast.error('Failed to fetch clients')
      setClients([])
    } finally {
      setLoading(false)
    }
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    try {
      if (editingClient) {
        const updatedClient = await clientsAPI.update(editingClient.id, formData)
        setClients(clients.map(client =>
          client.id === editingClient.id ? updatedClient.data : client
        ))
        toast.success('Client updated successfully')
      } else {
        const newClient = await clientsAPI.create(formData)
        setClients([...clients, newClient.data])
        toast.success('Client created successfully')
      }
      setShowModal(false)
      resetForm()
    } catch (error) {
      toast.error('Failed to save client')
    }
  }

  const handleEdit = (client) => {
    setEditingClient(client)
    setFormData({
      clientName: client.clientName,
      email: client.email,
      contactNumber: client.contactNumber || '',
      manager: client.manager || ''
    })
    setShowModal(true)
  }

  const handleDelete = async (id) => {
    if (window.confirm('Are you sure you want to delete this client?')) {
      try {
        await clientsAPI.delete(id)
        toast.success('Client deleted successfully')
        fetchClients()
      } catch (error) {
        toast.error('Failed to delete client')
      }
    }
  }

  const handleBulkUpload = async (event) => {
    const file = event.target.files[0]
    if (!file) return

    if (!file.name.endsWith('.csv')) {
      toast.error('Please select a CSV file')
      return
    }

    setBulkUploading(true)

    try {
      // Try parsing with different delimiters
      const tryParse = (delimiter) => {
        return new Promise((resolve) => {
          Papa.parse(file, {
            header: true,
            delimiter: delimiter,
            skipEmptyLines: true,
            complete: (results) => resolve(results),
            error: () => resolve(null)
          });
        });
      };

      let results = await tryParse('\t'); // Try tab first
      if (!results || !results.data || results.data.length === 0 || !results.data[0]['Client Name']) {
        results = await tryParse(','); // Try comma
      }
      if (!results || !results.data || results.data.length === 0 || !results.data[0]['Client Name']) {
        results = await tryParse(';'); // Try semicolon
      }

      if (!results || !results.data || results.data.length === 0) {
        toast.error('Failed to parse CSV file with any delimiter');
        setBulkUploading(false);
        return;
      }

      const clients = results.data.map(row => ({
        clientName: row['Client Name']?.trim(),
        email: row['Email']?.trim(),
        contactNumber: row['Contact']?.trim(),
        manager: row['Manager']?.trim()
      })).filter(client => client.clientName && client.email)

      if (clients.length === 0) {
        toast.error('No valid clients found in CSV')
        setBulkUploading(false)
        return
      }

      const response = await clientsAPI.bulkCreate(clients)
      toast.success(`Successfully uploaded ${response.data.length} clients`)
      fetchClients() // Refresh the list
    } catch (error) {
      console.error('Bulk upload error:', error)
      console.error('Error response data:', error.response?.data)
      const errorMessage = error.response?.data?.error || 'Failed to upload clients. Please check the CSV format and try again.'
      toast.error(errorMessage)
    } finally {
      setBulkUploading(false)
      event.target.value = '' // Reset file input
    }
  }

  const resetForm = () => {
    setFormData({
      clientName: '',
      email: '',
      contactNumber: '',
      manager: ''
    })
    setEditingClient(null)
  }

  const filteredClients = clients.filter(client =>
    client.clientName.toLowerCase().includes(searchTerm.toLowerCase()) ||
    client.email.toLowerCase().includes(searchTerm.toLowerCase())
  )

  if (loading) {
    return (
      <div className="flex items-center justify-center h-64">
        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-primary-500"></div>
      </div>
    )
  }

  return (
    <div className="space-y-8 w-full relative z-0 p-8 min-h-full">
      {/* Background graphics */}
      <div className="absolute inset-0 bg-gradient-to-br from-blue-500/8 via-cyan-500/6 to-purple-500/8 rounded-3xl"></div>
      <div className="absolute top-0 right-0 w-96 h-96 bg-gradient-to-bl from-blue-400/15 to-transparent rounded-full blur-3xl animate-pulse"></div>
      <div className="absolute bottom-0 left-0 w-96 h-96 bg-gradient-to-tr from-cyan-400/15 to-transparent rounded-full blur-3xl animate-pulse" style={{animationDelay: '2s'}}></div>

      <motion.div
        initial={{ opacity: 0, y: 20 }}
        animate={{ opacity: 1, y: 0 }}
        className="relative"
      >
        <div className="text-center py-12">
          <div className="relative">
            <Users className="w-20 h-20 text-blue-400 mx-auto mb-6 drop-shadow-2xl" />
            <div className="absolute -top-2 -right-2 w-4 h-4 bg-blue-400/30 rounded-full animate-pulse"></div>
          </div>
          <h3 className="text-4xl font-bold text-white mb-3">Client Management</h3>
          <p className="text-gray-400 text-lg mb-8">Manage your organization clients and their access with precision</p>
        </div>

        <div className="flex justify-between items-center mb-6">
          <button
            onClick={() => navigate('/dashboard')}
            className="btn-secondary flex items-center"
          >
            ← Back to Dashboard
          </button>
          <div className="flex space-x-3">
            <button
              onClick={() => document.getElementById('bulk-upload').click()}
              disabled={bulkUploading}
              className="btn-secondary flex items-center"
            >
              <Upload className="w-4 h-4 mr-2" />
              {bulkUploading ? 'Uploading...' : 'Bulk Upload CSV'}
            </button>
            <input
              id="bulk-upload"
              type="file"
              accept=".csv"
              onChange={handleBulkUpload}
              className="hidden"
            />
            <button
              onClick={() => setShowModal(true)}
              className="btn-primary flex items-center"
            >
              <Plus className="w-4 h-4 mr-2" />
              Add New Client
            </button>
          </div>
        </div>

        {/* Search */}
        <div className="flex items-center space-x-4">
          <div className="relative flex-1 max-w-md">
            <Search className="absolute left-3 top-1/2 transform -translate-y-1/2 text-gray-400 w-4 h-4" />
            <input
              type="text"
              placeholder="Search clients..."
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
              className="input-field pl-10 w-full"
            />
          </div>
        </div>

        {/* Clients Table */}
        <div className="card">
          <div className="overflow-x-auto">
            <table className="w-full">
              <thead>
                <tr className="border-b border-dark-700">
                  <th className="text-left py-3 px-4 text-sm font-medium text-gray-300">Client Name</th>
                  <th className="text-left py-3 px-4 text-sm font-medium text-gray-300">Email</th>
                  <th className="text-left py-3 px-4 text-sm font-medium text-gray-300">Contact</th>
                  <th className="text-left py-3 px-4 text-sm font-medium text-gray-300">Manager</th>
                  <th className="text-left py-3 px-4 text-sm font-medium text-gray-300">Added Date</th>
                  <th className="text-right py-3 px-4 text-sm font-medium text-gray-300">Actions</th>
                </tr>
              </thead>
              <tbody>
                {filteredClients.map((client) => (
                  <tr key={client.id} className="border-b border-dark-700 hover:bg-dark-700/50">
                    <td className="py-3 px-4 text-sm text-white">{client.clientName}</td>
                    <td className="py-3 px-4 text-sm text-gray-300">{client.email}</td>
                    <td className="py-3 px-4 text-sm text-gray-300">{client.contactNumber || '-'}</td>
                    <td className="py-3 px-4 text-sm text-gray-300">{client.manager || '-'}</td>
                    <td className="py-3 px-4 text-sm text-gray-300">
                      {new Date(client.createdAt).toLocaleDateString()}
                    </td>
                    <td className="py-3 px-4 text-right">
                      <div className="flex items-center justify-end space-x-2">
                        <button
                          onClick={() => handleEdit(client)}
                          className="text-blue-400 hover:text-blue-300 p-1"
                        >
                          <Edit className="w-4 h-4" />
                        </button>
                        <button
                          onClick={() => handleDelete(client.id)}
                          className="text-red-400 hover:text-red-300 p-1"
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        {/* Modal */}
        {showModal && (
          <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50">
            <div className="bg-dark-800 rounded-xl p-6 w-full max-w-md mx-4">
              <h2 className="text-xl font-bold text-white mb-4">
                {editingClient ? 'Edit Client' : 'Add New Client'}
              </h2>
              <form onSubmit={handleSubmit} className="space-y-4">
                <div>
                  <label className="block text-sm font-medium text-gray-300 mb-1">Client Name</label>
                  <input
                    type="text"
                    value={formData.clientName}
                    onChange={(e) => setFormData({...formData, clientName: e.target.value})}
                    className="input-field w-full"
                    required
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-300 mb-1">Email</label>
                  <input
                    type="email"
                    value={formData.email}
                    onChange={(e) => setFormData({...formData, email: e.target.value})}
                    className="input-field w-full"
                    required
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-300 mb-1">Contact Number</label>
                  <input
                    type="text"
                    value={formData.contactNumber}
                    onChange={(e) => setFormData({...formData, contactNumber: e.target.value})}
                    className="input-field w-full"
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-300 mb-1">Manager</label>
                  <input
                    type="text"
                    value={formData.manager}
                    onChange={(e) => setFormData({...formData, manager: e.target.value})}
                    className="input-field w-full"
                  />
                </div>
                <div className="flex space-x-3 pt-4">
                  <button type="submit" className="btn-primary flex-1">
                    {editingClient ? 'Update' : 'Create'}
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      setShowModal(false)
                      resetForm()
                    }}
                    className="btn-secondary flex-1"
                  >
                    Cancel
                  </button>
                </div>
              </form>
            </div>
          </div>
        )}
      </motion.div>
    </div>
  )
}

export default Clients