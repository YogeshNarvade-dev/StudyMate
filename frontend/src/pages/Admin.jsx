import { useEffect, useState } from 'react'
import { api } from '../api.js'

const roleNames = { STUDENT: 'Student', ADMIN: 'Admin' }

export default function Admin({ isAdmin, currentUserId, refreshKey, onRoleUpdated }) {
  const [stats, setStats] = useState({ totalUsers: 0, totalResources: 0 })
  const [users, setUsers] = useState([])
  const [reports, setReports] = useState([])
  const [auditLogs, setAuditLogs] = useState([])
  const [managedResources, setManagedResources] = useState([])
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  useEffect(() => {
    const load = async () => {
      try {
        const resourcesResponse = await api.get('/moderation/resources')
        setManagedResources(resourcesResponse.data)
        const reportsResponse = await api.get('/moderation/reports')
        setReports(reportsResponse.data)
        if (isAdmin) {
          const [statsResponse, usersResponse, auditResponse] = await Promise.all([
            api.get('/admin/stats'), api.get('/admin/users'), api.get('/admin/audit-log'),
          ])
          setStats(statsResponse.data)
          setUsers(usersResponse.data)
          setAuditLogs(auditResponse.data)
        }
        setError('')
      } catch (err) {
        setError(err.response?.data?.message || 'Could not load management data.')
      }
    }
    load()
  }, [refreshKey, isAdmin])

  const changeRole = async (user, role) => {
    setError('')
    setNotice('')
    try {
      const { data } = await api.patch(`/admin/users/${user.id}/role`, { role })
      setUsers((current) => current.map((item) => item.id === data.id ? { ...item, role: data.role } : item))
      setNotice(`${user.name} is now ${roleNames[role]}.`)
      onRoleUpdated()
    } catch (err) {
      setError(err.response?.data?.message || 'Could not update user role.')
    }
  }

  const reviewReport = async (report, action) => {
    setError('')
    try {
      await api.patch(`/moderation/reports/${report.id}/${action}`)
      setNotice(action === 'hide' ? `“${report.resourceTitle}” was hidden.` : 'Report dismissed.')
      onRoleUpdated()
    } catch (err) {
      setError(err.response?.data?.message || 'Could not review this report.')
    }
  }

  const setResourceVisibility = async (resource) => {
    setError('')
    const action = resource.hidden ? 'restore' : 'hide'
    try {
      await api.patch(`/moderation/resources/${resource.id}/${action}`)
      setNotice(resource.hidden ? `“${resource.title}” is visible again.` : `“${resource.title}” was hidden.`)
      onRoleUpdated()
    } catch (err) {
      setError(err.response?.data?.message || 'Could not update resource visibility.')
    }
  }

  return <section className="management-view">
    <p className="eyebrow">PLATFORM MANAGEMENT</p>
    <h1>Management</h1>
    <p>Review reports, manage resources and requests, and manage site users.</p>
    {error && <div className="alert alert-error" role="alert">{error}</div>}
    {notice && <div className="notice" role="status">{notice}</div>}
    {isAdmin && <div className="management-stats">
      <article className="management-stat"><span>Total users</span><strong>{stats.totalUsers}</strong></article>
      <article className="management-stat"><span>Total resources</span><strong>{stats.totalResources}</strong></article>
    </div>}
    <div className="management-table-wrap">
      <h2>Resource reports</h2>
      {reports.length ? <div className="moderation-list">{reports.map((report) => <article className="moderation-item" key={report.id}>
        <div><b>{report.resourceTitle}</b><p>{report.reason}</p><small>Reported {new Date(report.createdAt).toLocaleDateString()}</small></div>
        <div className="moderation-actions"><button className="button button-outline button-small" onClick={() => reviewReport(report, 'dismiss')}>Dismiss</button><button className="button button-dark button-small" onClick={() => reviewReport(report, 'hide')}>Hide resource</button></div>
      </article>)}</div> : <p className="management-note">No open resource reports.</p>}
    </div>
    <div className="management-table-wrap">
      <h2>Content moderation</h2>
      {managedResources.length ? <div className="moderation-list">{managedResources.map((resource) => <article className="moderation-item" key={resource.id}>
        <div><b>{resource.title}</b><small>{resource.course} · {resource.subject} · shared by {resource.uploadedByName}{resource.hidden ? ' · Hidden' : ''}</small></div>
        <button className="button button-outline button-small" onClick={() => setResourceVisibility(resource)}>{resource.hidden ? 'Restore' : 'Hide'}</button>
      </article>)}</div> : <p className="management-note">No resources to moderate.</p>}
    </div>
    {isAdmin && <div className="management-table-wrap">
      <h2>Recent admin actions</h2>
      {auditLogs.length ? <div className="moderation-list">{auditLogs.slice(0, 25).map((entry) => <article className="moderation-item" key={entry.id}>
        <div><b>{entry.action.replaceAll('_', ' ')}</b><small>{entry.actorEmail} · {entry.actorRole} · {new Date(entry.createdAt).toLocaleString()}</small><p>{entry.description}</p></div>
      </article>)}</div> : <p className="management-note">No recorded management actions yet.</p>}
    </div>}
    {isAdmin && <div className="management-table-wrap">
      <h2>Registered users</h2>
      <table className="management-table">
        <thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Joined</th></tr></thead>
        <tbody>{users.map((user) => <tr key={user.id}>
          <td><span className="user-name-role"><span>{user.name}</span><span className={`role-tag role-${user.role.toLowerCase()}`}>{roleNames[user.role]}</span></span></td><td>{user.email}</td>
          <td>{isAdmin ? <select aria-label={`Role for ${user.name}`} value={user.role} disabled={user.id === currentUserId} title={user.id === currentUserId ? 'You cannot change your own role' : undefined} onChange={(event) => changeRole(user, event.target.value)}>
            {Object.entries(roleNames).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </select> : roleNames[user.role]}</td>
          <td>{new Date(user.createdAt).toLocaleDateString()}</td>
        </tr>)}</tbody>
      </table>
    </div>}
  </section>
}
