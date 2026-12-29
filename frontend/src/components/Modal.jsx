import { useEffect, useId, useRef } from 'react'

const CLOSE_TIME = 260 // matches .modal in App.css

// `children` receives a close function. `onClosed` runs once it has faded out.
export default function Modal({ title, onClosed, children }) {
  const dialog = useRef(null)
  const id = useId()
  // It may be gone already if saving took a while.
  const close = () => document.getElementById(id)?.closest('dialog').close()
  useEffect(() => {
    if (!dialog.current.open) dialog.current.showModal()
  }, [])

  return (
    <dialog ref={dialog} className="modal" aria-labelledby={id} onClose={() => setTimeout(onClosed, CLOSE_TIME)}>
      <h2 id={id}>{title}</h2>
      {children(close)}
    </dialog>
  )
}
