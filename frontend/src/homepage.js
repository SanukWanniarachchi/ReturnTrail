import { Camera, ChevronRight, ClipboardList, House, LockKeyhole, Mail, PackageOpen, ScanSearch, Search, Sparkles, Sun, UserRound, createIcons } from 'lucide'
import { request } from './reports-api.js'
import { setupReportForm } from './report-form.js'
import { TOKEN_KEY, reportCard, setupMyReports, setupReportDetails } from './report-views.js'
import { setupMatches } from './matches-views.js'
import { USER_KEY, setupProfile } from './profile-view.js'

// Demo mode exists only on the development server: open the page with ?demo.
if (import.meta.env.DEV && new URLSearchParams(location.search).has('demo')) await import('./demo-mode.js')
else if (sessionStorage.getItem(TOKEN_KEY)?.startsWith('demo.')) {
  sessionStorage.removeItem(TOKEN_KEY)
  sessionStorage.removeItem(USER_KEY)
}

;(() => {
  const dashboard = document.getElementById('property-desk-home')
  const header = dashboard.querySelector('.app-header')
  const hero = dashboard.querySelector('.hero')
  const feed = document.getElementById('property-desk-feed')
  const myReports = document.getElementById('my-reports')
  const profile = document.getElementById('profile')
  const matchesPage = document.getElementById('matches')
  const navigation = [...header.querySelectorAll('nav a')]
  const search = feed.querySelector('input[type="search"]')
  const filters = [...feed.querySelectorAll('[data-filter]')]
  const emptyFeed = feed.querySelector('[data-empty]')
  const reduceMotion = matchMedia('(prefers-reduced-motion: reduce)')
  const phoneLayout = matchMedia('(max-width: 640px)')
  const prefersDark = matchMedia('(prefers-color-scheme: dark)')
  const appearanceToggle = header.querySelector('.appearance-toggle')
  const appearanceIcons = [...appearanceToggle.querySelectorAll('[data-mode-icon]')]
  const appearanceRoot = document.documentElement
  const profileStatus = profile.querySelector('.profile-status')
  let filter = 'All'
  let pageAnimation
  let navigationFrame

  function nextAppearance() {
    const appearance = appearanceRoot.dataset.appearance ?? (prefersDark.matches ? 'dark' : 'light')
    return appearance === 'dark' ? 'light' : 'dark'
  }

  function updateAppearanceToggle() {
    const destination = nextAppearance()
    appearanceToggle.setAttribute('aria-label', `Switch to ${destination} mode`)
    for (const icon of appearanceIcons) {
      icon.hidden = icon.dataset.modeIcon !== destination
    }
  }

  appearanceToggle.addEventListener('click', () => {
    const appearance = nextAppearance()
    appearanceRoot.dataset.appearance = appearance
    try {
      localStorage.setItem('returntrail-appearance', appearance)
    } catch {}
    updateAppearanceToggle()
  })
  prefersDark.addEventListener('change', updateAppearanceToggle)
  updateAppearanceToggle()

  function updateNavigation() {
    const scrollPosition = Math.max(0, window.scrollY)
    dashboard.toggleAttribute('data-scrolled', scrollPosition > 16)
    dashboard.toggleAttribute('data-pinned', !phoneLayout.matches && header.getBoundingClientRect().top <= 11)
    if (phoneLayout.matches) {
      const progress = Math.min(scrollPosition / 112, 1)
      const opacity = progress * progress * (3 - 2 * progress)
      header.style.setProperty('--header-frost', opacity.toFixed(3))
    }
  }

  function scheduleNavigationUpdate() {
    if (navigationFrame !== undefined) return
    navigationFrame = requestAnimationFrame(() => {
      navigationFrame = undefined
      updateNavigation()
    })
  }

  function showPage(animate = false) {
    const destination = location.hash
    const showFeed = destination === '#' + feed.id || destination === '#browse'
    const active = navigation.find(link => link.hash === destination) ?? navigation[0]
    const route = active.hash
    const isProfile = route === '#profile'
    const isMyReports = route === '#my-reports'
    const isMatches = route === '#matches'
    dashboard.dataset.view = route === '#property-desk-home' ? 'home' : route.slice(1)

    for (const link of navigation) {
      if (link === active) link.setAttribute('aria-current', 'page')
      else link.removeAttribute('aria-current')
    }
    profile.hidden = !isProfile
    profileStatus.textContent = ''
    myReports.hidden = !isMyReports
    matchesPage.hidden = !isMatches
    hero.hidden = isProfile || isMyReports || isMatches
    feed.hidden = isProfile || isMyReports || isMatches

    const section = showFeed ? feed : isProfile ? profile : isMyReports ? myReports : isMatches ? matchesPage : hero
    const motionEnabled = animate && !reduceMotion.matches
    pageAnimation?.cancel()
    if (animate) section.querySelector('h1, h3').focus({ preventScroll: true })

    if (showFeed) {
      feed.scrollIntoView({ block: 'start', behavior: motionEnabled ? 'smooth' : 'instant' })
    } else {
      window.scrollTo({ top: 0, behavior: 'instant' })
      if (motionEnabled) {
        pageAnimation = section.animate(
          [{ opacity: .45, transform: 'translateY(8px)' }, { opacity: 1, transform: 'translateY(0)' }],
          { duration: 230, easing: 'ease-out' },
        )
      }
    }
    updateNavigation()
    if (isProfile) account.load()
    if (isMyReports) mine.load()
    if (isMatches) matches.load()
    if (!feed.hidden && !feedRequest) loadReports()
  }

  const reportList = feed.querySelector('.reports')
  const retry = feed.querySelector('[data-retry-feed]')
  const confirmation = document.querySelector('#report-confirmation')
  let feedRequest
  let searchTimer

  function feedMessage(message, canRetry = false) {
    emptyFeed.parentElement.hidden = !message
    emptyFeed.textContent = message
    retry.hidden = !canRetry
  }

  async function loadReports() {
    clearTimeout(searchTimer)
    feedRequest?.abort()
    const controller = new AbortController()
    feedRequest = controller
    const query = search.value.trim()
    const params = new URLSearchParams()
    if (query) params.set('q', query)
    if (filter !== 'All') params.set('reportType', filter.toUpperCase())
    reportList.setAttribute('aria-busy', 'true')
    try {
      const reports = await request('/api/reports?' + params, { signal: controller.signal })
      if (controller.signal.aborted) return
      const fragment = document.createDocumentFragment()
      for (const report of reports) fragment.append(reportCard(report))
      for (const card of reportList.querySelectorAll('[data-report-kind]')) card.remove()
      reportList.append(fragment)
      feedMessage(reports.length ? '' : query || filter !== 'All' ? 'No matching reports.' : 'No campus reports yet.')
    } catch {
      if (controller.signal.aborted) return
      for (const card of reportList.querySelectorAll('[data-report-kind]')) card.remove()
      feedMessage('Could not load campus reports.', true)
    } finally {
      if (!controller.signal.aborted) reportList.removeAttribute('aria-busy')
    }
  }

  search.addEventListener('input', () => {
    clearTimeout(searchTimer)
    feedRequest?.abort()
    searchTimer = setTimeout(loadReports, 250)
  })
  retry.addEventListener('click', loadReports)
  for (const option of filters) {
    option.addEventListener('click', () => {
      filter = option.dataset.filter
      for (const button of filters) button.setAttribute('aria-pressed', String(button === option))
      loadReports()
    })
  }

  const account = setupProfile()
  const mine = setupMyReports({
    onFindMatches: () => dashboard.querySelector('nav a[href="#matches"]').click(),
  })
  const details = setupReportDetails(dashboard)
  const matches = setupMatches({ openDetails: details.open })

  setupReportForm({
    onNavigate: () => showPage(true),
    onSaved(report) {
      search.value = ''
      filter = 'All'
      for (const button of filters) button.setAttribute('aria-pressed', String(button.dataset.filter === filter))
      confirmation.textContent = 'Report submitted: ' + report.itemName
      confirmation.hidden = false
      loadReports()
    },
  })

  dashboard.addEventListener('click', (event) => {
    const link = event.target.closest('a[href^="#"]')
    if (!link || event.button > 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return
    if (link.hash !== '#' + feed.id && !navigation.some(item => item.hash === link.hash)) return

    event.preventDefault()
    if (location.pathname !== '/' || location.hash !== link.hash) history.pushState(null, '', '/' + location.search + link.hash)
    showPage(true)
  })
  window.addEventListener('popstate', () => showPage(true))
  window.addEventListener('scroll', scheduleNavigationUpdate, { passive: true })
  window.addEventListener('resize', scheduleNavigationUpdate)
  phoneLayout.addEventListener('change', scheduleNavigationUpdate)
  createIcons({
    icons: { Camera, ChevronRight, ClipboardList, House, LockKeyhole, Mail, PackageOpen, ScanSearch, Search, Sparkles, Sun, UserRound },
    attrs: { width: 18, height: 18 },
  })
  showPage()
})()
