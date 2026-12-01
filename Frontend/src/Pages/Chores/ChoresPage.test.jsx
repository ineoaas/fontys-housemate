import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw/http'
import { describe, expect, it } from 'vitest'
import { server } from '../../test/server.js'
import ChoresPage from './ChoresPage.jsx'

const user = { id: 'u1', name: 'Inci', houseId: '6f1c2a3b-4d5e-4f60-8a7b-9c0d1e2f3a4b' }

describe('ChoresPage', () => {
  it('render_houseHasChores_listsThemWithInterval', async () => {
    server.use(
      http.get('/houses/:houseId/chores', () =>
        HttpResponse.json([
          { id: 'c1', name: 'dishes', intervalDays: 1, effort: 2 },
          { id: 'c2', name: 'vacuum', intervalDays: 7, effort: 3 },
        ]),
      ),
    )

    render(<ChoresPage user={user} />)

    expect(await screen.findByText('dishes (every 1 days)')).toBeInTheDocument()
    expect(screen.getByText('vacuum (every 7 days)')).toBeInTheDocument()
  })

  it('createChore_success_reloadsListWithNewChore', async () => {
    const chores = []
    server.use(
      http.get('/houses/:houseId/chores', () => HttpResponse.json(chores)),
      http.post('/houses/:houseId/chores', async ({ request }) => {
        const body = await request.json()
        const chore = { id: 'c1', ...body, name: body.name.toLowerCase() }
        chores.push(chore)
        return HttpResponse.json(chore, { status: 201 })
      }),
    )
    const person = userEvent.setup()
    render(<ChoresPage user={user} />)

    await person.type(screen.getByLabelText('Chore name'), 'Dishes')
    await person.type(screen.getByLabelText('Repeat every (days)'), '1')
    await person.type(screen.getByLabelText('Effort (1-3)'), '2')
    await person.click(screen.getByRole('button', { name: 'Create chore' }))

    expect(await screen.findByText('dishes (every 1 days)')).toBeInTheDocument()
  })

  it('render_backendFails_showsErrorMessage', async () => {
    server.use(http.get('/houses/:houseId/chores', () => new HttpResponse('No house found with id: 6f1c2a3b-4d5e-4f60-8a7b-9c0d1e2f3a4b', { status: 404 })))

    render(<ChoresPage user={user} />)

    expect(await screen.findByText('No house found with id: 6f1c2a3b-4d5e-4f60-8a7b-9c0d1e2f3a4b')).toBeInTheDocument()
  })
})
