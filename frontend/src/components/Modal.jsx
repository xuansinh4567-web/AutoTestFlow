import { useEffect, useRef } from 'react'

/**
 * Hộp thoại phủ màn hình. Đóng bằng Esc hoặc bấm ra nền tối; khi đóng trả focus về chỗ cũ.
 * Nút nào có thuộc tính data-autofocus sẽ nhận focus khi mở.
 */
export default function Modal({ label, onClose, className = '', children }) {
  const box = useRef(null)
  // onClose thường là hàm mới mỗi lần render → giữ bản mới nhất trong ref, effect chỉ chạy 1 lần
  const close = useRef(onClose)
  close.current = onClose

  useEffect(() => {
    const previous = document.activeElement
    ;(box.current.querySelector('[data-autofocus]') ?? box.current).focus()
    const onKey = (e) => {
      if (e.key === 'Escape') close.current()
    }
    window.addEventListener('keydown', onKey)
    return () => {
      window.removeEventListener('keydown', onKey)
      previous?.focus?.()
    }
  }, [])

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-6" onClick={() => close.current()}>
      <div ref={box} role="dialog" aria-modal="true" aria-label={label} tabIndex={-1}
        className={`outline-none ${className}`} onClick={(e) => e.stopPropagation()}>
        {children}
      </div>
    </div>
  )
}
