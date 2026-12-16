import styles from './EmptyState.module.css'

// Dashed card for a list with nothing in it yet: what is empty, and one sentence on what goes here
function EmptyState({ title, children }) {
  return (
    <div className={styles.empty}>
      <p className={styles.title}>{title}</p>
      {children && <p className={styles.text}>{children}</p>}
    </div>
  )
}

export default EmptyState
