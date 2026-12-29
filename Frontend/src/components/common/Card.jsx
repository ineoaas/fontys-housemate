import styles from './Card.module.css'

// Rounded, ink-bordered panel. "hero" is the yellow card with the big offset shadow.
function Card({ as: Element = 'section', variant = 'white', className = '', ...props }) {
  const classes = [styles.card, styles[variant], className].filter(Boolean).join(' ')
  return <Element className={classes} {...props} />
}

export default Card
