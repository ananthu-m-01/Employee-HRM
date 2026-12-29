import { useState } from 'react'
import { TODAY } from '../data/hrmData'
import { addDays, longDate } from '../lib/format'
import { focusFirstError } from '../lib/focusFirstError'
import { updateEmployee } from '../lib/store'
import { notify } from '../lib/toast'
import Field from './Field'
import Modal from './Modal'

export default function OffboardForm({ employee, onClosed }) {
  const earliest = employee.start > TODAY ? employee.start : TODAY
  const [lastDay, setLastDay] = useState(addDays(earliest, 14))
  const error = !lastDay ? 'Choose their last working day.' : lastDay < earliest ? `Choose ${longDate(earliest)} or later.` : undefined

  function submit(event, close) {
    event.preventDefault()
    if (error) {
      focusFirstError(event.currentTarget)
      return
    }
    const undo = updateEmployee(employee.id, { status: 'Offboarding', lastDay })
    close(event)
    notify(`Offboarding started for ${employee.name}`, undo)
  }

  return (
    <Modal title={`Offboard ${employee.name}`} onClosed={onClosed}>
      {(close) => (
        <form noValidate onSubmit={(event) => submit(event, close)}>
          <Field label="Last working day" error={error} hint="They stay in the employee list, marked as offboarding.">
            {(props) => <input type="date" min={earliest} {...props} value={lastDay} onChange={(event) => setLastDay(event.target.value)} />}
          </Field>
          <footer className="modal-actions">
            <button type="button" className="button" onClick={close}>Cancel</button>
            <button type="submit" className="button button-primary">Start offboarding</button>
          </footer>
        </form>
      )}
    </Modal>
  )
}
