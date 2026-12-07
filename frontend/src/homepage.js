import { Camera, ChevronRight, ClipboardList, House, LockKeyhole, Mail, PackageOpen, ScanSearch, Search, Sun, UserRound, createIcons } from 'lucide'
import { request } from './reports-api.js'
import { setupReportForm } from './report-form.js'

;(() => {
  const dashboard = document.getElementById('property-desk-home')
  const header = dashboard.querySelector('.app-header')
  const hero = dashboard.querySelector('.hero')
  const feed = document.getElementById('property-desk-feed')
  const myReports = document.getElementById('my-reports')
  const profile = document.getElementById('profile')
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
  const profileName = profile.querySelector('[data-profile-name]')
  const profileEmail = profile.querySelector('[data-profile-email]')
  const profileStatus = profile.querySelector('.profile-status')
  const profileSettings = [...profile.querySelectorAll('.profile-setting')]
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
    dashboard.dataset.view = route === '#property-desk-home' ? 'home' : route.slice(1)

    for (const link of navigation) {
      if (link === active) link.setAttribute('aria-current', 'page')
      else link.removeAttribute('aria-current')
    }
    profile.hidden = !isProfile
    if (!isProfile) {
      for (const setting of profileSettings) setting.open = false
      profileStatus.textContent = ''
    }
    myReports.hidden = !isMyReports
    hero.hidden = isProfile || isMyReports
    feed.hidden = isProfile || isMyReports

    const section = showFeed ? feed : isProfile ? profile : isMyReports ? myReports : hero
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
    if (!feed.hidden && !feedRequest) loadReports()
  }

  const cards = document.querySelector('#report-card-layout')
  const reportList = feed.querySelector('.reports')
  const retry = feed.querySelector('[data-retry-feed]')
  const confirmation = document.querySelector('#report-confirmation')
  const campusDate = new Intl.DateTimeFormat('en-LK', {
    dateStyle: 'medium', timeStyle: 'short', timeZone: 'Asia/Colombo',
  })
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
      for (const report of reports) {
        const card = cards.content.firstElementChild.cloneNode(true)
        const kind = report.reportType === 'FOUND' ? 'Found' : 'Lost'
        card.dataset.reportKind = kind
        card.querySelector('.report-status-text').textContent = report.status === 'RETURNED' ? 'Returned' : kind
        card.querySelector('[data-item-name]').textContent = report.itemName
        card.querySelector('[data-location]').textContent = report.campusLocation
        const time = card.querySelector('time')
        time.dateTime = report.occurredAt
        time.textContent = campusDate.format(new Date(report.occurredAt))
        fragment.append(card)
      }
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

  for (const setting of profileSettings) {
    const form = setting.querySelector('form')
    const kind = form.dataset.profileForm
    const fields = form.elements
    const summary = setting.querySelector('summary')
    const close = () => {
      setting.open = false
      summary.focus()
    }
    setting.addEventListener('toggle', () => {
      if (!setting.open) {
        form.reset()
        for (const field of form.querySelectorAll('input')) field.setCustomValidity('')
      } else if (kind === 'name') {
        fields.displayName.value = profileName.textContent
      }
    })
    form.querySelector('[data-profile-cancel]').addEventListener('click', close)
    form.addEventListener('input', () => {
      for (const field of form.querySelectorAll('input')) field.setCustomValidity('')
      profileStatus.textContent = ''
    })
    form.addEventListener('submit', event => {
      event.preventDefault()
      if (kind === 'name') {
        const name = fields.displayName.value.trim()
        if (!name) {
          fields.displayName.setCustomValidity('Enter a display name.')
          fields.displayName.reportValidity()
          return
        }
        profileName.textContent = name
        profileStatus.textContent = 'Display name updated in this preview.'
      } else if (kind === 'email') {
        profileEmail.textContent = fields.email.value
        profileStatus.textContent = 'Email updated in this preview.'
      } else {
        if (fields.newPassword.value !== fields.confirmPassword.value) {
          fields.confirmPassword.setCustomValidity('The new passwords must match.')
          fields.confirmPassword.reportValidity()
          return
        }
        profileStatus.textContent = 'Password form checked. Account changes require a signed-in connection.'
      }
      form.reset()
      close()
    })
  }

  dashboard.addEventListener('click', (event) => {
    const link = event.target.closest('a[href^="#"]')
    if (!link || event.button > 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return
    if (link.hash !== '#' + feed.id && !navigation.some(item => item.hash === link.hash)) return

    event.preventDefault()
    if (location.pathname !== '/' || location.hash !== link.hash) history.pushState(null, '', '/' + link.hash)
    showPage(true)
  })
  window.addEventListener('popstate', () => showPage(true))
  window.addEventListener('scroll', scheduleNavigationUpdate, { passive: true })
  window.addEventListener('resize', scheduleNavigationUpdate)
  phoneLayout.addEventListener('change', scheduleNavigationUpdate)
  createIcons({
    icons: { Camera, ChevronRight, ClipboardList, House, LockKeyhole, Mail, PackageOpen, ScanSearch, Search, Sun, UserRound },
    attrs: { width: 18, height: 18 },
  })
  showPage()
})()
