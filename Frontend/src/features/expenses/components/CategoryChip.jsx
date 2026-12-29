import { CATEGORIES } from '../categories.js'
import styles from './CategoryChip.module.css'

function CategoryChip({ category }) {
  const { label, color } = CATEGORIES.find(({ id }) => id === category)
  return (
    <span className={styles.chip} style={{ background: `var(${color})` }}>
      {label}
    </span>
  )
}

export default CategoryChip
