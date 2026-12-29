import styles from './PillButton.module.css'

// Toggle pill: a selected one is filled with its colour (a CSS variable name) and shows a check mark
function PillButton({ selected, color = '--color-person-you', children, ...props }) {
  return (
    <button
      type="button"
      className={styles.pill}
      style={selected ? { background: `var(${color})` } : undefined}
      aria-pressed={selected}
      {...props}
    >
      {children}
      {selected && <span aria-hidden="true">✓</span>}
    </button>
  )
}

export default PillButton
