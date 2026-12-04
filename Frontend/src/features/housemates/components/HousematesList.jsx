import Avatar from '../../../components/common/Avatar'
import { personColor } from '../../../utils/personColor.js'
import styles from './HousematesList.module.css'

function HousematesList({ housemates, currentUserId }) {
  return (
    <ul className={styles.list}>
      {housemates.map((housemate, index) => (
        <li key={housemate.id} className={styles.row}>
          <Avatar name={housemate.name} color={personColor(housemate.id, currentUserId, index)} />
          <span className={styles.name}>{housemate.name}</span>
          {housemate.id === currentUserId && <span className={styles.you}>You</span>}
        </li>
      ))}
    </ul>
  )
}

export default HousematesList
