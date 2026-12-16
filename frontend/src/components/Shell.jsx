import Icon from './Icon'
import LogoMark from './LogoMark'

export default function Shell({ heading, sub, tiles, onSubmit, children }) {
    return (
    <main className="page">
        <section className="hero">
        <div className="brand">
            <LogoMark /> <span className="wordmark">Return<b>Trail</b><small>NSBM Campus</small></span>
        </div>
        <h1>{heading}</h1>
        <p>{sub}</p>
        <div className="tiles">
            {tiles.map((t) => (
            <div className="tile" key={t.icon}>
                <Icon n={t.icon} className="" />
                {t.label}
                {t.small && <small>{t.small}</small>}
            </div>
            ))}
        </div>
        </section>
        <form className="card" onSubmit={onSubmit} noValidate>
        {children}
        </form>
    </main>
    )
}