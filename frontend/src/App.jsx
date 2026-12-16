import { useCallback, useEffect, useLayoutEffect, useRef, useState } from 'react'
import { APP_NAME } from './format.js'
import { Header, NAV } from './components/Header.jsx'
import { Hero } from './components/Hero.jsx'
import { Feed } from './components/Feed.jsx'
import { MyReports } from './components/MyReports.jsx'
import { Matches } from './components/Matches.jsx'
import { Profile } from './components/Profile.jsx'
import { ReportDialog } from './components/ReportDialog.jsx'
import { AuthDialog } from './components/AuthDialog.jsx'
import { DetailsDialog } from './components/DetailsDialog.jsx'

const FEED_HASH = '#property-desk-feed'
const reduceMotion = matchMedia('(prefers-reduced-motion: reduce)')
const phoneLayout = matchMedia('(max-width: 640px)')
const prefersDark = matchMedia('(prefers-color-scheme: dark)')

// Which page the address bar points at. The feed shares the home page with the hero.
function resolve(hash) {
  const showFeed = hash === FEED_HASH || hash === '#browse'
  const route = (NAV.find(item => item.hash === hash) ?? NAV[0]).hash
  return { showFeed, route }
}

function currentAppearance() {
  return document.documentElement.dataset.appearance ?? (prefersDark.matches ? 'dark' : 'light')
}

