import { useState } from 'react'
import { ExternalLink, Flag } from 'lucide-react'
import { usePlan } from '../plan.jsx'
import { formatLong, formatMedium } from '../date.js'
import ItemEditor from '../components/ItemEditor.jsx'
import Drawer from '../components/Drawer.jsx'
import Wall from '../components/Wall.jsx'
import KeyTag from '../components/KeyTag.jsx'
import Difficulty from '../components/Difficulty.jsx'
import ProgressBar from '../components/ProgressBar.jsx'
import { Empty } from '../components/States.jsx'

export default function Today() {
  const { today, todayData: t, roadmap, stats } = usePlan()
  const [openKey, setOpenKey] = useState(null)
  const open = openKey && roadmap.find((d) => d.itemKey === openKey)

  const slot = roadmap.find((d) => d.date === today)
  const dayLine = slot
    ? `Day ${slot.dayNumber} of ${roadmap.length}`
    : today < t.startDate
      ? `Starts ${formatMedium(t.startDate)}`
      : 'Plan finished'

  const isRevisionDay = Boolean(t.revisionDay)
  // On a Sunday the revision list leads. Any unfinished questions still wait below as catch-up.
  const catchUp = isRevisionDay ? [t.focus, ...t.overdue].filter(Boolean) : t.overdue
  const allDone = t.questionsDone === t.questionsTotal

  return (
    <div className="page">
      <header className="page-head">
        <h1>Today</h1>
        <p className="muted">
          {formatLong(today)}. {dayLine}
        </p>
      </header>

      {isRevisionDay ? (
        <Revision t={t} onOpen={setOpenKey} />
      ) : t.focus ? (
        <section className="hero" aria-label="Today’s question">
          <FocusNote focus={t.focus} today={today} startDate={t.startDate} />
          <ItemEditor key={t.focus.itemKey} day={t.focus} variant="hero" />
        </section>
      ) : (
        <Empty title={allDone ? 'All 312 questions are done' : 'Nothing scheduled today'}>
          {allDone
            ? 'You finished the plan. Open Progress to see the whole wall, or Roadmap to revisit any question.'
            : `Your plan ran from ${formatMedium(t.startDate)} to ${formatMedium(t.endDate)}. Open Roadmap to see what is left.`}
        </Empty>
      )}

      <section className="stats" aria-label="Summary">
        <div className="stat">
          <span className="stat-label">Streak</span>
          <span className="stat-figure">
            {t.streak.current} {t.streak.current === 1 ? 'day' : 'days'}
          </span>
          <span className="stat-sub">Longest {t.streak.longest}</span>
        </div>
        <div className="stat">
          <span className="stat-label">Questions done</span>
          <span className="stat-figure">
            {t.questionsDone} <span className="stat-of">of {t.questionsTotal}</span>
          </span>
          <ProgressBar done={t.questionsDone} total={t.questionsTotal} label="Questions done" />
        </div>
        <div className="stat">
          <span className="stat-label">Revision days</span>
          <span className="stat-figure">
            {stats?.revisionsDone ?? 0} <span className="stat-of">of {stats?.revisionDaysTotal ?? 53}</span>
          </span>
          <span className="stat-sub">Every Sunday</span>
        </div>
      </section>

      {!isRevisionDay && t.focus?.progress.done && t.upNext.length > 0 && (
        <section className="block" aria-labelledby="next-h">
          <h2 id="next-h" className="block-title">Next up</h2>
          <p className="muted block-note">Working ahead is fine. Tomorrow starts from the first question you haven’t done.</p>
          <ul className="rows">
            {t.upNext.map((d) => (
              <li key={d.itemKey}>
                <button className="row row-simple" onClick={() => setOpenKey(d.itemKey)}>
                  <KeyTag>{d.itemKey}</KeyTag>
                  <span className="row-title">{d.question.title}</span>
                  <Difficulty level={d.question.difficulty} />
                  <span className="row-date">{d.question.topic}</span>
                </button>
              </li>
            ))}
          </ul>
        </section>
      )}

      {catchUp.length > 0 && (
        <section className="block" aria-labelledby="catchup-h">
          <h2 id="catchup-h" className="block-title">
            Catch-up <span className="count">{catchUp.length}</span>
          </h2>
          <ul className="rows">
            {catchUp.map((d) => (
              <li key={d.itemKey}>
                <button className="row row-simple" onClick={() => setOpenKey(d.itemKey)}>
                  <KeyTag>{d.itemKey}</KeyTag>
                  <span className="row-title">{d.question.title}</span>
                  <Difficulty level={d.question.difficulty} />
                  <span className={d.date < today ? 'row-date overdue' : 'row-date'}>
                    {d.date < today ? `Due ${formatMedium(d.date)}` : 'Due today'}
                  </span>
                </button>
              </li>
            ))}
          </ul>
        </section>
      )}

      <section className="block" aria-labelledby="wall-h">
        <h2 id="wall-h" className="block-title">Your 365 days</h2>
        <Wall days={roadmap} size="sm" onSelect={(d) => setOpenKey(d.itemKey)} selectedKey={openKey} />
      </section>

      {open && (
        <Drawer title={open.question ? open.question.title : 'Revision day'} onClose={() => setOpenKey(null)}>
          <ItemEditor key={open.itemKey} day={open} />
        </Drawer>
      )}
    </div>
  )
}

function FocusNote({ focus, today, startDate }) {
  if (focus.date < today) {
    return (
      <p className="hero-note">
        This was due {formatMedium(focus.date)}. Finish it first, then the rest of the catch-up list follows.
      </p>
    )
  }
  if (focus.date > today) {
    if (today < startDate) {
      return <p className="hero-note">Your plan starts {formatMedium(startDate)}. You can start early.</p>
    }
    return <p className="hero-note">You’re ahead of plan. This is the next question you haven’t done.</p>
  }
  return null
}

function Revision({ t, onOpen }) {
  return (
    <>
      <section className="block revision" aria-labelledby="rev-h">
        <h2 id="rev-h" className="block-title">
          Revision day <KeyTag>{t.revisionDay.itemKey}</KeyTag>
        </h2>
        {t.revisionItems.length === 0 ? (
          <Empty title="Nothing to revise yet">
            Flag a question as “needs revision” when you finish it, and it will show up here on Sundays. Questions from
            the past week appear automatically.
          </Empty>
        ) : (
          <ul className="rows">
            {t.revisionItems.map((d) => (
              <li key={d.itemKey} className="row-wrap">
                <button className="row row-simple" onClick={() => onOpen(d.itemKey)}>
                  <KeyTag>{d.itemKey}</KeyTag>
                  <span className="row-title">{d.question.title}</span>
                  <Difficulty level={d.question.difficulty} />
                  {d.progress.needsRevision ? (
                    <span className="flagged"><Flag size={14} strokeWidth={1.5} aria-hidden="true" /> Needs revision</span>
                  ) : (
                    <span className="muted">Done {formatMedium(d.progress.completedOn)}</span>
                  )}
                </button>
                <a
                  className="icon-btn"
                  href={d.question.url}
                  target="_blank"
                  rel="noopener noreferrer"
                  aria-label={`Open ${d.question.title} on LeetCode (opens in a new tab)`}
                >
                  <ExternalLink size={16} strokeWidth={1.5} />
                </a>
              </li>
            ))}
          </ul>
        )}
      </section>
      <section className="block" aria-label="Finish revision day">
        <ItemEditor key={t.revisionDay.itemKey} day={t.revisionDay} variant="panel" />
      </section>
    </>
  )
}
