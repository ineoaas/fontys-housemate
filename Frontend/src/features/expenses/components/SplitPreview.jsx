import Amount from '../../../components/common/Amount.jsx'
import { splitLabel } from '../splitLabel.js'
import styles from './SplitPreview.module.css'

// The bottom of the receipt: who pays what (children) and the total.
// amountCents is null until a valid amount is typed.
function SplitPreview({ amountCents, peopleCount, children }) {
  if (peopleCount === 0) return null

  if (amountCents === null) {
    return (
      <div className={styles.preview}>
        <p className={styles.note}>Type an amount to see who pays what.</p>
      </div>
    )
  }

  return (
    <div className={styles.preview} role="group" aria-label="Split preview">
      <p className={styles.heading}>Split {splitLabel(peopleCount)}</p>
      {children}
      <p className={`${styles.line} ${styles.total}`}>
        <span>Total</span>
        <Amount cents={amountCents} className={styles.totalAmount} />
      </p>
    </div>
  )
}

export default SplitPreview
