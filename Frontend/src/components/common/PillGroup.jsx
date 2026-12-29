import { useId } from 'react'
import FieldError from './FieldError.jsx'
import styles from './PillGroup.module.css'

// A labelled row of PillButtons, with an optional error under it
function PillGroup({ label, error, children }) {
  const labelId = useId()
  const errorId = useId()

  return (
    <div role="group" aria-labelledby={labelId} aria-describedby={error ? errorId : undefined} className={styles.group}>
      <span id={labelId} className={styles.label}>
        {label}
      </span>
      <div className={`${styles.pills} ${error ? styles.invalid : ''}`}>{children}</div>
      <FieldError id={errorId}>{error}</FieldError>
    </div>
  )
}

export default PillGroup
