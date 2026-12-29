import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw/http'
import { describe, expect, it, vi } from 'vitest'
import { server } from '../../../test/server.js'
import ExpenseForm from './ExpenseForm.jsx'

const user = { id: 'u1', name: 'Justin', houseId: '6f1c2a3b-4d5e-4f60-8a7b-9c0d1e2f3a4b' }
const housemates = [
  { id: 'u1', name: 'Justin' },
  { id: 'u2', name: 'Mia' },
  { id: 'u3', name: 'Tom' },
]

// Remembers every body the form sends
function fakeExpenseBackend() {
  const sent = []
  server.use(
    http.post('/houses/:houseId/expenses', async ({ request, params }) => {
      sent.push({ houseId: params.houseId, body: await request.json() })
      return HttpResponse.json({ id: 'e1' }, { status: 201 })
    }),
  )
  return sent
}

function renderForm(onSuccess = vi.fn()) {
  render(<ExpenseForm user={user} housemates={housemates} onSuccess={onSuccess} />)
  return userEvent.setup()
}

const pill = (group, name) => within(screen.getByRole('group', { name: group })).getByRole('button', { name })
const submit = (person) => person.click(screen.getByRole('button', { name: 'Add expense' }))

async function fillIn(person, { description = 'Weekly shop', amount = '18,50', category = 'Groceries' } = {}) {
  if (description) await person.type(screen.getByLabelText('What did you buy'), description)
  if (amount) await person.type(screen.getByLabelText('Amount'), amount)
  if (category) await person.click(pill('Category', category))
}

