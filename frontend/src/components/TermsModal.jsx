import { useEffect, useRef } from 'react'

const sections = [
    { title: '1. Who can use ReturnTrail', text: 'ReturnTrail is for NSBM students and staff. You must register with your own NSBM Student ID and student email.' },
    { title: '2. Reporting items', text: 'Only report items you have really lost or found. Give honest, accurate descriptions and do not post false or misleading reports.' },
    { title: '3. Verifying ownership', text: 'To claim an item you may be asked to describe details only the owner would know. Items are returned only after ownership is confirmed.' },
    { title: '4. Your information', text: 'Your name, Student ID and email are used only to run ReturnTrail and to help return items. They are not sold or shared outside NSBM.' },
    { title: '5. Respectful use', text: 'Do not post offensive content, harass other users, or use the service for anything other than recovering lost belongings.' },
    { title: '6. Accounts', text: 'Keep your password private. You are responsible for activity on your account. Accounts that break these terms may be removed.' },
    { title: '7. Changes', text: 'These terms may be updated from time to time. Continuing to use ReturnTrail means you accept the latest version.' },
]

export default function TermsModal({ open, onClose, onAccept }) {
    const closeRef = useRef(null)

    useEffect(() => {
    if (!open) return
    const onKey = (e) => e.key === 'Escape' && onClose()
    document.addEventListener('keydown', onKey)
    document.body.style.overflow = 'hidden'
    closeRef.current?.focus()
    return () => {
        document.removeEventListener('keydown', onKey)
        document.body.style.overflow = ''
    }
    }, [open, onClose])

    if (!open) return null

    return (
    <div className="modal-backdrop" onClick={onClose}>
        <div
        className="modal"
        role="dialog"
        aria-modal="true"
        aria-labelledby="terms-title"
        onClick={(e) => e.stopPropagation()}
        >
        <div className="modal-head">
            <h2 id="terms-title">Terms &amp; Conditions</h2>
            <button ref={closeRef} type="button" className="modal-x" aria-label="Close" onClick={onClose}>
            ×
            </button>
        </div>

        <div className="modal-body">
            {sections.map((s) => (
            <section key={s.title}>
                <h3>{s.title}</h3>
                <p>{s.text}</p>
            </section>
            ))}
        </div>

        <div className="modal-foot">
            <button type="button" className="btn ghost" onClick={onClose}>Close</button>
            <button type="button" className="btn primary" onClick={onAccept}>I Agree</button>
        </div>
        </div>
    </div>
    )
}