import { useState } from 'react'
import { TODAY } from '../data/hrmData'
import { addDays, longDate } from '../lib/format'
import { focusFirstError } from '../lib/focusFirstError'
import { updateEmployee } from '../lib/store'
import { useSave } from '../lib/useSave'
import Field from './Field'
import FormActions from './FormActions'
import Modal from './Modal'

export default function OffboardForm({ employee, onClosed }) {
  const earliest = employee.start > TODAY ? employee.start : TODAY
  const [lastDay, setLastDay] = useState(addDays(earliest, 14))
  const { save, failure, editing } = useSave()
  const error = !lastDay ? 'Choose their last working day.' : lastDay < earliest ? `Choose ${longDate(earliest)} or later.` : undefined

  function submit(event, close) {
    event.preventDefault()
    if (error) {
      focusFirstError(event.currentTarget)
      return
    }
    save(() => updateEmployee(employee, { status: 'Offboarding', lastDay }), `Offboarding started for ${employee.name}`, close)
  }

  return (
    <Modal title={`Offboard ${employee.name}`} onClosed={onClosed}>
      {(close) => (
        <form noValidate onSubmit={(event) => submit(event, close)}>
          <Field label="Last working day" error={error} hint="They stay in the employee list. If they have a login, it stops working after this day.">
            {(props) => <input type="date" min={earliest} {...props} value={lastDay} onChange={(event) => setLastDay(event.target.value)} />}
          </Field>
          <FormActions save="Start offboarding" failure={failure} editing={editing} onCancel={close} />
        </form>
      )}
    </Modal>
  )
}
