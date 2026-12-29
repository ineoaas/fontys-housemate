import { useState } from 'react'
import Avatar from '../../../components/common/Avatar.jsx'
import Button from '../../../components/common/Button.jsx'
import FormField from '../../../components/common/FormField.jsx'
import PillButton from '../../../components/common/PillButton.jsx'
import PillGroup from '../../../components/common/PillGroup.jsx'
import { displayName } from '../../../utils/displayName.js'
import { amountError, parseAmountToCents } from '../../../utils/money.js'
import { housemateColor } from '../../../utils/personColor.js'
import { CATEGORIES } from '../categories.js'
import { createExpense } from '../services/expenseService.js'
import { customRows, customSplitErrors } from '../customSplit.js'
import CustomSplitFields from './CustomSplitFields.jsx'
import EvenSplitLines from './EvenSplitLines.jsx'
import SplitPreview from './SplitPreview.jsx'
import styles from './ExpenseForm.module.css'

// housemates must be in join order, because the split preview depends on it
function ExpenseForm({ user, housemates, onSuccess }) {
  const emptyForm = {
    description: '',
    amount: '',
    category: null,
    paidById: user.id,
    leftOutIds: [],
    customSplit: false,
    // What the user typed per person, by id; the other fields show the even split
    typedShares: {},
  }
  const [form, setForm] = useState(emptyForm)
  const [errors, setErrors] = useState({})
  const [saving, setSaving] = useState(false)
  // Remembers who is left out, so everyone takes part by default
  const participants = housemates.filter((housemate) => !form.leftOutIds.includes(housemate.id))
  const amountCents = parseAmountToCents(form.amount)
  const shareRows = customRows(amountCents, participants, form.typedShares)

  // Changing a field also removes its error, and the split errors because they depend on several fields
  function change(field, value) {
    setForm({ ...form, [field]: value })
    setErrors({ ...errors, [field]: undefined, shares: undefined })
  }

  function splitEvenlyAgain() {
    setForm({ ...form, customSplit: false, typedShares: {} })
    setErrors({ ...errors, shares: undefined })
  }

  function toggleParticipant(id) {
    const leftOut = form.leftOutIds.includes(id)
    change('leftOutIds', leftOut ? form.leftOutIds.filter((other) => other !== id) : [...form.leftOutIds, id])
  }

  function clear() {
    setForm(emptyForm)
    setErrors({})
  }

  function findErrors() {
    const found = {}
    if (form.description.trim() === '') found.description = 'Type what you bought, like Weekly shop.'
    if (amountError(form.amount)) found.amount = amountError(form.amount)
    if (form.category === null) found.category = 'Pick a category.'
    if (participants.length === 0) found.leftOutIds = 'Pick at least one person to split with.'
    const shareErrors = form.customSplit ? customSplitErrors(amountCents, shareRows, user.id) : null
    if (shareErrors) found.shares = shareErrors
    return found
  }

  function chosenSplit() {
    if (!form.customSplit) return { participantIds: participants.map((participant) => participant.id) }
    return {
      customShares: shareRows.map(({ person, text }) => ({ housemateId: person.id, amountCents: parseAmountToCents(text) })),
    }
  }

  async function handleSubmit(event) {
    event.preventDefault() // stop the browser from reloading the page

    const found = findErrors()
    setErrors(found)
    if (Object.keys(found).length > 0) return

    setSaving(true)
    try {
      const expense = await createExpense(user.houseId, {
        description: form.description,
        amountCents,
        category: form.category,
        paidById: form.paidById,
        ...chosenSplit(),
      })
      clear()
      onSuccess(expense)
    } catch (e) {
      setErrors({ submit: e.message })
    } finally {
      setSaving(false)
    }
  }

  function personPill(housemate, selected, onClick) {
    const color = housemateColor(housemate, housemates, user.id)
    return (
      <PillButton key={housemate.id} color={`--color-person-${color}`} selected={selected} onClick={onClick}>
        <Avatar name={housemate.name} color={color} size={20} />
        {displayName(housemate, user.id)}
      </PillButton>
    )
  }

  // noValidate, so our own messages show instead of the browser's
  return (
    <form className={styles.receipt} onSubmit={handleSubmit} aria-labelledby="expense-form-title" noValidate>
      <div>
        <p className="eyebrow">New receipt</p>
        <h2 id="expense-form-title">Log an expense</h2>
      </div>

      <FormField
        label="What did you buy"
        value={form.description}
        onChange={(event) => change('description', event.target.value)}
        maxLength={100}
        error={errors.description}
      />
      <FormField
        label="Amount"
        prefix="€"
        inputMode="decimal"
        autoComplete="off"
        value={form.amount}
        onChange={(event) => change('amount', event.target.value)}
        error={errors.amount}
      />

      <PillGroup label="Category" error={errors.category}>
        {CATEGORIES.map(({ id, label, color }) => (
          <PillButton key={id} color={color} selected={form.category === id} onClick={() => change('category', id)}>
            {label}
          </PillButton>
        ))}
      </PillGroup>

      <PillGroup label="Paid by">
        {housemates.map((housemate) => personPill(housemate, form.paidById === housemate.id, () => change('paidById', housemate.id)))}
      </PillGroup>

      <PillGroup label="How to split">
        <PillButton selected={!form.customSplit} onClick={splitEvenlyAgain}>
          Evenly
        </PillButton>
        <PillButton selected={form.customSplit} onClick={() => change('customSplit', true)}>
          Custom amounts
        </PillButton>
      </PillGroup>

      <PillGroup label="Split between" error={errors.leftOutIds}>
        {housemates.map((housemate) => personPill(housemate, participants.includes(housemate), () => toggleParticipant(housemate.id)))}
      </PillGroup>

      <SplitPreview amountCents={amountCents} peopleCount={participants.length}>
        {form.customSplit ? (
          <CustomSplitFields
            amountCents={amountCents}
            rows={shareRows}
            errors={errors.shares}
            currentUserId={user.id}
            onType={(id, text) => change('typedShares', { ...form.typedShares, [id]: text })}
          />
        ) : (
          <EvenSplitLines amountCents={amountCents} participants={participants} currentUserId={user.id} />
        )}
      </SplitPreview>

      {errors.submit && (
        <p className="error" role="alert">
          {errors.submit}
        </p>
      )}

      <div className={styles.actions}>
        <Button type="submit" disabled={saving}>
          Add expense
        </Button>
        <Button variant="secondary" onClick={clear}>
          Clear form
        </Button>
      </div>
    </form>
  )
}

export default ExpenseForm
