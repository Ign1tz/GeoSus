import type {PointerEvent, WheelEvent} from 'react'
import {useEffect, useRef, useState} from 'react'

type Props = { src: string; alt: string; blur?: number }

const MIN = 1
const MAX = 6

export default function ZoomableImage({ src, alt, blur = 0 }: Props) {
  const blurStyle = blur > 0 ? { filter: `blur(${blur}px)` } : undefined
  const [open, setOpen] = useState(false)
  const [scale, setScale] = useState(1)
  const [offset, setOffset] = useState({ x: 0, y: 0 })
  const drag = useRef<{ x: number; y: number } | null>(null)

  useEffect(() => {
    if (!open) return
    const onKey = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setOpen(false)
      if (event.key === '+' || event.key === '=') zoomBy(1.25)
      if (event.key === '-') zoomBy(0.8)
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [open])

  function reset() {
    setScale(1)
    setOffset({ x: 0, y: 0 })
  }

  function zoomBy(factor: number) {
    setScale((current) => {
      const next = Math.min(MAX, Math.max(MIN, current * factor))
      if (next === MIN) setOffset({ x: 0, y: 0 })
      return next
    })
  }

  function onWheel(event: WheelEvent) {
    zoomBy(event.deltaY < 0 ? 1.15 : 1 / 1.15)
  }

  function onPointerDown(event: PointerEvent<HTMLImageElement>) {
    if (scale === 1) return
    event.currentTarget.setPointerCapture(event.pointerId)
    drag.current = { x: event.clientX - offset.x, y: event.clientY - offset.y }
  }

  function onPointerMove(event: PointerEvent) {
    if (!drag.current) return
    setOffset({ x: event.clientX - drag.current.x, y: event.clientY - drag.current.y })
  }

  return (
    <>
      <button type="button" className="zoom-thumb" onClick={() => { reset(); setOpen(true) }} aria-label="Enlarge image">
        <img src={src} alt={alt} className="blurrable" style={blurStyle} />
        <span className="zoom-hint" aria-hidden="true">Click to zoom</span>
      </button>

      {open && (
        <div className="zoom-overlay" role="dialog" aria-modal="true" aria-label="Zoomed image"
             onWheel={onWheel} onClick={(event) => { if (event.target === event.currentTarget) setOpen(false) }}>
          <img
            src={src}
            alt={alt}
            draggable={false}
            className={scale > 1 ? 'zoomed' : undefined}
            style={{ ...blurStyle, transform: `translate(${offset.x}px, ${offset.y}px) scale(${scale})` }}
            onPointerDown={onPointerDown}
            onPointerMove={onPointerMove}
            onPointerUp={() => { drag.current = null }}
            onDoubleClick={() => (scale > 1 ? reset() : setScale(2.5))}
          />
          <div className="zoom-controls">
            <button type="button" onClick={() => zoomBy(0.8)} disabled={scale <= MIN} aria-label="Zoom out">−</button>
            <span>{Math.round(scale * 100)}%</span>
            <button type="button" onClick={() => zoomBy(1.25)} disabled={scale >= MAX} aria-label="Zoom in">+</button>
            <button type="button" onClick={reset} disabled={scale === 1}>Reset</button>
            <button type="button" onClick={() => setOpen(false)}>Close</button>
          </div>
        </div>
      )}
    </>
  )
}
