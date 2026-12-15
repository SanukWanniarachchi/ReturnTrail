// Who is signed in. The keys are shared with the login page, so do not rename them alone.
import { useEffect, useState } from 'react'

export const TOKEN_KEY = 'returntrail-access-token'
export const USER_KEY = 'returntrail-user'
export const SIGNED_IN = 'returntrail:signed-in'
export const SIGNED_OUT = 'returntrail:signed-out'

export const getToken = () => sessionStorage.getItem(TOKEN_KEY)

export function getUser() {
  try {
    return JSON.parse(sessionStorage.getItem(USER_KEY)) ?? {}
  } catch {
    return {}
  }
}

export function saveSession(token, user) {
  sessionStorage.setItem(TOKEN_KEY, token)
  sessionStorage.setItem(USER_KEY, JSON.stringify(user))
  window.dispatchEvent(new CustomEvent(SIGNED_IN))
}

export function saveUser(user) {
  sessionStorage.setItem(USER_KEY, JSON.stringify(user))
}

export function clearSession() {
  sessionStorage.removeItem(TOKEN_KEY)
  sessionStorage.removeItem(USER_KEY)
  window.dispatchEvent(new CustomEvent(SIGNED_OUT))
}

// The current token, kept up to date when someone signs in or out.
export function useToken() {
  const [token, setToken] = useState(getToken)
  useEffect(() => {
    const update = () => setToken(getToken())
    window.addEventListener(SIGNED_IN, update)
    window.addEventListener(SIGNED_OUT, update)
    return () => {
      window.removeEventListener(SIGNED_IN, update)
      window.removeEventListener(SIGNED_OUT, update)
    }
  }, [])
  return token
}
