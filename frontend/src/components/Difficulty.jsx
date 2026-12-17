const LEVELS = { Easy: 1, Medium: 2, Hard: 3 }

/** Three pips filled by level, plus the word, so colour is never the only signal. */
export default function Difficulty({ level }) {
  const n = LEVELS[level] ?? 0
  return (
    <span className="difficulty">
      <span className="pips" aria-hidden="true">
        {[1, 2, 3].map((i) => (
          <span key={i} className={i <= n ? 'pip on' : 'pip'} />
        ))}
      </span>
      {level}
    </span>
  )
}
