import Sidebar from './Sidebar.jsx'
import styles from './AppLayout.module.css'

// Sidebar on the left, the current page on the right
function AppLayout({ user, currentPage, onNavigate, onLogOut, children }) {
  return (
    <div className={styles.layout}>
      <Sidebar user={user} currentPage={currentPage} onNavigate={onNavigate} onLogOut={onLogOut} />
      <main className={styles.content}>{children}</main>
    </div>
  )
}

export default AppLayout
