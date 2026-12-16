const TOKEN_KEY = 'returntrail-access-token'

// Remove the old fake accounts (plain-text passwords) left in the browser
localStorage.removeItem('rt-users')
localStorage.removeItem('rt-session')

async function request(path, body) {
    try {
    const res = await fetch(path, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body),
    })
    const data = await res.json().catch(() => ({})) // error bodies may be empty
    return { ok: res.ok, status: res.status, data }
    } catch {
    return { ok: false, status: 0, data: { message: 'Cannot reach the server.' } }
    }
}

// Server errors look like { code, message, fieldErrors: { field: "text" } }
export function errorText(data, fallback = 'Something went wrong.') {
    const details = data?.fieldErrors ? Object.values(data.fieldErrors).map(String) : []
    return details.length ? details.join(' ') : data?.message || fallback
}

export async function registerUser({
    fullName,
    studentId,
    email,
    password,
    confirmPassword,
    termsAccepted,
}) {
    return request('/api/auth/register', {
        studentId,
        displayName: fullName,
        studentEmail: email,
        password,
        confirmPassword,
        termsAccepted,
    })
}



export async function loginUser(studentId, password) {
    const r = await request('/api/auth/login', { studentId, password })

    if (r.ok) {
        if (!r.data.accessToken) {
            return {
                ok: false,
                status: r.status,
                data: { message: 'Signed in, but no token was returned.' }
            }
        }

        sessionStorage.setItem(TOKEN_KEY, r.data.accessToken)

        sessionStorage.setItem('returntrail-user', JSON.stringify({
            displayName: r.data.user?.displayName,
            studentId,
        }))
    }

    return r
}


export const logout = () => sessionStorage.removeItem(TOKEN_KEY)
export const getToken = () => sessionStorage.getItem(TOKEN_KEY)

export const forgotPassword = (studentId) =>
    request('/api/auth/forgot-password', { studentId })
export const verifyResetOtp = (studentId, otp) =>
    request('/api/auth/verify-reset-otp', { studentId, otp })
export const resetPassword = ({ resetToken, newPassword, confirmPassword }) =>
    request('/api/auth/reset-password', { resetToken, newPassword, confirmPassword })