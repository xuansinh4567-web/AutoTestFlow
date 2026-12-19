export const ACTIONS = ['NAVIGATE', 'CLICK', 'TYPE', 'CLEAR', 'ASSERT_TEXT', 'ASSERT_TITLE', 'ASSERT_VISIBLE', 'ASSERT_URL', 'WAIT', 'SCREENSHOT']
export const LOCATORS = ['CSS', 'XPATH', 'ID', 'NAME', 'LINK_TEXT']

// Trường nào được dùng cho từng action — ẩn ô không cần để form gọn.
// timeout: action có chờ phần tử/điều kiện → cho đặt thời gian chờ riêng (để trống = mặc định của server).
const OPTIONAL_TIMEOUT = 'Timeout (ms)'
const FIELDS = {
  NAVIGATE: { input: 'URL đầy đủ, hoặc /đường-dẫn nối sau Base URL của project (vd. /login)' },
  CLICK: { locator: true, timeout: OPTIONAL_TIMEOUT },
  TYPE: { locator: true, input: 'Giá trị nhập', timeout: OPTIONAL_TIMEOUT },
  CLEAR: { locator: true, timeout: OPTIONAL_TIMEOUT },
  ASSERT_TEXT: { locator: true, expected: 'Text mong đợi', timeout: OPTIONAL_TIMEOUT },
  ASSERT_TITLE: { expected: 'Title chứa', timeout: OPTIONAL_TIMEOUT },
  ASSERT_VISIBLE: { locator: true, timeout: OPTIONAL_TIMEOUT },
  ASSERT_URL: { expected: 'URL chứa', timeout: OPTIONAL_TIMEOUT },
  WAIT: { locator: true, timeout: 'Chờ (ms)' },
  SCREENSHOT: {},
}

export const emptyStep = () => ({
  action: 'NAVIGATE', locatorType: 'CSS', locatorValue: '', inputValue: '', expectedValue: '', timeoutMs: '',
})

export default function StepEditor({ steps, onChange }) {
  const update = (i, patch) => onChange(steps.map((s, idx) => (idx === i ? { ...s, ...patch } : s)))
  const remove = (i) => onChange(steps.filter((_, idx) => idx !== i))
  const move = (i, d) => {
    const j = i + d
    if (j < 0 || j >= steps.length) return
    const next = [...steps]
    ;[next[i], next[j]] = [next[j], next[i]]
    onChange(next)
  }

  return (
    <div className="space-y-2">
      {steps.map((s, i) => {
        const f = FIELDS[s.action] ?? {}
        return (
          <div key={i} className="flex flex-wrap items-start gap-2 rounded-md border border-slate-200 bg-slate-50 p-2">
            <span className="mt-1.5 w-6 text-right text-xs font-semibold text-slate-400">{i + 1}</span>
            <select className="input w-40" value={s.action} onChange={(e) => update(i, { action: e.target.value })}>
              {ACTIONS.map((a) => <option key={a}>{a}</option>)}
            </select>
            {f.locator && (
              <>
                <select className="input w-28" value={s.locatorType ?? 'CSS'}
                  onChange={(e) => update(i, { locatorType: e.target.value })}>
                  {LOCATORS.map((l) => <option key={l}>{l}</option>)}
                </select>
                <input className="input min-w-40 flex-1"
                  placeholder={s.action === 'WAIT' ? 'Locator (tùy chọn)' : 'Locator, vd. #username'}
                  value={s.locatorValue ?? ''} onChange={(e) => update(i, { locatorValue: e.target.value })} />
              </>
            )}
            {f.input && (
              <input className="input min-w-40 flex-1" placeholder={f.input} value={s.inputValue ?? ''}
                onChange={(e) => update(i, { inputValue: e.target.value })} />
            )}
            {f.expected && (
              <input className="input min-w-40 flex-1" placeholder={f.expected} value={s.expectedValue ?? ''}
                onChange={(e) => update(i, { expectedValue: e.target.value })} />
            )}
            {f.timeout && (
              <input className="input w-32" type="number" min="0" max="120000" placeholder={f.timeout}
                title={s.action === 'WAIT' ? 'Thời gian chờ (ms)' : 'Thời gian chờ tối đa (ms); để trống = mặc định'}
                value={s.timeoutMs ?? ''} onChange={(e) => update(i, { timeoutMs: e.target.value })} />
            )}
            <div className="ml-auto flex gap-1">
              <button type="button" className="btn-secondary px-2" onClick={() => move(i, -1)} title="Lên">↑</button>
              <button type="button" className="btn-secondary px-2" onClick={() => move(i, 1)} title="Xuống">↓</button>
              <button type="button" className="btn-danger px-2" onClick={() => remove(i)} title="Xóa">✕</button>
            </div>
          </div>
        )
      })}
      <button type="button" className="btn-secondary" onClick={() => onChange([...steps, emptyStep()])}>
        + Thêm step
      </button>
    </div>
  )
}

/** Chuẩn hóa step trước khi gửi API: bỏ các field không dùng cho action đó. */
export function toPayload(steps) {
  return steps.map((s) => {
    const f = FIELDS[s.action] ?? {}
    const hasLocator = f.locator && s.locatorValue?.trim()
    return {
      action: s.action,
      locatorType: hasLocator ? s.locatorType : null,
      locatorValue: hasLocator ? s.locatorValue.trim() : null,
      inputValue: f.input ? s.inputValue : null,
      expectedValue: f.expected ? s.expectedValue : null,
      timeoutMs: !f.timeout || s.timeoutMs === '' || s.timeoutMs == null ? null : Number(s.timeoutMs),
    }
  })
}
