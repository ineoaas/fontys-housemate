import Amount from '../../../components/common/Amount.jsx'
import { displayName } from '../../../utils/displayName.js'
import { splitEvenly, unevenSplitNote } from '../splitEvenly.js'
import { splitLabel } from '../splitLabel.js'
import styles from './SplitPreview.module.css'

// The bottom of the receipt: who pays what. amountCents is null until a valid amount is typed.
function SplitPreview({ amountCents, participants, currentUserId }) {
  if (participants.length === 0) return null

  if (amountCents === null) {
    return (
      <div className={styles.preview}>
        <p className={styles.note}>Type an amount to see who pays what.</p>
      </div>
    )
  }

  const shares = splitEvenly(amountCents, participants)
  const note = unevenSplitNote(shares, currentUserId)

  return (
    <div className={styles.preview} role="group" aria-label="Split preview">
      <p className={styles.heading}>Split {splitLabel(shares.length)}</p>
      <ul className={styles.lines}>
        {shares.map(({ person, amountCents: share }) => (
          <li key={person.id} className={styles.line}>
            <span>{displayName(person, currentUserId)}</span>
            <Amount cents={share} />
          </li>
        ))}
      </ul>
      {note && (
        <p className={styles.note}>
          {note.who} <Amount cents={note.amountCents} />
          {note.each && ' each'} so it adds up to <Amount cents={amountCents} />.
        </p>
      )}
      <p className={`${styles.line} ${styles.total}`}>
        <span>Total</span>
        <Amount cents={amountCents} className={styles.totalAmount} />
      </p>
    </div>
  )
}

export default SplitPreview
