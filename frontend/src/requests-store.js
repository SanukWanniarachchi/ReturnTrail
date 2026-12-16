// Each student's list of contact requests, kept in this browser (the README has no "my requests" endpoint).

// The account id is only used to keep each student's saved request list apart.
function accountId(token) {
  try {
    return JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/'))).sub
  } catch {
    return 'unknown'
  }
}

export function savedRequests(token) {
  try {
    return JSON.parse(localStorage.getItem('returntrail-requests:' + accountId(token))) ?? []
  } catch {
    return []
  }
}

export function saveRequest(token, entry) {
  const others = savedRequests(token).filter(item => item.id !== entry.id)
  try {
    localStorage.setItem('returntrail-requests:' + accountId(token), JSON.stringify([entry, ...others]))
  } catch {}
}
