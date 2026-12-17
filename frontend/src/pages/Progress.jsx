import { useState } from 'react'
import { usePlan } from '../plan.jsx'
import { formatMedium } from '../date.js'
import Wall from '../components/Wall.jsx'
import Drawer from '../components/Drawer.jsx'
import ItemEditor from '../components/ItemEditor.jsx'
import ProgressBar from '../components/ProgressBar.jsx'
import KeyTag from '../components/KeyTag.jsx'
import Difficulty from '../components/Difficulty.jsx'
import { Empty } from '../components/States.jsx'

function Breakdown({ title, items, labelOf }) {
  return (
    <section className="block" aria-label={title}>
      <h2 className="block-title">{title}</h2>
      <ul className="meter-list">
        {items.map((i) => (
          <li key={i.name ?? i.phaseNumber} className="meter">
            <span className="meter-name">{labelOf ? labelOf(i) : i.name}</span>
            <ProgressBar done={i.done} total={i.total} label={`${labelOf ? labelOf(i) : i.name}: ${i.done} of ${i.total}`} />
            <span className="meter-count">
              {i.done} / {i.total}
            </span>
          </li>
        ))}
      </ul>
    </section>
  )
}

export default function Progress() {
  const { roadmap, stats } = usePlan()
  const [openKey, setOpenKey] = useState(null)
  const open = openKey && roadmap.find((d) => d.itemKey === openKey)
  if (!stats) return null

  const activeDays = Object.keys(stats.heatmap).length
  const best = Math.max(0, ...Object.values(stats.heatmap))

  return (
    <div className="page">
      <header className="page-head">
        <h1>Progress</h1>
        <p className="muted">
          {stats.totalDone} of {stats.totalQuestions} questions done, {stats.revisionsDone} of {stats.revisionDaysTotal} revision days
        </p>
      </header>

      <section className="stats" aria-label="Summary">
        <div className="stat">
          <span className="stat-label">Current streak</span>
          <span className="stat-figure">{stats.currentStreak} {stats.currentStreak === 1 ? 'day' : 'days'}</span>
        </div>
        <div className="stat">
          <span className="stat-label">Longest streak</span>
          <span className="stat-figure">{stats.longestStreak} {stats.longestStreak === 1 ? 'day' : 'days'}</span>
        </div>
        <div className="stat">
          <span className="stat-label">Days with a solve</span>
          <span className="stat-figure">{activeDays}</span>
          <span className="stat-sub">{best > 1 ? `Most in one day: ${best}` : 'Aim for one a day'}</span>
        </div>
      </section>

      <section className="block wall-block" aria-labelledby="wall-h">
        <h2 id="wall-h" className="block-title">The 365 days</h2>
        <Wall days={roadmap} size="lg" onSelect={(d) => setOpenKey(d.itemKey)} selectedKey={openKey} />
      </section>

      <div className="two-col">
        <Breakdown title="By topic" items={stats.byPhase} />
        <div className="stack">
          <Breakdown title="By difficulty" items={stats.byDifficulty} />
          <details className="block pattern-details">
            <summary>By pattern ({stats.byTopic.length})</summary>
            <Breakdown title="By pattern" items={stats.byTopic} />
          </details>
        </div>
      </div>

      <section className="block" aria-labelledby="rev-h">
        <h2 id="rev-h" className="block-title">
          Needs revision <span className="count">{stats.needsRevision.length}</span>
        </h2>
        {stats.needsRevision.length === 0 ? (
          <Empty title="Nothing flagged">
            Turn on “Needs revision” on any question and it will be listed here and on your Sunday revision day.
          </Empty>
        ) : (
          <ul className="rows">
            {stats.needsRevision.map((d) => (
              <li key={d.itemKey}>
                <button className="row row-simple" onClick={() => setOpenKey(d.itemKey)}>
                  <KeyTag>{d.itemKey}</KeyTag>
                  <span className="row-title">{d.question.title}</span>
                  <Difficulty level={d.question.difficulty} />
                  <span className="row-date">{d.progress.done ? `Done ${formatMedium(d.progress.completedOn)}` : 'Not done'}</span>
                </button>
              </li>
            ))}
          </ul>
        )}
      </section>

      {open && (
        <Drawer title={open.question ? open.question.title : 'Revision day'} onClose={() => setOpenKey(null)}>
          <ItemEditor key={open.itemKey} day={open} />
        </Drawer>
      )}
    </div>
  )
}
