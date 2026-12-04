import { initial } from '../../../utils/initials.js'
import styles from './Avatar.module.css'

// Coloured circle with the person's first letter. color: 'you' | 2 | 3 | 4
function Avatar({ name, color = 'you', size = 32 }) {
  return (
    <span
      className={`${styles.avatar} ${styles[`size${size}`]}`}
      style={{ background: `var(--color-person-${color})` }}
      aria-hidden="true"
    >
      {initial(name)}
    </span>
  )
}

export default Avatar
