const KEY = 'dsa.theme'

export const getTheme = () => {
  const t = localStorage.getItem(KEY)
  return t === 'light' || t === 'dark' ? t : 'system'
}

/** @param {'system'|'light'|'dark'} theme */
export function setTheme(theme) {
  if (theme === 'light' || theme === 'dark') {
    localStorage.setItem(KEY, theme)
    document.documentElement.dataset.theme = theme
  } else {
    localStorage.removeItem(KEY)
    delete document.documentElement.dataset.theme
  }
}
