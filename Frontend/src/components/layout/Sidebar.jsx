import Avatar from '../common/Avatar.jsx'
import Button from '../common/Button.jsx'
import dashboardIcon from '../../assets/icons/nav-dashboard.svg'
import dashboardIconActive from '../../assets/icons/nav-dashboard-active.svg'
import choresIcon from '../../assets/icons/nav-chores.svg'
import choresIconActive from '../../assets/icons/nav-chores-active.svg'
import calendarIcon from '../../assets/icons/nav-calendar.svg'
import calendarIconActive from '../../assets/icons/nav-calendar-active.svg'
import styles from './Sidebar.module.css'

const PAGES = [
  { id: 'dashboard', label: 'Dashboard', icon: dashboardIcon, activeIcon: dashboardIconActive },
  { id: 'chores', label: 'Chores', icon: choresIcon, activeIcon: choresIconActive },
  { id: 'calendar', label: 'Calendar', icon: calendarIcon, activeIcon: calendarIconActive },
]

function Sidebar({ user, currentPage, onNavigate, onLogOut }) {
  return (
    <aside className={styles.sidebar}>
      <div className={styles.logo}>
        <span>Housemates</span>
      </div>
      <div className={styles.houseChipRow}>
        <span className={styles.houseChip}>{user.houseName}</span>
      </div>

      <nav aria-label="Main">
        <ul className={styles.nav}>
          {PAGES.map((page) => {
            const active = page.id === currentPage
            return (
              <li key={page.id}>
                <button
                  className={`${styles.navItem} ${active ? styles.active : ''}`}
                  onClick={() => onNavigate(page.id)}
                  aria-current={active ? 'page' : undefined}
                >
                  <img src={active ? page.activeIcon : page.icon} width={22} height={22} alt="" />
                  {page.label}
                </button>
              </li>
            )
          })}
        </ul>
      </nav>

      <div className={styles.spacer} />

      <div className={styles.user}>
        <Avatar name={user.name} size={40} />
        <div className={styles.userText}>
          <span className={styles.userName}>{user.name}</span>
          <span className={styles.userRole}>You</span>
        </div>
        <Button variant="secondary" size="small" className={styles.logOut} onClick={onLogOut}>
          Log out
        </Button>
      </div>
    </aside>
  )
}

export default Sidebar
