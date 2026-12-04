import CreateHouseForm from '../../features/house/components/CreateHouseForm.jsx'
import JoinHouseForm from '../../features/house/components/JoinHouseForm.jsx'
import LoginForm from '../../features/auth/components/LoginForm.jsx'
import styles from './HomePage.module.css'

function HomePage({ onSuccess }) {
  return (
    <main className={styles.page}>
      <header className={styles.header}>
        <div className={styles.logo}>
          <span>Housemates</span>
        </div>
        <h1>Housemate Solution</h1>
        <p className={styles.tagline}>Shared chores for a steady house.</p>
      </header>
      <div className={styles.forms}>
        <CreateHouseForm onSuccess={onSuccess} />
        <JoinHouseForm onSuccess={onSuccess} />
        <LoginForm onSuccess={onSuccess} />
      </div>
    </main>
  )
}

export default HomePage
