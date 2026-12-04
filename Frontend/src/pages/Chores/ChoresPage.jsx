import { useState } from 'react'
import Button from '../../components/common/Button'
import Card from '../../components/common/Card'
import PageHeader from '../../components/layout/PageHeader'
import ChoreTable from '../../features/chores/components/ChoreTable.jsx'
import CreateChoreForm from '../../features/chores/components/CreateChoreForm.jsx'
import { useChores } from '../../features/chores/hooks/useChores.js'
import { useHousemates } from '../../features/housemates/hooks/useHousemates.js'
import { isoWeek } from '../../utils/formatDate.js'
import styles from './ChoresPage.module.css'

function ChoresPage({ user, initialFormOpen = false }) {
  const [formOpen, setFormOpen] = useState(initialFormOpen)
  // Bumping this makes useChores fetch again, so a new chore shows up in the table
  const [reloadKey, setReloadKey] = useState(0)
  const { chores, error } = useChores(user.houseId, reloadKey)
  const { housemates } = useHousemates(user.houseId)
  // Read the date once when the page opens, not on every render
  const [today] = useState(() => new Date())

  function handleCreated() {
    setReloadKey((key) => key + 1)
    setFormOpen(false)
  }

  return (
    <>
      <PageHeader eyebrow={`Week ${isoWeek(today)}`} title="Chores">
        <Button onClick={() => setFormOpen((open) => !open)} aria-expanded={formOpen}>
          Add chore
        </Button>
      </PageHeader>

      {formOpen && <CreateChoreForm user={user} onSuccess={handleCreated} onCancel={() => setFormOpen(false)} />}

      <Card className={styles.tableCard}>
        {error && <p className="error">{error}</p>}
        <ChoreTable chores={chores} housemates={housemates} currentUserId={user.id} />
      </Card>
    </>
  )
}

export default ChoresPage
