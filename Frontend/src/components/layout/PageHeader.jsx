import styles from './PageHeader.module.css'

// Small uppercase line, the big page title, and buttons on the right
function PageHeader({ eyebrow, title, children }) {
  return (
    <header className={styles.header}>
      <div className={styles.title}>
        <p className="eyebrow">{eyebrow}</p>
        <h1>{title}</h1>
      </div>
      {children && <div className={styles.actions}>{children}</div>}
    </header>
  )
}

export default PageHeader
