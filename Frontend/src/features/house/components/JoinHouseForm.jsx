import { useState } from 'react'
import Button from '../../../components/common/Button.jsx'
import Card from '../../../components/common/Card.jsx'
import FormField from '../../../components/common/FormField.jsx'
import { joinHouse } from '../services/houseService.js'
import styles from './HouseForm.module.css'

function JoinHouseForm({ onSuccess }) {
  const [error, setError] = useState('')

  async function handleSubmit(event) {
    event.preventDefault() // stop the browser from reloading the page

    const form = new FormData(event.target)
    const joinCode = form.get('joinCode')
    const name = form.get('name')
    const email = form.get('email')

    try {
      const user = await joinHouse(joinCode, name, email)
      onSuccess(user)
    } catch (e) {
      setError(e.message)
    }
  }

  return (
    <Card as="form" className={styles.form} onSubmit={handleSubmit}>
      <h2>Join a house</h2>
      <p className={styles.intro}>Got a join code from a housemate? Enter it here.</p>

      <FormField label="Join code" name="joinCode" placeholder="e.g. K7QX2M" maxLength={20} required />
      <FormField label="Your name" name="name" maxLength={50} required />
      <FormField label="Email" name="email" type="email" maxLength={100} required />

      {error && <p className="error">{error}</p>}

      <Button type="submit" className={styles.submit}>
        Join house
      </Button>
    </Card>
  )
}

export default JoinHouseForm
