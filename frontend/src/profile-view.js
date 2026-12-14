// Shows who is signed in, with account editing, sign in and sign out.
import { request } from './reports-api.js'
import { element, TOKEN_KEY } from './report-views.js'

export const USER_KEY = 'returntrail-user'

// PROPOSED endpoints: they are not in the README yet and the auth service must add them.
//   PATCH /api/auth/me           { displayName } or { studentEmail }
//   PATCH /api/auth/me/password  { currentPassword, newPassword, confirmPassword }
const ACCOUNT_PATH = '/api/auth/me'

function savedUser() {
  try {
    return JSON.parse(sessionStorage.getItem(USER_KEY)) ?? {}
  } catch {
    return {}
  }
}

export function setupProfile() {
  const section = document.querySelector('#profile')
  const name = section.querySelector('[data-profile-name]')
  const studentId = section.querySelector('[data-profile-id]')
  const signIn = section.querySelector('[data-profile-sign-in]')
  const signOut = section.querySelector('[data-profile-sign-out]')
  const settings = section.querySelector('.profile-settings')
  const status = section.querySelector('.profile-status')

  function load() {
    const signedIn = Boolean(sessionStorage.getItem(TOKEN_KEY))
    const user = signedIn ? savedUser() : {}
    name.textContent = signedIn ? user.displayName || 'NSBM student' : 'Not signed in'
    studentId.textContent = user.studentId ? 'Student ID ' + user.studentId : ''
    signIn.hidden = signedIn
    signOut.hidden = !signedIn
    settings.hidden = !signedIn
    if (!signedIn) {
      for (const setting of settings.querySelectorAll('details')) setting.open = false
    }
  }

  function forgetSession(message) {
    sessionStorage.removeItem(TOKEN_KEY)
    sessionStorage.removeItem(USER_KEY)
    load()
    status.textContent = message
  }

  // A failed save can mean an expired session, or an endpoint that does not exist yet.
  async function explain(error) {
    if (error.status === 400 || error.status === 409) return error.message
    try {
      await request('/api/reports/mine', { token: sessionStorage.getItem(TOKEN_KEY) })
    } catch (check) {
      if (check.status === 401) {
        forgetSession('Your session expired. Sign in again.')
        return ''
      }
    }
    return 'Saving this is not available yet.'
  }

  for (const form of settings.querySelectorAll('form')) {
    const kind = form.dataset.profileForm
    const setting = form.closest('details')
    const fields = form.elements
    const submit = form.querySelector('[type="submit"]')
    const note = element('p', '', 'form-status')
    note.setAttribute('role', 'alert')
    note.hidden = true
    form.querySelector('.profile-actions').before(note)

    setting.addEventListener('toggle', () => {
      form.reset()
      note.hidden = true
      if (setting.open && kind === 'name') fields.displayName.value = savedUser().displayName ?? ''
    })
    form.querySelector('[data-profile-cancel]').addEventListener('click', () => {
      setting.open = false
      setting.querySelector('summary').focus()
    })
    form.addEventListener('input', () => {
      if (fields.confirmPassword) fields.confirmPassword.setCustomValidity('')
      note.hidden = true
      status.textContent = ''
    })

    form.addEventListener('submit', async event => {
      event.preventDefault()
      const data = Object.fromEntries(new FormData(form))
      if (kind === 'password' && data.newPassword !== data.confirmPassword) {
        fields.confirmPassword.setCustomValidity('The new passwords must match.')
        fields.confirmPassword.reportValidity()
        return
      }
      if (kind === 'name') {
        data.displayName = data.displayName.trim()
        if (!data.displayName) return
      }
      submit.disabled = true
      try {
        await request(kind === 'password' ? ACCOUNT_PATH + '/password' : ACCOUNT_PATH, {
          method: 'PATCH', token: sessionStorage.getItem(TOKEN_KEY), json: data,
        })
        if (kind === 'name') {
          sessionStorage.setItem(USER_KEY, JSON.stringify({ ...savedUser(), displayName: data.displayName }))
          load()
        }
        setting.open = false
        status.textContent = { name: 'Name updated.', email: 'Email updated.', password: 'Password changed.' }[kind]
      } catch (error) {
        note.textContent = await explain(error)
        note.hidden = !note.textContent
      } finally {
        submit.disabled = false
      }
    })
  }

  signIn.addEventListener('click', () => {
    status.textContent = ''
    document.querySelector('#report-auth').showModal()
  })
  signOut.addEventListener('click', () => forgetSession('You are signed out.'))
  window.addEventListener('returntrail:signed-in', () => {
    status.textContent = ''
    load()
  })

  return { load }
}
