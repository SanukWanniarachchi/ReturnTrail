import Icon from './Icon'

export default function Shell({ heading, sub, tiles, onSubmit, children }) {
    return (
    <main className="page">
        <section className="hero">
        <div className="brand">
            <Icon n="logo" className="" /> NSBM ReturnTrail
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