describe('ExpenseForm', () => {
  it('submit_validInput_sendsCentsCategoryPayerAndEveryone', async () => {
    const sent = fakeExpenseBackend()
    const onSuccess = vi.fn()
    const person = renderForm(onSuccess)

    await fillIn(person)
    await person.click(pill('Paid by', 'Tom'))
    await submit(person)

    await vi.waitFor(() => expect(onSuccess).toHaveBeenCalledWith({ id: 'e1' }))
    expect(sent).toEqual([
      {
        houseId: user.houseId,
        body: {
          description: 'Weekly shop',
          amountCents: 1850,
          category: 'GROCERIES',
          paidById: 'u3',
          participantIds: ['u1', 'u2', 'u3'],
        },
      },
    ])
  })

  it('render_newForm_loggedInUserIsThePayer', () => {
    renderForm()

    expect(pill('Paid by', 'You')).toHaveAttribute('aria-pressed', 'true')
    expect(pill('Paid by', 'Mia')).toHaveAttribute('aria-pressed', 'false')
  })

  it('pickCategory_secondChoice_replacesTheFirst', async () => {
    const person = renderForm()

    await person.click(pill('Category', 'Bills'))
    await person.click(pill('Category', 'Takeaway'))

    expect(pill('Category', 'Bills')).toHaveAttribute('aria-pressed', 'false')
    expect(pill('Category', 'Takeaway')).toHaveAttribute('aria-pressed', 'true')
  })

  it('submit_success_emptiesTheForm', async () => {
    fakeExpenseBackend()
    const person = renderForm()

    await fillIn(person)
    await submit(person)

    await vi.waitFor(() => expect(screen.getByLabelText('Amount')).toHaveValue(''))
    expect(screen.getByLabelText('What did you buy')).toHaveValue('')
    expect(pill('Category', 'Groceries')).toHaveAttribute('aria-pressed', 'false')
  })

  it.each([
    ['no description', { description: '' }, '! Type what you bought, like Weekly shop.'],
    ['only spaces', { description: '   ' }, '! Type what you bought, like Weekly shop.'],
    ['no amount', { amount: '' }, '! Type an amount, like 18.50.'],
    ['a letter in the amount', { amount: '18,5O' }, '! "18,5O" is not an amount. Use digits only, like 18.50.'],
    ['a zero amount', { amount: '0' }, '! Use an amount from €0.01 up to €100000.00.'],
    ['no category', { category: null }, '! Pick a category.'],
  ])('submit_%s_showsHowToFixItAndSendsNothing', async (_, input, message) => {
    const sent = fakeExpenseBackend()
    const person = renderForm()

    await fillIn(person, input)
    await submit(person)

    expect(screen.getByRole('alert')).toHaveTextContent(message)
    expect(sent).toEqual([])
  })

  it('submit_invalidAmount_marksTheFieldAndLinksTheMessage', async () => {
    const person = renderForm()

    await fillIn(person, { amount: 'abc' })
    await submit(person)

    expect(screen.getByLabelText('Amount')).toBeInvalid()
    expect(screen.getByLabelText('Amount')).toHaveAccessibleDescription(/"abc" is not an amount/)
  })

  it('type_afterError_removesThatError', async () => {
    const person = renderForm()
    await fillIn(person, { amount: 'abc' })
    await submit(person)

    await person.type(screen.getByLabelText('Amount'), '1')

    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })

  it('submit_backendRefuses_showsItsMessageAndKeepsTheInput', async () => {
    server.use(
      http.post('/houses/:houseId/expenses', () => new HttpResponse('No current housemate found with id: u1', { status: 404 })),
    )
    const onSuccess = vi.fn()
    const person = renderForm(onSuccess)

    await fillIn(person)
    await submit(person)

    expect(await screen.findByText('No current housemate found with id: u1')).toBeInTheDocument()
    expect(screen.getByLabelText('Amount')).toHaveValue('18,50')
    expect(onSuccess).not.toHaveBeenCalled()
  })

  // ---------- Split between ----------

  const previewLines = () =>
    within(screen.getByRole('group', { name: 'Split preview' }))
      .getAllByRole('listitem')
      .map((line) => line.textContent)

  it('render_newForm_everyoneTakesPart', () => {
    renderForm()

    for (const name of ['You', 'Mia', 'Tom']) {
      expect(pill('Split between', name)).toHaveAttribute('aria-pressed', 'true')
    }
  })

  it('submit_someoneLeftOut_sendsOnlyTheParticipants', async () => {
    const sent = fakeExpenseBackend()
    const person = renderForm()

    await fillIn(person)
    await person.click(pill('Split between', 'You'))
    await submit(person)

    await vi.waitFor(() => expect(sent).toHaveLength(1))
    // The payer may be left out of the split
    expect(sent[0].body.paidById).toBe('u1')
    expect(sent[0].body.participantIds).toEqual(['u2', 'u3'])
  })

  it('toggleParticipant_twice_takesPartAgainInJoinOrder', async () => {
    const sent = fakeExpenseBackend()
    const person = renderForm()

    await fillIn(person)
    await person.click(pill('Split between', 'You'))
    await person.click(pill('Split between', 'You'))
    await submit(person)

    await vi.waitFor(() => expect(sent).toHaveLength(1))
    expect(sent[0].body.participantIds).toEqual(['u1', 'u2', 'u3'])
  })

  it('submit_nobodySelected_showsHowToFixItAndSendsNothing', async () => {
    const sent = fakeExpenseBackend()
    const person = renderForm()

    await fillIn(person)
    for (const name of ['You', 'Mia', 'Tom']) await person.click(pill('Split between', name))
    await submit(person)

    expect(screen.getByRole('alert')).toHaveTextContent('! Pick at least one person to split with.')
    expect(sent).toEqual([])
  })

  it('preview_unevenAmount_showsWhoPaysTheExtraCentAndTheTotal', async () => {
    const person = renderForm()

    await fillIn(person)

    const preview = screen.getByRole('group', { name: 'Split preview' })
    expect(within(preview).getByText('Split 3 ways')).toBeInTheDocument()
    expect(previewLines()).toEqual(['You€6.17', 'Mia€6.17', 'Tom€6.16'])
    expect(preview).toHaveTextContent('Tom pays €6.16 so it adds up to €18.50.')
    expect(preview).toHaveTextContent('Total€18.50')
  })

  it('preview_loggedInUserPaysTheExtraCent_saysYouPay', async () => {
    const person = renderForm()

    await fillIn(person, { amount: '0.03' })
    await person.click(pill('Split between', 'Tom'))

    expect(screen.getByRole('group', { name: 'Split preview' })).toHaveTextContent('You pay €0.02 so it adds up to €0.03.')
  })

  it('preview_someoneLeftOut_splitsAgainStraightAway', async () => {
    const person = renderForm()
    await fillIn(person)

    await person.click(pill('Split between', 'Mia'))

    expect(previewLines()).toEqual(['You€9.25', 'Tom€9.25'])
    expect(screen.getByRole('group', { name: 'Split preview' })).not.toHaveTextContent('so it adds up')
  })

  it('preview_noValidAmount_asksForAnAmount', async () => {
    const person = renderForm()

    await fillIn(person, { amount: 'abc' })

    expect(screen.getByText('Type an amount to see who pays what.')).toBeInTheDocument()
    expect(screen.queryByRole('group', { name: 'Split preview' })).not.toBeInTheDocument()
  })

  // ---------- Custom amounts ----------

  const shareField = (label) => screen.getByLabelText(label)

  async function retype(person, label, text) {
    await person.clear(shareField(label))
    if (text) await person.type(shareField(label), text)
  }

  async function startCustomSplit(person) {
    await fillIn(person)
    await person.click(pill('How to split', 'Custom amounts'))
  }

  it('render_newForm_splitsEvenly', () => {
    renderForm()

    expect(pill('How to split', 'Evenly')).toHaveAttribute('aria-pressed', 'true')
    expect(pill('How to split', 'Custom amounts')).toHaveAttribute('aria-pressed', 'false')
  })

  it('customAmounts_chosen_startsWithTheEvenSplitFilledIn', async () => {
    const person = renderForm()

    await startCustomSplit(person)

    expect(shareField('Your share')).toHaveValue('6.17')
    expect(shareField("Mia's share")).toHaveValue('6.17')
    expect(shareField("Tom's share")).toHaveValue('6.16')
    expect(screen.getByRole('status')).toHaveTextContent('Adds up to €18.50')
  })

  it.each([
    ['too little', '4.67', '€1.50 left to divide'],
    ['too much', '6,67', '€0.50 too much'],
    ['nothing', '', '€6.17 left to divide'],
  ])('customAmounts_type %s_showsWhatIsLeft', async (_, text, expected) => {
    const person = renderForm()
    await startCustomSplit(person)

    await retype(person, 'Your share', text)

    expect(screen.getByRole('status')).toHaveTextContent(expected)
  })

  it('submit_customAmountsAddUp_sendsCentsPerPersonAndNoParticipantIds', async () => {
    const sent = fakeExpenseBackend()
    const person = renderForm()
    await startCustomSplit(person)

    await person.click(pill('Split between', 'Tom'))
    await retype(person, 'Your share', '15')
    await retype(person, "Mia's share", '3,50')
    await submit(person)

    await vi.waitFor(() => expect(sent).toHaveLength(1))
    expect(sent[0].body).toEqual({
      description: 'Weekly shop',
      amountCents: 1850,
      category: 'GROCERIES',
      paidById: 'u1',
      customShares: [
        { housemateId: 'u1', amountCents: 1500 },
        { housemateId: 'u2', amountCents: 350 },
      ],
    })
  })

  it('submit_customAmountsDoNotAddUp_showsHowToFixItAndSendsNothing', async () => {
    const sent = fakeExpenseBackend()
    const person = renderForm()
    await startCustomSplit(person)

    await retype(person, 'Your share', '4.67')
    await submit(person)

    expect(screen.getByRole('alert')).toHaveTextContent('! Divide the €1.50 that is left, so the shares add up to €18.50.')
    expect(sent).toEqual([])
  })

  it('submit_customAmountEmpty_marksThatFieldAndSendsNothing', async () => {
    const sent = fakeExpenseBackend()
    const person = renderForm()
    await startCustomSplit(person)

    await retype(person, "Mia's share", '')
    await submit(person)

    expect(shareField("Mia's share")).toBeInvalid()
    expect(screen.getByRole('alert')).toHaveTextContent('! Type at least 0.01, or leave Mia out of the split.')
    expect(sent).toEqual([])
  })

  it('evenly_chosenAgain_forgetsTheTypedAmounts', async () => {
    const person = renderForm()
    await startCustomSplit(person)
    await retype(person, 'Your share', '1')

    await person.click(pill('How to split', 'Evenly'))
    await person.click(pill('How to split', 'Custom amounts'))

    expect(shareField('Your share')).toHaveValue('6.17')
  })

  it('clearForm_filledIn_resetsEveryFieldAndError', async () => {
    const person = renderForm()
    await fillIn(person, { description: '' })
    await person.click(pill('Paid by', 'Mia'))
    await person.click(pill('Split between', 'Tom'))
    await submit(person)

    await person.click(screen.getByRole('button', { name: 'Clear form' }))

    expect(screen.getByLabelText('Amount')).toHaveValue('')
    expect(pill('Category', 'Groceries')).toHaveAttribute('aria-pressed', 'false')
    expect(pill('Paid by', 'You')).toHaveAttribute('aria-pressed', 'true')
    expect(pill('Split between', 'Tom')).toHaveAttribute('aria-pressed', 'true')
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })
})
