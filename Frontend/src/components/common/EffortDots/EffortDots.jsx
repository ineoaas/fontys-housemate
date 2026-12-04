import effort1 from '../../../assets/icons/effort-1.svg'
import effort2 from '../../../assets/icons/effort-2.svg'
import effort3 from '../../../assets/icons/effort-3.svg'
import styles from './EffortDots.module.css'

const IMAGES = { 1: effort1, 2: effort2, 3: effort3 }

// Three dots, filled up to the chore's effort (1-3)
function EffortDots({ effort }) {
  return <img className={styles.dots} src={IMAGES[effort]} width={38} height={10} alt={`Effort ${effort} of 3`} />
}

export default EffortDots
