import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw/http'
import { describe, expect, it, vi } from 'vitest'
import { server } from '../../../test/server.js'
import LoginForm from './LoginForm.jsx'

async function fillAndSubmit(person) {
  await person.type(screen.getByLabelText('Email'), 'inci@example.com')
  await person.type(screen.getByLabelText('Join code'), 'ABC123')
  await person.click(screen.getByRole('button', { name: 'Log in' }))
}

describe('LoginForm', () => {
  it('submit_matchingHousemate_sendsEmailAndCodeAndPassesUserOn', async () => {
    let sentBody
    const user = { id: 'u1', name: 'Inci', houseName: 'Main Street', joinCode: 'ABC123' }
    server.use(
      http.post('/sessions', async ({ request }) => {
        sentBody = await request.json()
        return HttpResponse.json(user, { status: 201 })
      }),
    )
    const onSuccess = vi.fn()
    render(<LoginForm onSuccess={onSuccess} />)

    await fillAndSubmit(userEvent.setup())

    expect(sentBody).toEqual({ email: 'inci@example.com', joinCode: 'ABC123' })
    expect(onSuccess).toHaveBeenCalledWith(user)
  })

  it('submit_noMatchingHousemate_showsBackendMessage', async () => {
    server.use(
      http.post('/sessions', () => new HttpResponse('No housemate found with that email and join code.', { status: 401 })),
    )
    const onSuccess = vi.fn()
    render(<LoginForm onSuccess={onSuccess} />)

    await fillAndSubmit(userEvent.setup())

    expect(await screen.findByText('No housemate found with that email and join code.')).toBeInTheDocument()
    expect(onSuccess).not.toHaveBeenCalled()
  })
})
