import { useState } from 'react'
import Button from '../components/common/Button.jsx'
import Card from '../components/common/Card.jsx'
import PageHeader from '../components/layout/PageHeader.jsx'
import ChoreHistoryFilters from '../features/chores/components/ChoreHistoryFilters.jsx'
import ChoreHistoryList from '../features/chores/components/ChoreHistoryList.jsx'
import ChoreTable from '../features/chores/components/ChoreTable.jsx'
import CreateChoreForm from '../features/chores/components/CreateChoreForm.jsx'
import { useChoreHistory } from '../features/chores/hooks/useChoreHistory.js'
import { useChoreActions } from '../features/chores/hooks/useChoreActions.js'
import { useChoreUpdates } from '../features/chores/hooks/useChoreUpdates.js'
import { useChores } from '../features/chores/hooks/useChores.js'
import { useHousemates } from '../features/housemates/hooks/useHousemates.js'
import { isoWeek } from '../utils/formatDate.js'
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
  // '' means no filter. Shares reloadKey, so a chore marked done shows up in the history straight away.
  const [historyFilters, setHistoryFilters] = useState({ doneById: '', choreId: '' })
  const { completions, error: historyError } = useChoreHistory(user.houseId, historyFilters, reloadKey)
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

      <Card className={styles.historyCard} aria-labelledby="chore-history-title">
        <h2 id="chore-history-title" className={styles.historyTitle}>
          History
        </h2>
        <ChoreHistoryFilters
          housemates={housemates}
          chores={chores}
          filters={historyFilters}
          onChange={setHistoryFilters}
        />
        {historyError && <p className="error">{historyError}</p>}
        {!historyError && completions && (
          <ChoreHistoryList
            completions={completions}
            housemates={housemates}
            currentUserId={user.id}
            filtered={Boolean(historyFilters.doneById || historyFilters.choreId)}
          />
        )}
      </Card>
    </>
  )
}

export default ChoresPage
