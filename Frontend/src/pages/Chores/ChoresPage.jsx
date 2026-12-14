import { useState } from 'react'
import Button from '../../components/common/Button'
import Card from '../../components/common/Card'
import PageHeader from '../../components/layout/PageHeader'
import ChoreTable from '../../features/chores/components/ChoreTable.jsx'
import CreateChoreForm from '../../features/chores/components/CreateChoreForm.jsx'
import { useChoreActions } from '../../features/chores/hooks/useChoreActions.js'
import { useChoreUpdates } from '../../features/chores/hooks/useChoreUpdates.js'
import { useChores } from '../../features/chores/hooks/useChores.js'
import { useHousemates } from '../../features/housemates/hooks/useHousemates.js'
import { isoWeek } from '../../utils/formatDate.js'
import styles from './ChoresPage.module.css'

function ChoresPage({ user, initialFormOpen = false }) {
  const [formOpen, setFormOpen] = useState(initialFormOpen)
  // Bumping this makes useChores fetch again, so a new chore or a change of turn shows up in the table
  const [reloadKey, setReloadKey] = useState(0)
  const reload = () => setReloadKey((key) => key + 1)
  const { chores, error } = useChores(user.houseId, reloadKey)
  const { markDone, swap, busyChoreId, error: actionError } = useChoreActions(user, reload)
  // Reload when a housemate changes a chore
  useChoreUpdates(user.houseId, reload)
  const { housemates } = useHousemates(user.houseId)
  // Read the date once when the page opens, not on every render
  const [today] = useState(() => new Date())

  function handleCreated() {
    reload()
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
        {actionError && <p className="error">{actionError}</p>}
        <ChoreTable
          chores={chores}
          housemates={housemates}
          currentUserId={user.id}
          onMarkDone={markDone}
          onSwap={swap}
          busyChoreId={busyChoreId}
        />
      </Card>
    </>
  )
}

export default ChoresPage
