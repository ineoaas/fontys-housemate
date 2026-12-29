import Amount from '../../../components/common/Amount.jsx'
import styles from './BalanceSummary.module.css'

// cents above zero: you get money back. Below zero: you owe.
function BalanceSummary({ cents }) {
  if (cents === 0) return <Summary cents={0} words="All square" />
  if (cents > 0) return <Summary cents={cents} words="You get back" color={styles.moneyIn} />
  return <Summary cents={-cents} words="You owe" color={styles.moneyOut} />
}

function Summary({ cents, words, color = '' }) {
  return (
    <div>
      <p>
        <Amount cents={cents} className={`${styles.total} ${color}`} />
      </p>
      <p className={styles.words}>{words}</p>
    </div>
  )
}

export default BalanceSummary
