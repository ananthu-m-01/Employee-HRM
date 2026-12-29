import { useEffect, useRef, useState } from 'react'

// Shared sizing, pointer and keyboard reading for every chart.
// `bands` centres each item in its own column (bars) instead of edge to edge (lines).
export function useChart({ count, left, right, bands = false }) {
  const ref = useRef(null)
  const [width, setWidth] = useState(640)
  const [active, setActive] = useState(null)

  useEffect(() => {
    const observer = new ResizeObserver(([entry]) => setWidth(Math.max(entry.contentRect.width, 240)))
    observer.observe(ref.current)
    return () => observer.disconnect()
  }, [])

  const inner = width - left - right
  const step = inner / (bands ? count : count - 1)
  const x = (index) => left + (index + (bands ? 0.5 : 0)) * step
  const clamp = (index) => Math.min(count - 1, Math.max(0, index))

  function read(event) {
    const offset = event.clientX - ref.current.getBoundingClientRect().left - left
    setActive(clamp(bands ? Math.floor(offset / step) : Math.round(offset / step)))
  }

  function handleKey(event) {
    const current = active ?? count - 1
    const next = { ArrowLeft: current - 1, ArrowRight: current + 1, Home: 0, End: count - 1 }[event.key]
    if (event.key === 'Escape') setActive(null)
    if (next === undefined) return
    event.preventDefault()
    setActive(clamp(next))
  }

  const labelEvery = Math.ceil(count / Math.max(2, Math.floor(inner / 54)))
  return {
    width, step, x, active,
    showLabel: (index) => (count - 1 - index) % labelEvery === 0,
    props: {
      ref,
      className: 'chart',
      tabIndex: 0,
      role: 'group',
      onPointerMove: read,
      onPointerDown: read,
      onPointerLeave: () => setActive(null),
      onFocus: () => setActive((value) => value ?? count - 1),
      onBlur: () => setActive(null),
      onKeyDown: handleKey,
    },
  }
}
