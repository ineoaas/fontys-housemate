import styles from './PageHeader.module.css'

// Small uppercase line, the big page title, an optional sentence, and buttons on the right
function PageHeader({ eyebrow, title, description, children }) {
  return (
    <header className={styles.header}>
      <div className={styles.title}>
        <p className="eyebrow">{eyebrow}</p>
        <h1>{title}</h1>
        {description && <p className={styles.description}>{description}</p>}
      </div>
      {children && <div className={styles.actions}>{children}</div>}
    </header>
  )
}

export default PageHeader
