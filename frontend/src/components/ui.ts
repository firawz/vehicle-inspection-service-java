// Shared Tailwind class lists for the controls used on several screens.

const buttonBase =
  'inline-flex h-11 shrink-0 items-center justify-center gap-2 rounded-md px-4 text-sm font-medium whitespace-nowrap transition-colors disabled:cursor-not-allowed disabled:opacity-50 lg:h-10'

export const buttonPrimary = `${buttonBase} bg-zinc-900 text-white hover:bg-zinc-800 active:bg-zinc-950`

export const buttonSecondary = `${buttonBase} border border-zinc-300 bg-white text-zinc-900 shadow-xs hover:bg-zinc-50 active:bg-zinc-100`

// Quiet text action inside a row; 44 px tall for touch.
export const textAction =
  'inline-flex min-h-11 items-center rounded-md px-2 text-sm text-zinc-600 underline-offset-4 transition-colors hover:text-zinc-950 hover:underline'

// 16 px text below sm keeps iOS from zooming into a focused field.
export const input =
  'block w-full min-w-0 rounded-md border border-zinc-300 bg-white px-3 py-2 text-base text-zinc-950 shadow-xs transition-colors placeholder:text-zinc-500 disabled:cursor-not-allowed disabled:bg-zinc-100 disabled:text-zinc-600 aria-[invalid=true]:border-red-600 aria-[invalid=true]:ring-1 aria-[invalid=true]:ring-red-600 sm:text-sm'

export const fieldLabel = 'text-sm font-medium text-zinc-900'

export const hint = 'text-xs text-zinc-600'

export const fieldError = 'space-y-0.5 text-sm font-medium text-red-600'
