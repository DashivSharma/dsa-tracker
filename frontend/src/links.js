// Where "open this question" sends you. The URL comes from the question itself (questions.csv),
// so a premium problem can point at GeeksforGeeks or another free site without touching this file.

const SITES = [
  ['leetcode.com', 'LeetCode'],
  ['cses.fi', 'CSES'],
  ['geeksforgeeks.org', 'GeeksforGeeks'],
  ['codeforces.com', 'Codeforces'],
]

export function siteName(url) {
  const host = new URL(url).hostname
  return SITES.find(([h]) => host === h || host.endsWith(`.${h}`))?.[1] ?? host
}

export function practiceLinks(question) {
  const site = siteName(question.url)
  return [{ id: 'problem', label: `Open on ${site}`, site, href: question.url }]
}
