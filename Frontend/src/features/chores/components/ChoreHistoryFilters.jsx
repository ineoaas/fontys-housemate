import styles from './ChoreHistoryFilters.module.css'

// Chore names are stored in lower case; the table capitalises them with CSS, which <option> doesn't support
function capitalise(name) {
  return name.charAt(0).toUpperCase() + name.slice(1)
}

// filters: { doneById, choreId }, '' means all. housemates includes people who moved out, so their history stays findable.
function ChoreHistoryFilters({ housemates, chores, filters, onChange }) {
  return (
    <div className={styles.filters}>
      <label className={styles.field}>
        <span className={styles.label}>Done by</span>
        <select
          className={styles.select}
          value={filters.doneById}
          onChange={(event) => onChange({ ...filters, doneById: event.target.value })}
        >
          <option value="">All housemates</option>
          {housemates.map((housemate) => (
            <option key={housemate.id} value={housemate.id}>
              {housemate.name}
            </option>
          ))}
        </select>
      </label>
      <label className={styles.field}>
        <span className={styles.label}>Chore</span>
        <select
          className={styles.select}
          value={filters.choreId}
          onChange={(event) => onChange({ ...filters, choreId: event.target.value })}
        >
          <option value="">All chores</option>
          {chores.map((chore) => (
            <option key={chore.id} value={chore.id}>
              {capitalise(chore.name)}
            </option>
          ))}
        </select>
      </label>
    </div>
  )
}

export default ChoreHistoryFilters
