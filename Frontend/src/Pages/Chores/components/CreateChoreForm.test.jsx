import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw/http'
import { describe, expect, it, vi } from 'vitest'
import { server } from '../../../test/server.js'
import CreateChoreForm from './CreateChoreForm.jsx'

const user = { id: 'u1', name: 'Inci', houseId: '6f1c2a3b-4d5e-4f60-8a7b-9c0d1e2f3a4b' }

async function fillAndSubmit(person, { name = 'Dishes', intervalDays = '1', effort = '2' } = {}) {
  await person.type(screen.getByLabelText('Chore name'), name)
  await person.type(screen.getByLabelText('Repeat every (days)'), intervalDays)
  await person.type(screen.getByLabelText('Effort (1-3)'), effort)
  await person.click(screen.getByRole('button', { name: 'Create chore' }))
}

describe('CreateChoreForm', () => {
  it('submit_validInput_sendsNumbersToTheUsersHouseAndResetsForm', async () => {
    let sentBody
    let sentHouseId
    const createdChore = { id: 'c1', name: 'dishes', intervalDays: 1, effort: 2 }
    server.use(
      http.post('/houses/:houseId/chores', async ({ request, params }) => {
        sentHouseId = params.houseId
        sentBody = await request.json()
        return HttpResponse.json(createdChore, { status: 201 })
      }),
    )
    const onSuccess = vi.fn()
    render(<CreateChoreForm user={user} onSuccess={onSuccess} />)

    await fillAndSubmit(userEvent.setup())

    expect(sentHouseId).toBe(user.houseId)
    // Numbers, not strings, because the backend DTO has int fields
    expect(sentBody).toEqual({ name: 'Dishes', intervalDays: 1, effort: 2 })
    expect(onSuccess).toHaveBeenCalledWith(createdChore)
    expect(screen.getByLabelText('Chore name')).toHaveValue('')
  })

  it('submit_choreAlreadyExists_showsBackendMessage', async () => {
    server.use(
      http.post('/houses/:houseId/chores', () => new HttpResponse('Chore already exists: dishes', { status: 409 })),
    )
    const onSuccess = vi.fn()
    render(<CreateChoreForm user={user} onSuccess={onSuccess} />)

    await fillAndSubmit(userEvent.setup())

    expect(await screen.findByText('Chore already exists: dishes')).toBeInTheDocument()
    expect(onSuccess).not.toHaveBeenCalled()
  })

  // Boundary values on both sides of each limit, matching the backend's @Min/@Max
  it.each([
    ['Repeat every (days)', '0', false],
    ['Repeat every (days)', '1', true],
    ['Repeat every (days)', '7', true],
    ['Repeat every (days)', '8', false],
    ['Effort (1-3)', '0', false],
    ['Effort (1-3)', '1', true],
    ['Effort (1-3)', '3', true],
    ['Effort (1-3)', '4', false],
  ])('validity_%s set to %s_isValid %s', async (label, value, expectedValid) => {
    render(<CreateChoreForm user={user} onSuccess={vi.fn()} />)

    await userEvent.setup().type(screen.getByLabelText(label), value)

    expect(screen.getByLabelText(label).checkValidity()).toBe(expectedValid)
  })

  it('submit_requiredFieldsEmpty_doesNotCallBackend', async () => {
    let requestSent = false
    server.use(
      http.post('/houses/:houseId/chores', () => {
        requestSent = true
        return HttpResponse.json({}, { status: 201 })
      }),
    )
    render(<CreateChoreForm user={user} onSuccess={vi.fn()} />)

    await userEvent.setup().click(screen.getByRole('button', { name: 'Create chore' }))

    expect(requestSent).toBe(false)
  })
})
