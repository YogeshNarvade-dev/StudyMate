import { useEffect, useState } from 'react'
import { api } from '../api.js'

const roleNames = { STUDENT: 'Student', ADMIN: 'Admin' }

export default function Admin({ isAdmin, currentUserId, refreshKey, onRoleUpdated }) {
  const [stats, setStats] = useState({ totalUsers: 0, totalResources: 0 })
  const [users, setUsers] = useState([])
  const [reports, setReports] = useState([])
  const [auditLogs, setAuditLogs] = useState([])
  const [managedResources, setManagedResources] = useState([])
  const [resourceQuery, setResourceQuery] = useState('')
  const [resourceCategory, setResourceCategory] = useState('')
  const [resourceSort, setResourceSort] = useState('category')
  const [resourcePage, setResourcePage] = useState(1)
  const [resourcesPerPage, setResourcesPerPage] = useState(10)
  const [userQuery, setUserQuery] = useState('')
  const [actionsLimit, setActionsLimit] = useState(10)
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

  const categoryCounts = managedResources.reduce((counts, resource) => {
    const category = resource.category?.trim() || 'Uncategorized'
    counts[category] = (counts[category] || 0) + 1
    return counts
  }, {})
  const visibleResources = managedResources
    .filter((resource) => {
      const query = resourceQuery.trim().toLocaleLowerCase()
      const matchesQuery = !query || [resource.title, resource.course, resource.semester, resource.subject, resource.category, resource.uploadedByName]
        .some((value) => value?.toLocaleLowerCase().includes(query))
      const category = resource.category?.trim() || 'Uncategorized'
      return matchesQuery && (!resourceCategory || category === resourceCategory)
    })
    .sort((a, b) => {
      const fields = { category: 'category', title: 'title', course: 'course', semester: 'semester', subject: 'subject' }
      const field = fields[resourceSort]
      if (field) return (a[field] || '').localeCompare(b[field] || '', undefined, { numeric: true, sensitivity: 'base' })
      if (resourceSort === 'newest') return new Date(b.uploadedAt) - new Date(a.uploadedAt)
      return Number(a.hidden) - Number(b.hidden)
    })
  const pageCount = Math.max(1, Math.ceil(visibleResources.length / resourcesPerPage))
  const pagedResources = visibleResources.slice((resourcePage - 1) * resourcesPerPage, resourcePage * resourcesPerPage)
  const visibleUsers = users.filter((user) => [user.name, user.email, roleNames[user.role]]
    .some((value) => value?.toLocaleLowerCase().includes(userQuery.trim().toLocaleLowerCase())))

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
      <div className="management-toolbar">
        <input aria-label="Search moderated resources" placeholder="Search title, course, subject, or uploader" value={resourceQuery} onChange={(event) => { setResourceQuery(event.target.value); setResourcePage(1) }} />
        <select aria-label="Filter by category" value={resourceCategory} onChange={(event) => { setResourceCategory(event.target.value); setResourcePage(1) }}>
          <option value="">All categories ({managedResources.length})</option>
          {Object.entries(categoryCounts).sort(([a], [b]) => a.localeCompare(b)).map(([category, count]) => <option key={category} value={category}>{category} ({count})</option>)}
        </select>
        <select aria-label="Sort moderated resources" value={resourceSort} onChange={(event) => setResourceSort(event.target.value)}>
          <option value="category">Sort: Category</option><option value="title">Sort: Title</option><option value="course">Sort: Course</option><option value="semester">Sort: Semester</option><option value="subject">Sort: Subject</option><option value="newest">Sort: Newest</option><option value="visibility">Sort: Visibility</option>
        </select>
        <label className="compact-select">Per page <select value={resourcesPerPage} onChange={(event) => { setResourcesPerPage(Number(event.target.value)); setResourcePage(1) }}><option value="10">10</option><option value="25">25</option><option value="50">50</option></select></label>
      </div>
      <p className="management-note">{visibleResources.length} resource{visibleResources.length === 1 ? '' : 's'} found · {Object.keys(categoryCounts).length} categories</p>
      {pagedResources.length ? <div className="moderation-list">{pagedResources.map((resource) => <article className="moderation-item" key={resource.id}>
        <div><b>{resource.title}</b><small>{resource.category || 'Uncategorized'} · {resource.course} · {resource.semester} · {resource.subject} · shared by {resource.uploadedByName}{resource.hidden ? ' · Hidden' : ''}</small></div>
        <button className="button button-outline button-small" onClick={() => setResourceVisibility(resource)}>{resource.hidden ? 'Restore' : 'Hide'}</button>
      </article>)}</div> : <p className="management-note">No matching resources.</p>}
      {visibleResources.length > resourcesPerPage && <div className="management-pagination"><span>Showing {(resourcePage - 1) * resourcesPerPage + 1}–{Math.min(resourcePage * resourcesPerPage, visibleResources.length)} of {visibleResources.length}</span><div><button className="button button-outline button-small" disabled={resourcePage === 1} onClick={() => setResourcePage((page) => page - 1)}>Previous</button><span>Page {resourcePage} of {pageCount}</span><button className="button button-outline button-small" disabled={resourcePage >= pageCount} onClick={() => setResourcePage((page) => page + 1)}>Next</button></div></div>}
    </div>
    {isAdmin && <div className="management-table-wrap">
      <div className="management-section-heading"><h2>Recent admin actions</h2><label className="compact-select">Show <select value={actionsLimit} onChange={(event) => setActionsLimit(Number(event.target.value))}><option value="5">5</option><option value="10">10</option><option value="25">25</option><option value="50">50</option></select></label></div>
      {auditLogs.length ? <div className="moderation-list">{auditLogs.slice(0, actionsLimit).map((entry) => <article className="moderation-item" key={entry.id}>
        <div><b>{entry.action.replaceAll('_', ' ')}</b><small>{entry.actorEmail} · {entry.actorRole} · {new Date(entry.createdAt).toLocaleString()}</small><p>{entry.description}</p></div>
      </article>)}</div> : <p className="management-note">No recorded management actions yet.</p>}
    </div>}
    {isAdmin && <div className="management-table-wrap">
      <h2>Registered users</h2>
      <div className="management-toolbar"><input aria-label="Search registered users" placeholder="Search by name, email, or role" value={userQuery} onChange={(event) => setUserQuery(event.target.value)} /><span className="management-note">{visibleUsers.length} of {users.length} users</span></div>
      <table className="management-table">
        <thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Joined</th></tr></thead>
        <tbody>{visibleUsers.map((user) => <tr key={user.id}>
          <td><span className="user-name-role"><span>{user.name}</span><span className={`role-tag role-${user.role.toLowerCase()}`}>{roleNames[user.role]}</span></span></td><td>{user.email}</td>
          <td>{isAdmin ? <select aria-label={`Role for ${user.name}`} value={user.role} disabled={user.id === currentUserId} title={user.id === currentUserId ? 'You cannot change your own role' : undefined} onChange={(event) => changeRole(user, event.target.value)}>
            {Object.entries(roleNames).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </select> : roleNames[user.role]}</td>
          <td>{new Date(user.createdAt).toLocaleDateString()}</td>
        </tr>)}</tbody>
      </table>
      {!visibleUsers.length && <p className="management-note">No users match that search.</p>}
    </div>}
  </section>
}
