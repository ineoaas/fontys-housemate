import styles from './FormField.module.css'

// Label above a rounded input. The <label> wraps the input, so getByLabelText(label) finds it.
function FormField({ label, ...inputProps }) {
  return (
    <label className={styles.field}>
      <span className={styles.label}>{label}</span>
      <input className={styles.input} {...inputProps} />
    </label>
  )
}

export default FormField
