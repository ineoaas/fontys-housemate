import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw/http'
import { describe, expect, it, vi } from 'vitest'
import { server } from '../../../test/server.js'
import CreateHouseForm from './CreateHouseForm.jsx'

async function fillAndSubmit(user) {
  await user.type(screen.getByLabelText('House name'), 'Main Street')
  await user.type(screen.getByLabelText('Your name'), 'Inci')
  await user.type(screen.getByLabelText('Email'), 'inci@example.com')
  await user.click(screen.getByRole('button', { name: 'Create house' }))
}

describe('CreateHouseForm', () => {
  it('submit_validInput_sendsFormAndPassesCreatedUserOn', async () => {
    let sentBody
    const createdUser = { id: 'u1', name: 'Inci', houseName: 'Main Street', joinCode: 'ABC123' }
    server.use(
      http.post('/houses', async ({ request }) => {
        sentBody = await request.json()
        return HttpResponse.json(createdUser, { status: 201 })
      }),
    )
    const onSuccess = vi.fn()
    render(<CreateHouseForm onSuccess={onSuccess} />)

    await fillAndSubmit(userEvent.setup())

    expect(sentBody).toEqual({ houseName: 'Main Street', name: 'Inci', email: 'inci@example.com' })
    expect(onSuccess).toHaveBeenCalledWith(createdUser)
  })

  it('submit_emailAlreadyUsed_showsBackendMessage', async () => {
    server.use(
      http.post('/houses', () => new HttpResponse('Email is already in use: inci@example.com', { status: 409 })),
    )
    const onSuccess = vi.fn()
    render(<CreateHouseForm onSuccess={onSuccess} />)

    await fillAndSubmit(userEvent.setup())

    expect(await screen.findByText('Email is already in use: inci@example.com')).toBeInTheDocument()
    expect(onSuccess).not.toHaveBeenCalled()
  })
})
