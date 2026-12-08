import { useState } from 'react'
import Button from '../../components/common/Button'
import Card from '../../components/common/Card'
import PageHeader from '../../components/layout/PageHeader'
import HousematesList from '../../features/housemates/components/HousematesList.jsx'
import { useCredits } from '../../features/housemates/hooks/useCredits.js'
import { useHousemates } from '../../features/housemates/hooks/useHousemates.js'
import { formatLongDate } from '../../utils/formatDate.js'
import styles from './DashboardPage.module.css'

function DashboardPage({ user, onAddChore }) {
  const { housemates, error } = useHousemates(user.houseId)
  // One credit per chore done this month; a missed chore earns none
  const { credits, error: creditsError } = useCredits(user.houseId)
  // Read the date once when the page opens, not on every render
  const [today] = useState(() => new Date())

  return (
    <>
      <PageHeader eyebrow={formatLongDate(today)} title={`Welcome, ${user.name}`}>
        <Button variant="secondary" onClick={onAddChore}>
          Add chore
        </Button>
      </PageHeader>

      <div className={styles.summary}>
        <Card variant="hero" className={styles.summaryCard}>
          <p className="eyebrow">Your house</p>
          <p className={styles.houseName}>{user.houseName}</p>
        </Card>
        <Card className={styles.summaryCard}>
          <p className="eyebrow">Join code</p>
          <p className={styles.code}>{user.joinCode}</p>
          <p className={styles.hint}>Share this with your housemates</p>
        </Card>
        <Card variant="sand" className={styles.summaryCard}>
          <p className="eyebrow">Housemates</p>
          <p className={styles.count}>{housemates.length}</p>
          <p className={styles.hint}>{housemates.length === 1 ? 'Just you so far' : 'Living in this house'}</p>
        </Card>
      </div>

      <Card className={styles.housemates}>
        <h2>Housemates</h2>
        <p className={styles.hint}>Credits for chores done this month. They reset on the 1st.</p>
        {error && <p className="error">{error}</p>}
        {creditsError && <p className="error">{creditsError}</p>}
        <HousematesList housemates={housemates} currentUserId={user.id} credits={credits} />
      </Card>
    </>
  )
}

export default DashboardPage
