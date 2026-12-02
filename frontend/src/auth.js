const KEY = 'rt-users'
const getUsers = () => JSON.parse(localStorage.getItem(KEY) || '[]')

export function registerUser({ fullName, studentId, email, password }) {
    const users = getUsers()
    if (users.some((u) => u.studentId === studentId || u.email === email))
    return { ok: false, error: 'That Student ID or email is already registered.' }
    if (password.length < 8)
    return { ok: false, error: 'Use a password with at least 8 characters.' }
    users.push({ fullName, studentId, email, password })
    localStorage.setItem(KEY, JSON.stringify(users))
    return { ok: true }
}

export function loginUser(studentId, password) {
    const user = getUsers().find((u) => u.studentId === studentId && u.password === password)
    if (!user) return { ok: false, error: 'Student ID or password is incorrect.' }
    localStorage.setItem('rt-session', JSON.stringify({ name: user.fullName, studentId }))
    return { ok: true, name: user.fullName }
}

export function verifyUser(studentId, email) {
    const found = getUsers().some(
    (u) => u.studentId === studentId.trim() && u.email.toLowerCase() === email.trim().toLowerCase()
    )
    return found
    ? { ok: true }
    : { ok: false, error: 'No account matches that Student ID and email.' }
}

export function resetPassword(studentId, password) {
    if (password.length < 8)
    return { ok: false, error: 'Use a password with at least 8 characters.' }
    const users = getUsers()
    const user = users.find((u) => u.studentId === studentId)
    if (!user) return { ok: false, error: 'Account not found.' }
    user.password = password
    localStorage.setItem(KEY, JSON.stringify(users))
    return { ok: true }
}