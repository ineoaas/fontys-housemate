import { useState } from 'react'
import Button from '../../../components/common/Button.jsx'
import Card from '../../../components/common/Card.jsx'
import FormField from '../../../components/common/FormField.jsx'
import { createChore } from '../services/choreService.js'
import styles from './CreateChoreForm.module.css'

function CreateChoreForm({ user, onSuccess, onCancel }) {
  const [error, setError] = useState('')

  async function handleSubmit(event) {
    event.preventDefault() // stop the browser from reloading the page

    const formElement = event.target
    const form = new FormData(formElement)
    const name = form.get('name')
    const intervalDays = Number(form.get('intervalDays'))
    const effort = Number(form.get('effort'))

    try {
      const chore = await createChore(user.houseId, name, intervalDays, effort)
      setError('')
      formElement.reset()
      onSuccess(chore)
    } catch (e) {
      setError(e.message)
    }
  }

  return (
    <Card as="form" className={styles.form} onSubmit={handleSubmit}>
      <h2>Add a chore</h2>

      <div className={styles.fields}>
        <FormField label="Chore name" name="name" maxLength={50} required />
        <FormField label="Repeat every (days)" name="intervalDays" type="number" min={1} max={7} required />
        <FormField label="Effort (1-3)" name="effort" type="number" min={1} max={3} required />
      </div>

      {error && <p className="error">{error}</p>}

      <div className={styles.actions}>
        <Button type="submit">Create chore</Button>
        {onCancel && (
          <Button variant="secondary" onClick={onCancel}>
            Cancel
          </Button>
        )}
      </div>
    </Card>
  )
}

export default CreateChoreForm
