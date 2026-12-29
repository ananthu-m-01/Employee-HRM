import { useEffect, useRef, useState } from 'react'
import { createPortal } from 'react-dom'
import { dismissToast, notify, notifyFailure, useToast } from '../lib/toast'
import Icon from './Icon'

const VISIBLE_FOR = 7000

// An open dialog makes everything outside it unclickable, so the toast lives
// inside the top one while there is one.
const topLayer = () => [...document.querySelectorAll('dialog[open]')].at(-1) ?? document.body

function Toast({ message, undo, failed }) {
  const element = useRef(null)
  const [paused, setPaused] = useState(false)

  useEffect(() => {
    // The form it was placed in can be removed before this runs.
    if (element.current.isConnected) element.current.showPopover()
  }, [])

  useEffect(() => {
    if (paused) return undefined
    const timer = setTimeout(dismissToast, VISIBLE_FOR)
    return () => clearTimeout(timer)
  }, [paused])

  async function undoIt() {
    dismissToast() // so it can't be pressed twice
    try {
      await undo()
      notify('Undone')
    } catch (error) {
      notifyFailure(error.message)
    }
  }

  return (
    <div
      ref={element}
      className="toast"
      popover="manual"
      role="status"
      onPointerEnter={() => setPaused(true)}
      onPointerLeave={() => setPaused(false)}
      onFocus={() => setPaused(true)}
      onBlur={() => setPaused(false)}
    >
      {!failed && <Icon name="check" />}
      <p>{message}</p>
      {undo && <button type="button" className="toast-undo" onClick={undoIt}>Undo</button>}
      <button type="button" className="toast-close" aria-label="Dismiss" onClick={dismissToast}><Icon name="close" size={16} /></button>
    </div>
  )
}

export default function Toaster() {
  const toast = useToast()
  const [, refresh] = useState(0)

  // When a dialog closes, move the toast out of it. `close` doesn't bubble, so listen on the way down.
  useEffect(() => {
    const handle = () => refresh((count) => count + 1)
    document.addEventListener('close', handle, true)
    return () => document.removeEventListener('close', handle, true)
  }, [])

  return toast && createPortal(<Toast key={toast.id} {...toast} />, topLayer())
}
