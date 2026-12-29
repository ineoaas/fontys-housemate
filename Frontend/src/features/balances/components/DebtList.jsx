import Amount from '../../../components/common/Amount.jsx'
import Avatar from '../../../components/common/Avatar.jsx'
import { housemateColor } from '../../../utils/personColor.js'
import styles from './DebtList.module.css'

function sentence(person, cents) {
  if (cents > 0) return `${person.name} owes you`
  if (cents < 0) return `You owe ${person.name}`
  return `You and ${person.name} are square`
}

// rows: [{ person, cents }] from myBalances
function DebtList({ rows, housemates, user }) {
  const avatarOf = (person) => <Avatar name={person.name} color={housemateColor(person, housemates, user.id)} />

  return (
    <ul>
      {rows.map(({ person, cents }) => (
        <li key={person.id} className={styles.row}>
          {/* The arrow points at who gets the money; the sentence says the same in words */}
          <span className={styles.people} aria-hidden="true">
            {avatarOf(cents > 0 ? person : user)}
            <span>{cents === 0 ? '=' : '→'}</span>
            {avatarOf(cents > 0 ? user : person)}
          </span>
          <span className={styles.sentence}>{sentence(person, cents)}</span>{' '}
          <Amount cents={Math.abs(cents)} className={styles.amount} />
        </li>
      ))}
    </ul>
  )
}

export default DebtList
