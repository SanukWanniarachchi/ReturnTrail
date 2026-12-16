import { useId } from 'react'

// The ReturnTrail mark: a folded campus map (navy, green, navy) crossed by a winding trail that ends in a spark.
// Colours come from CSS variables (--rt-navy, --rt-green, --rt-trail) so the same drawing works in light and dark.
// The standalone copies are public/logo.svg (light) and public/favicon.svg.
export default function LogoMark({ className = '' }) {
  const clip = `rt-clip-${useId().replace(/:/g, '')}`
  return (
    <svg className={`rt-mark ${className}`.trim()} viewBox="322 286 608 528" role="img" aria-label="ReturnTrail logo">
      <defs>
        <clipPath id={clip}>
          <path d="M335 388L517 298V718L335 800zM517 298L705 390V800L517 718zM705 390L920 298V702L705 800z" />
        </clipPath>
      </defs>
      <g strokeLinejoin="round" strokeWidth="8">
        <path d="M335 388L517 298V718L335 800z" fill="var(--rt-navy, #05304a)" stroke="var(--rt-navy, #05304a)" />
        <path d="M517 298L705 390V800L517 718z" fill="var(--rt-green, #09b27a)" stroke="var(--rt-green, #09b27a)" />
        <path d="M705 390L920 298V702L705 800z" fill="var(--rt-navy, #05304a)" stroke="var(--rt-navy, #05304a)" />
      </g>
      <g clipPath={`url(#${clip})`}>
        <path d="M330 790C392 716 452 674 532 673C588 672 608 640 586 600C568 566 622 556 700 561C762 565 802 540 814 490" fill="none" stroke="var(--rt-trail, #fff)" strokeWidth="34" strokeLinecap="round" />
      </g>
      <path d="M830 378C838 415 858 437 902 446C858 456 840 480 832 518C820 480 800 460 762 450C800 440 822 418 830 378z" fill="var(--rt-trail, #fff)" stroke="var(--rt-trail, #fff)" strokeWidth="6" strokeLinejoin="round" />
    </svg>
  )
}
