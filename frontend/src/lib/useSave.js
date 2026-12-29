import { useState } from 'react'
import { notify } from './toast'

// Runs a form's save. The form stays open with a message if it fails, and closes with
// a confirmation if it works.
export function useSave() {
  const [stage, setStage] = useState('editing') // editing, saving or saved
  const [failure, setFailure] = useState('')

  async function save(action, message, close = () => {}) {
    if (stage !== 'editing') return
    setStage('saving')
    setFailure('')
    try {
      const undo = await action()
      setStage('saved')
      close()
      if (message) notify(message, undo)
    } catch (error) {
      setFailure(error.message)
      setStage('editing')
    }
  }

  // Once saved, an entry would clash with itself while the form fades out, so forms
  // only show their errors while `editing`.
  return { save, failure, editing: stage === 'editing' }
}
