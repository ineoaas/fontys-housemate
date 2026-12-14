import Avatar from '../../../components/common/Avatar.jsx'
import { personColor } from '../../../utils/personColor.js'
import styles from './HousematesList.module.css'

// credits: optional { [housemateId]: number }; a housemate without an entry shows no credit badge
function HousematesList({ housemates, currentUserId, credits = {} }) {
  return (
    <ul className={styles.list}>
      {housemates.map((housemate, index) => (
        <li key={housemate.id} className={styles.row}>
          <Avatar name={housemate.name} color={personColor(housemate.id, currentUserId, index)} />
          <span className={styles.name}>{housemate.name}</span>
          {housemate.id === currentUserId && <span className={styles.you}>You</span>}
          {housemate.id in credits && (
            <span className={styles.credits}>
              {credits[housemate.id]} {credits[housemate.id] === 1 ? 'credit' : 'credits'}
            </span>
          )}
        </li>
      ))}
    </ul>
  )
}

export default HousematesList
