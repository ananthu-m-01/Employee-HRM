// The end of every form: why saving failed, if it did, then Cancel and the save button.
// `children` go before them.
export default function FormActions({ save, saving = 'Saving…', cancel = 'Cancel', failure, editing, onCancel, children }) {
  return (
    <>
      {failure && <p className="field-error form-failure" role="alert">{failure}</p>}
      <footer className="modal-actions">
        {children}
        {onCancel && <button type="button" className="button" onClick={onCancel}>{cancel}</button>}
        <button type="submit" className="button button-primary" aria-disabled={!editing}>{editing ? save : saving}</button>
      </footer>
    </>
  )
}
