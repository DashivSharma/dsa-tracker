// All dates in the app are plain YYYY-MM-DD strings in the user's local time zone.
// The client decides what "today" is and sends it to the API, so the server never guesses.

const pad = (n) => String(n).padStart(2, '0')

export function localDate(d = new Date()) {
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

/** Parses YYYY-MM-DD as a local date (new Date('2026-12-16') would be UTC and can land on the wrong day). */
export function parseISO(iso) {
  const [y, m, d] = iso.split('-').map(Number)
  return new Date(y, m - 1, d)
}

const fmt = (opts) => new Intl.DateTimeFormat('en-GB', opts)
const long = fmt({ weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })
const medium = fmt({ weekday: 'short', day: 'numeric', month: 'short' })
const short = fmt({ day: 'numeric', month: 'short' })
const month = fmt({ month: 'short' })

export const formatLong = (iso) => long.format(parseISO(iso))
export const formatMedium = (iso) => medium.format(parseISO(iso))
export const formatShort = (iso) => short.format(parseISO(iso))
export const monthName = (iso) => month.format(parseISO(iso))

/** 0 = Monday … 6 = Sunday */
export const mondayIndex = (iso) => (parseISO(iso).getDay() + 6) % 7
