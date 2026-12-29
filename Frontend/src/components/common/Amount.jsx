import { formatCents } from '../../utils/money.js'
import styles from './Amount.module.css'

// An amount in euros, always in the monospace font
function Amount({ cents, className = '' }) {
  return <span className={`${styles.amount} ${className}`}>{formatCents(cents)}</span>
}

export default Amount
