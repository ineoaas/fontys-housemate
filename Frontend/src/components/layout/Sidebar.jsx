import Avatar from '../common/Avatar.jsx'
import Button from '../common/Button.jsx'
import dashboardIcon from '../../assets/icons/nav-dashboard.svg'
import dashboardIconActive from '../../assets/icons/nav-dashboard-active.svg'
import choresIcon from '../../assets/icons/nav-chores.svg'
import choresIconActive from '../../assets/icons/nav-chores-active.svg'
import calendarIcon from '../../assets/icons/nav-calendar.svg'
import calendarIconActive from '../../assets/icons/nav-calendar-active.svg'
import expensesIcon from '../../assets/icons/nav-expenses.svg'
import expensesIconActive from '../../assets/icons/nav-expenses-active.svg'
import balancesIcon from '../../assets/icons/nav-balances.svg'
import balancesIconActive from '../../assets/icons/nav-balances-active.svg'
import styles from './Sidebar.module.css'

const PAGES = [
  { id: 'dashboard', label: 'Dashboard', icon: dashboardIcon, activeIcon: dashboardIconActive },
  { id: 'chores', label: 'Chores', icon: choresIcon, activeIcon: choresIconActive },
  { id: 'calendar', label: 'Calendar', icon: calendarIcon, activeIcon: calendarIconActive },
]

const MONEY_PAGES = [
  { id: 'expenses', label: 'Expenses', icon: expensesIcon, activeIcon: expensesIconActive },
  { id: 'balances', label: 'Balances', icon: balancesIcon, activeIcon: balancesIconActive },
]

function NavList({ pages, currentPage, onNavigate, labelledBy }) {
  return (
    <ul className={styles.nav} aria-labelledby={labelledBy}>
      {pages.map((page) => {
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
  )
}

function Sidebar({ user, currentPage, onNavigate, onLogOut }) {
  return (
    <aside className={styles.sidebar}>
      <div className={styles.logo}>
        <span>Housemates</span>
      </div>
      <div className={styles.houseChipRow}>
        <span className={styles.houseChip}>{user.houseName}</span>
      </div>

      <nav aria-label="Main" className={styles.navGroups}>
        <NavList pages={PAGES} currentPage={currentPage} onNavigate={onNavigate} />
        <p id="nav-money" className={`eyebrow ${styles.navGroup}`}>
          Money
        </p>
        <NavList pages={MONEY_PAGES} currentPage={currentPage} onNavigate={onNavigate} labelledBy="nav-money" />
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