export default function App({ DemoBar }) {
  const dashboardRef = useRef(null)
  const pageAnimation = useRef(null)
  const frame = useRef(null)
  const [nav, setNav] = useState(() => ({ hash: location.hash, animate: false, n: 0 }))
  const [appearance, setAppearance] = useState(currentAppearance)
  const [report, setReport] = useState(null)
  const [auth, setAuth] = useState(null)
  const [detailsId, setDetailsId] = useState(null)
  const [confirmation, setConfirmation] = useState('')
  const [feedVersion, setFeedVersion] = useState(0)
  const { showFeed, route } = resolve(nav.hash)
  const isHome = route === NAV[0].hash

  const go = useCallback((hash, push = true) => {
    if (push && (location.pathname !== '/' || location.hash !== hash)) history.pushState(null, '', '/' + location.search + hash)
    setNav(current => ({ hash, animate: true, n: current.n + 1 }))
  }, [])

  /* ---------- Light and dark ---------- */
  useEffect(() => {
    const update = () => setAppearance(currentAppearance())
    prefersDark.addEventListener('change', update)
    return () => prefersDark.removeEventListener('change', update)
  }, [])

  function toggleAppearance() {
    const next = appearance === 'dark' ? 'light' : 'dark'
    document.documentElement.dataset.appearance = next
    try {
      localStorage.setItem('returntrail-appearance', next)
    } catch {}
    setAppearance(next)
  }

  /* ---------- Header pinning and frost while scrolling ---------- */
  const updateNavigation = useCallback(() => {
    const dashboard = dashboardRef.current
    const header = dashboard?.querySelector('.app-header')
    if (!header) return
    const scrollPosition = Math.max(0, window.scrollY)
    dashboard.toggleAttribute('data-scrolled', scrollPosition > 16)
    dashboard.toggleAttribute('data-pinned', !phoneLayout.matches && header.getBoundingClientRect().top <= 11)
    if (phoneLayout.matches) {
      const progress = Math.min(scrollPosition / 112, 1)
      const opacity = progress * progress * (3 - 2 * progress)
      header.style.setProperty('--header-frost', opacity.toFixed(3))
    }
  }, [])

  useEffect(() => {
    function schedule() {
      if (frame.current !== null) return
      frame.current = requestAnimationFrame(() => {
        frame.current = null
        updateNavigation()
      })
    }
    window.addEventListener('scroll', schedule, { passive: true })
    window.addEventListener('resize', schedule)
    phoneLayout.addEventListener('change', schedule)
    return () => {
      window.removeEventListener('scroll', schedule)
      window.removeEventListener('resize', schedule)
      phoneLayout.removeEventListener('change', schedule)
    }
  }, [updateNavigation])

  /* ---------- Page changes: focus, scroll and the soft slide-in ---------- */
  useEffect(() => {
    const onPop = () => setNav(current => ({ hash: location.hash, animate: true, n: current.n + 1 }))
    window.addEventListener('popstate', onPop)
    return () => window.removeEventListener('popstate', onPop)
  }, [])

  useLayoutEffect(() => {
    const find = selector => dashboardRef.current.querySelector(selector)
    const section = showFeed ? find('#property-desk-feed')
      : route === '#profile' ? find('#profile')
        : route === '#my-reports' ? find('#my-reports')
          : route === '#matches' ? find('#matches')
            : find('.hero')
    const motionEnabled = nav.animate && !reduceMotion.matches
    pageAnimation.current?.cancel()
    if (nav.animate) section?.querySelector('h1, h3')?.focus({ preventScroll: true })
    if (showFeed) {
      section?.scrollIntoView({ block: 'start', behavior: motionEnabled ? 'smooth' : 'instant' })
    } else {
      window.scrollTo({ top: 0, behavior: 'instant' })
      if (motionEnabled && section) {
        pageAnimation.current = section.animate(
          [{ opacity: 0.45, transform: 'translateY(8px)' }, { opacity: 1, transform: 'translateY(0)' }],
          { duration: 230, easing: 'ease-out' },
        )
      }
    }
    updateNavigation()
    // Only when the page changes, not on every render.
  }, [nav.n]) // eslint-disable-line react-hooks/exhaustive-deps

  /* ---------- Links to other pages stay on the page ---------- */
  function onClick(event) {
    const link = event.target.closest('a[href^="#"]')
    if (!link || event.button > 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return
    if (link.hash !== FEED_HASH && !NAV.some(item => item.hash === link.hash)) return
    event.preventDefault()
    go(link.hash)
  }

  /* ---------- Reporting ---------- */
  function openReport(kind, trigger) {
    if (report || auth) return
    setReport({ kind, trigger })
  }

  // Old links to /reports/new?type=LOST open the form straight away.
  useEffect(() => {
    if (location.pathname !== '/reports/new') return
    const kind = new URLSearchParams(location.search).get('type') === 'LOST' ? 'lost' : 'found'
    history.replaceState(null, '', '/')
    requestAnimationFrame(() => dashboardRef.current.querySelector(`.hero [data-kind="${kind}"]`)?.click())
  }, [])

  function saved(created) {
    setConfirmation('Report submitted: ' + created.itemName)
    setFeedVersion(version => version + 1)
    go(FEED_HASH, false)
  }

  const openSignIn = (notice = '') => setAuth({ notice })

  return (
    <main id="property-desk-refinement">
      <div
        ref={dashboardRef}
        className="homepage desk"
        id="property-desk-home"
        aria-label={`${APP_NAME} dashboard`}
        data-direction="action"
        data-emphasis="glass"
        data-nav="flush"
        data-island="clear"
        data-palette="lagoon"
        data-filter-layout="tabs"
        data-card="standard"
        data-view={isHome ? 'home' : route.slice(1)}
        onClick={onClick}
      >
        <Header route={route} appearance={appearance} onToggleAppearance={toggleAppearance} />
        {DemoBar && <DemoBar />}
        <p className="mobile-page-label">Lost &amp; found</p>
        {isHome && <Hero onReport={openReport} />}
        {isHome && (
          <Feed confirmation={confirmation} reloadKey={feedVersion} onReset={feedVersion} onOpen={setDetailsId} />
        )}
        {route === '#my-reports' && (
          <MyReports onOpen={setDetailsId} onFindMatches={() => go('#matches')} onSignIn={() => openSignIn()} />
        )}
        {route === '#matches' && <Matches onOpenDetails={setDetailsId} onSignIn={() => openSignIn()} />}
        {route === '#profile' && <Profile onSignIn={() => openSignIn()} />}
        <ReportDialog report={report} onClose={() => setReport(null)} onSaved={saved} onNeedSignIn={openSignIn} />
        <DetailsDialog id={detailsId} onClose={() => setDetailsId(null)} />
        <AuthDialog auth={auth} onClose={() => setAuth(null)} />
      </div>
    </main>
  )
}
