export default function App() {
  const path = window.location.pathname.replace(/\/+$/, '')
  const heading = path === '' ? 'ReturnTrail' : path === '/login' ? 'Sign in' : 'Page not found'

  return (
    <>
      <nav aria-label="Main navigation">
        <a href="/">Home</a>{' · '}
        <a href="/login">Sign in</a>
      </nav>
      <main>
        <h1>{heading}</h1>
        {path === '' && <p>NSBM campus lost and found</p>}
      </main>
    </>
  )
}
