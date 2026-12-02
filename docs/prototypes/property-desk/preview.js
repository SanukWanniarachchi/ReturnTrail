(() => {
  const dashboard = document.getElementById('property-desk-home')
  const header = dashboard.querySelector('.app-header')
  const hero = dashboard.querySelector('.hero')
  const feed = document.getElementById('property-desk-feed')
  const myReports = document.getElementById('my-reports')
  const profile = document.getElementById('profile')
  const navigation = [...header.querySelectorAll('nav a')]
  const search = feed.querySelector('input[type="search"]')
  const filters = [...feed.querySelectorAll('[data-filter]')]
  const reports = [...feed.querySelectorAll('[data-report-kind]')]
  const emptyFeed = feed.querySelector('[data-empty]')
  const reportPreview = document.getElementById('report-preview')
  const reduceMotion = matchMedia('(prefers-reduced-motion: reduce)')
  let filter = 'All'
  let pageAnimation

  function updateHeader() {
    dashboard.toggleAttribute('data-pinned', header.getBoundingClientRect().top <= 11)
  }

  function showPage(animate = false) {
    const destination = location.hash === '#property-desk-feed' ? '#browse' : location.hash
    const active = navigation.find(link => link.hash === destination) ?? navigation[0]
    const route = active.hash
    const isProfile = route === '#profile'
    const isMyReports = route === '#my-reports'

    for (const link of navigation) {
      if (link === active) link.setAttribute('aria-current', 'page')
      else link.removeAttribute('aria-current')
    }
    profile.hidden = !isProfile
    myReports.hidden = !isMyReports
    hero.hidden = isProfile || isMyReports
    feed.hidden = isProfile || isMyReports

    const isBrowse = route === '#browse'
    const section = isBrowse ? feed : isProfile ? profile : isMyReports ? myReports : hero
    const motionEnabled = animate && !reduceMotion.matches
    pageAnimation?.cancel()
    if (animate) section.querySelector('h1, h3').focus({ preventScroll: true })

    if (isBrowse) {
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
    updateHeader()
  }

  function filterReports() {
    const query = search.value.trim().toLowerCase()
    let visibleCount = 0

    for (const report of reports) {
      const item = report.querySelector('strong').textContent.toLowerCase()
      const place = report.querySelector('small:not([data-status])').textContent.toLowerCase()
      const matchesType = filter === 'All' || report.dataset.reportKind === filter
      report.hidden = !matchesType || !(item.includes(query) || place.includes(query))
      if (!report.hidden) visibleCount++
    }
    emptyFeed.hidden = visibleCount > 0
    emptyFeed.textContent = query || filter !== 'All' ? 'No matching reports.' : 'No campus reports yet.'
  }

  search.addEventListener('input', filterReports)
  for (const option of filters) {
    option.addEventListener('click', () => {
      filter = option.dataset.filter
      for (const button of filters) {
        button.setAttribute('aria-pressed', String(button === option))
      }
      filterReports()
    })
  }

  for (const action of hero.querySelectorAll('[data-kind]')) {
    action.addEventListener('click', () => {
      reportPreview.querySelector('h3').textContent = `Report a ${action.dataset.kind} item`
      for (const input of reportPreview.querySelectorAll('input')) input.value = ''
      reportPreview.showModal()
    })
  }
  reportPreview.querySelector('button').addEventListener('click', () => reportPreview.close())

  dashboard.addEventListener('click', (event) => {
    const link = event.target.closest('a[href^="#"]')
    if (!link || event.button > 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return
    if (!navigation.some(item => item.hash === link.hash)) return

    event.preventDefault()
    if (location.hash !== link.hash) history.pushState(null, '', link.hash)
    showPage(true)
  })
  window.addEventListener('hashchange', () => showPage(true))
  window.addEventListener('scroll', updateHeader, { passive: true })
  window.addEventListener('resize', updateHeader)
  lucide.createIcons({ attrs: { width: 18, height: 18 } })
  showPage()
})()
