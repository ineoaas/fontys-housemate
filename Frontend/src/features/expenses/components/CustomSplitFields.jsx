import Amount from '../../../components/common/Amount.jsx'
import FieldError from '../../../components/common/FieldError.jsx'
import FormField from '../../../components/common/FormField.jsx'
import { displayName } from '../../../utils/displayName.js'
import { centsLeft } from '../customSplit.js'
import styles from './SplitPreview.module.css'

// One amount field per participant, and how much is left to divide.
// errors: { people: { [id]: message }, total: message } from customSplitErrors
function CustomSplitFields({ amountCents, rows, errors, currentUserId, onType }) {
  const left = centsLeft(amountCents, rows)

  return (
    <>
      {rows.map(({ person, text }) => {
        const name = displayName(person, currentUserId)
        return (
          <FormField
            key={person.id}
            label={name === 'You' ? 'Your share' : `${name}'s share`}
            prefix="€"
            inputMode="decimal"
            autoComplete="off"
            value={text}
            onChange={(event) => onType(person.id, event.target.value)}
            error={errors?.people[person.id]}
          />
        )
      })}
      {/* role="status", so a screen reader says it while typing */}
      <p className={styles.left} role="status">
        {left > 0 && (
          <>
            <Amount cents={left} /> left to divide
          </>
        )}
        {left < 0 && (
          <>
            <Amount cents={-left} /> too much
          </>
        )}
        {left === 0 && (
          <>
            Adds up to <Amount cents={amountCents} />
          </>
        )}
      </p>
      <FieldError>{errors?.total}</FieldError>
    </>
  )
}

export default CustomSplitFields
