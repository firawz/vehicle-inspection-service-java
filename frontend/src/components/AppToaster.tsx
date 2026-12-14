import { useSyncExternalStore } from 'react'
import { Toaster } from 'sonner'

// Same breakpoints as Tailwind `lg` (sticky side panel instead of the bottom bar) and `md` (bar in one row).
const lg = window.matchMedia('(min-width: 64rem)')
const md = window.matchMedia('(min-width: 48rem)')

function subscribe(onChange: () => void) {
  lg.addEventListener('change', onChange)
  md.addEventListener('change', onChange)
  return () => {
    lg.removeEventListener('change', onChange)
    md.removeEventListener('change', onChange)
  }
}

const layout = (): 'lg' | 'md' | 'sm' => (lg.matches ? 'lg' : md.matches ? 'md' : 'sm')

// Desktop: bottom right, clear of the checklist's first rows. Below lg: above the fixed actions bar.
const BAR_OFFSET = { md: '5.5rem', sm: '10rem' } as const

export function AppToaster() {
  const current = useSyncExternalStore(subscribe, layout)
  const offset = current === 'lg' ? undefined : { bottom: BAR_OFFSET[current] }
  return (
    <Toaster
      position={current === 'lg' ? 'bottom-right' : 'bottom-center'}
      offset={offset}
      mobileOffset={offset}
      closeButton
      style={{ fontFamily: 'var(--font-sans)' }}
    />
  )
}
