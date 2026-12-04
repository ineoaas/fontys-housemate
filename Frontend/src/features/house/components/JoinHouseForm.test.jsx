import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw/http'
import { describe, expect, it, vi } from 'vitest'
import { server } from '../../../test/server.js'
import JoinHouseForm from './JoinHouseForm.jsx'

async function fillAndSubmit(user) {
  await user.type(screen.getByLabelText('Join code'), 'ABC123')
  await user.type(screen.getByLabelText('Your name'), 'Justin')
  await user.type(screen.getByLabelText('Email'), 'justin@example.com')
  await user.click(screen.getByRole('button', { name: 'Join house' }))
}

describe('JoinHouseForm', () => {
  it('submit_validJoinCode_sendsFormAndPassesUserOn', async () => {
    let sentBody
    const joinedUser = { id: 'u2', name: 'Justin', houseName: 'Main Street', joinCode: 'ABC123' }
    server.use(
      http.post('/users', async ({ request }) => {
        sentBody = await request.json()
        return HttpResponse.json(joinedUser, { status: 201 })
      }),
    )
    const onSuccess = vi.fn()
    render(<JoinHouseForm onSuccess={onSuccess} />)

    await fillAndSubmit(userEvent.setup())

    expect(sentBody).toEqual({ joinCode: 'ABC123', name: 'Justin', email: 'justin@example.com' })
    expect(onSuccess).toHaveBeenCalledWith(joinedUser)
  })

  it('submit_unknownJoinCode_showsBackendMessage', async () => {
    server.use(http.post('/users', () => new HttpResponse('No house found with join code: ABC123', { status: 404 })))
    const onSuccess = vi.fn()
    render(<JoinHouseForm onSuccess={onSuccess} />)

    await fillAndSubmit(userEvent.setup())

    expect(await screen.findByText('No house found with join code: ABC123')).toBeInTheDocument()
    expect(onSuccess).not.toHaveBeenCalled()
  })
})
