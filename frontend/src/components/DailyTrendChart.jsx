import { useState } from 'react'

// Pass/Fail/Error là trạng thái → dùng bảng màu status (không dùng màu series),
// luôn đi kèm nhãn chữ trong legend + tooltip để không phụ thuộc vào màu.
export const SERIES = [
  { key: 'passed', label: 'Passed', color: '#0aac23' },
  { key: 'failed', label: 'Failed', color: '#dc3c3d' },
  { key: 'error', label: 'Error', color: '#fbb315' },
]

const H = 200
const PAD = { top: 12, right: 8, bottom: 24, left: 32 }
const GAP = 2 // khe trắng giữa các segment chồng nhau
const RADIUS = 4

function niceMax(v) {
  if (v <= 4) return 4
  const pow = 10 ** Math.floor(Math.log10(v))
  const step = [1, 2, 2.5, 5, 10].map((m) => m * pow).find((s) => v / s <= 4)
  return Math.ceil(v / step) * step
}

/** Hình chữ nhật chỉ bo tròn 2 góc trên (đầu dữ liệu), đáy vuông bám baseline. */
function topRoundedRect(x, y, w, h, r) {
  const rr = Math.min(r, h, w / 2)
  return `M${x},${y + h}V${y + rr}Q${x},${y} ${x + rr},${y}H${x + w - rr}Q${x + w},${y} ${x + w},${y + rr}V${y + h}Z`
}

const fmtDay = (iso) => {
  const [, m, d] = iso.split('-')
  return `${d}/${m}`
}

export default function DailyTrendChart({ data }) {
  const [hover, setHover] = useState(null)
  const W = 720
  const innerW = W - PAD.left - PAD.right
  const innerH = H - PAD.top - PAD.bottom
  const totals = data.map((d) => d.passed + d.failed + d.error)
  const max = niceMax(Math.max(0, ...totals))
  const ticks = [0, max / 4, max / 2, (3 * max) / 4, max]
  const slot = innerW / Math.max(data.length, 1)
  const barW = Math.min(28, slot * 0.6)
  const y = (v) => PAD.top + innerH - (v / max) * innerH
  const labelEvery = data.length > 16 ? Math.ceil(data.length / 8) : data.length > 10 ? 2 : 1

  return (
    <div className="relative">
      <svg viewBox={`0 0 ${W} ${H}`} className="w-full" role="img"
        aria-label="Số run Passed, Failed, Error theo ngày">
        {ticks.map((t) => (
          <g key={t}>
            <line x1={PAD.left} x2={W - PAD.right} y1={y(t)} y2={y(t)}
              stroke={t === 0 ? '#c2c2c2' : '#e7e7e7'} strokeWidth="1" />
            <text x={PAD.left - 6} y={y(t)} dy="0.32em" textAnchor="end" className="fill-slate-500 text-[10px]">
              {Number.isInteger(t) ? t : t.toFixed(1)}
            </text>
          </g>
        ))}
        {data.map((d, i) => {
          const cx = PAD.left + slot * i + slot / 2
          const x = cx - barW / 2
          const present = SERIES.filter((s) => d[s.key] > 0)
          let acc = 0
          return (
            <g key={d.date} opacity={hover === null || hover === i ? 1 : 0.45}>
              {present.map((s, idx) => {
                const y0 = y(acc)
                acc += d[s.key]
                const y1 = y(acc)
                const isTop = idx === present.length - 1
                // chừa khe GAP phía trên mỗi segment (trừ segment trên cùng)
                const top = isTop ? y1 : y1 + GAP
                const h = Math.max(0, y0 - top)
                return isTop
                  ? <path key={s.key} d={topRoundedRect(x, top, barW, h, RADIUS)} fill={s.color} />
                  : <rect key={s.key} x={x} y={top} width={barW} height={h} fill={s.color} />
              })}
              {i % labelEvery === 0 && (
                <text x={cx} y={H - 6} textAnchor="middle" className="fill-slate-500 text-[10px]">{fmtDay(d.date)}</text>
              )}
              {/* vùng hover rộng hơn cột để dễ trỏ chuột */}
              <rect x={PAD.left + slot * i} y={PAD.top} width={slot} height={innerH} fill="transparent"
                onMouseEnter={() => setHover(i)} onMouseLeave={() => setHover(null)} />
            </g>
          )
        })}
      </svg>
      {hover !== null && (
        <div className="pointer-events-none absolute top-0 z-10 rounded-md border border-slate-200 bg-white px-3 py-2 text-xs shadow-lg"
          style={{
            left: `${((PAD.left + slot * hover + slot / 2) / W) * 100}%`,
            transform: hover > data.length / 2 ? 'translateX(calc(-100% - 12px))' : 'translateX(12px)',
          }}>
          <div className="mb-1 font-semibold text-slate-700">{fmtDay(data[hover].date)}</div>
          {SERIES.map((s) => (
            <div key={s.key} className="flex items-center gap-2 text-slate-600">
              <span className="inline-block h-2 w-2 rounded-sm" style={{ background: s.color }} />
              <span className="w-12">{s.label}</span>
              <span className="ml-auto font-semibold text-slate-800">{data[hover][s.key]}</span>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}

export function Legend() {
  return (
    <div className="flex gap-4 text-xs text-slate-600">
      {SERIES.map((s) => (
        <span key={s.key} className="flex items-center gap-1.5">
          <span className="inline-block h-2.5 w-2.5 rounded-sm" style={{ background: s.color }} />
          {s.label}
        </span>
      ))}
    </div>
  )
}
