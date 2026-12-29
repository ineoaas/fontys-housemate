import { useState } from 'react'
import AppLayout from './components/layout/AppLayout.jsx'
import { useCurrentUser } from './features/auth/hooks/useCurrentUser.js'
import BalancesPage from './pages/BalancesPage.jsx'
import CalendarPage from './pages/CalendarPage.jsx'
import ChoresPage from './pages/ChoresPage.jsx'
import DashboardPage from './pages/DashboardPage.jsx'
import ExpensesPage from './pages/ExpensesPage.jsx'
import HomePage from './pages/HomePage.jsx'

function App() {
  const { user, logIn, logOut } = useCurrentUser()
  const [page, setPage] = useState('dashboard')
  const [choreFormOpen, setChoreFormOpen] = useState(false)

  if (user === null) {
    return <HomePage onSuccess={logIn} />
  }

  function navigate(nextPage) {
    setChoreFormOpen(false)
    setPage(nextPage)
  }

  function handleAddChore() {
    setChoreFormOpen(true)
    setPage('chores')
  }

  function handleLogOut() {
    logOut()
    navigate('dashboard')
  }

  return (
    <AppLayout user={user} currentPage={page} onNavigate={navigate} onLogOut={handleLogOut}>
      {page === 'dashboard' && <DashboardPage user={user} onAddChore={handleAddChore} />}
      {page === 'chores' && <ChoresPage user={user} initialFormOpen={choreFormOpen} />}
      {page === 'calendar' && <CalendarPage user={user} />}
      {page === 'expenses' && <ExpensesPage user={user} />}
      {page === 'balances' && <BalancesPage user={user} />}
    </AppLayout>
  )
}

export default App
