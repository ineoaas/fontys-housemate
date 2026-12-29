import { useState } from 'react'
import Button from '../../../components/common/Button.jsx'
import Card from '../../../components/common/Card.jsx'
import FormField from '../../../components/common/FormField.jsx'
import styles from '../../house/components/HouseForm.module.css'
import { login } from '../services/authService.js'

function LoginForm({ onSuccess }) {
  const [error, setError] = useState('')

  async function handleSubmit(event) {
    event.preventDefault() // stop the browser from reloading the page

    const form = new FormData(event.target)
    const email = form.get('email')
    const joinCode = form.get('joinCode')

    try {
      const user = await login(email, joinCode)
      onSuccess(user)
    } catch (e) {
      setError(e.message)
    }
  }

  return (
    <Card as="form" variant="sand" className={styles.form} onSubmit={handleSubmit}>
      <h2>Log back in</h2>
      <p className={styles.intro}>Already live in a house? Use your email and your house's join code.</p>

      <FormField label="Email" name="email" type="email" maxLength={100} required />
      <FormField label="Join code" name="joinCode" placeholder="e.g. K7QX2M" maxLength={20} required />

      {error && <p className="error">{error}</p>}

      <Button type="submit" className={styles.submit}>
        Log in
      </Button>
    </Card>
  )
}

export default LoginForm
