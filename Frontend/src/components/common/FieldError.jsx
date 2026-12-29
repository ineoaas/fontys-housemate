import styles from './FieldError.module.css'

// Message under a field that says how to fix it; renders nothing without a message
function FieldError({ id, children }) {
  if (!children) return null

  return (
    <p id={id} role="alert" className={styles.error}>
      ! {children}
    </p>
  )
}

export default FieldError
