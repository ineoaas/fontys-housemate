import styles from './Button.module.css'

// Pill button from the design: "primary" is solid ink, "secondary" is white with an offset shadow
function Button({ variant = 'primary', size = 'default', type = 'button', className = '', ...props }) {
  const classes = [styles.button, styles[variant], styles[size], className].filter(Boolean).join(' ')
  return <button type={type} className={classes} {...props} />
}

export default Button
