import { useId } from 'react'
import FieldError from './FieldError.jsx'
import styles from './FormField.module.css'

// Label above a rounded input. The <label> wraps the input, so getByLabelText(label) finds it.
// prefix: optional sign inside the field, like "€". error: optional message under the field.
function FormField({ label, prefix, error, className = '', ...inputProps }) {
  const errorId = useId()

  return (
    <div className={styles.field}>
      <label className={styles.field}>
        <span className={styles.label}>{label}</span>
        {/* Drawn by CSS, so the sign is not part of the label text */}
        <span className={styles.control} data-prefix={prefix}>
          <input
            className={[styles.input, prefix && styles.withPrefix, error && styles.invalid, className].filter(Boolean).join(' ')}
            aria-invalid={error ? true : undefined}
            aria-describedby={error ? errorId : undefined}
            {...inputProps}
          />
        </span>
      </label>
      <FieldError id={errorId}>{error}</FieldError>
    </div>
  )
}

export default FormField
