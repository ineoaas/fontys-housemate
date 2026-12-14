import { useState } from 'react'
import Button from '../../../components/common/Button.jsx'
import Card from '../../../components/common/Card.jsx'
import FormField from '../../../components/common/FormField.jsx'
import { createHouse } from '../services/houseService.js'
import styles from './HouseForm.module.css'

function CreateHouseForm({ onSuccess }) {
  const [error, setError] = useState('')

  // Runs when the user clicks the button
  async function handleSubmit(event) {
    event.preventDefault() // stop the browser from reloading the page

    const form = new FormData(event.target)
    const houseName = form.get('houseName')
    const name = form.get('name')
    const email = form.get('email')

    try {
      const user = await createHouse(houseName, name, email)
      onSuccess(user)
    } catch (e) {
      setError(e.message)
    }
  }

  return (
    <Card as="form" variant="hero" className={styles.form} onSubmit={handleSubmit}>
      <h2>Create a house</h2>
      <p className={styles.intro}>Start a new house and invite your housemates with a join code.</p>

      <FormField label="House name" name="houseName" maxLength={50} required />
      <FormField label="Your name" name="name" maxLength={50} required />
      <FormField label="Email" name="email" type="email" maxLength={100} required />

      {error && <p className="error">{error}</p>}

      <Button type="submit" className={styles.submit}>
        Create house
      </Button>
    </Card>
  )
}

export default CreateHouseForm
