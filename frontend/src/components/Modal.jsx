import { useEffect, useId, useRef } from 'react'

const CLOSE_TIME = 260 // matches .modal in App.css

// Works from any event inside the dialog.
const close = (event) => event.currentTarget.closest('dialog').close()

// `children` receives a close function that takes the event. `onClosed` runs once it has faded out.
export default function Modal({ title, onClosed, children }) {
  const dialog = useRef(null)
  const id = useId()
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
