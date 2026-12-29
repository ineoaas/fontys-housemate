import Amount from '../../../components/common/Amount.jsx'
import { displayName } from '../../../utils/displayName.js'
import { splitEvenly, unevenSplitNote } from '../splitEvenly.js'
import styles from './SplitPreview.module.css'

// One line per participant with their even share, and a note when a cent is left over
function EvenSplitLines({ amountCents, participants, currentUserId }) {
  const shares = splitEvenly(amountCents, participants)
  const note = unevenSplitNote(shares, currentUserId)

  return (
    <>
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
    </>
  )
}

export default EvenSplitLines
