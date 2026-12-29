// The end of every form: why saving failed, if it did, then Cancel and the save button.
// `children` go before them.
export default function FormActions({ save, failure, editing, onCancel, children }) {
  return (
    <>
      {failure && <p className="field-error form-failure" role="alert">{failure}</p>}
      <footer className="modal-actions">
        {children}
        <button type="button" className="button" onClick={onCancel}>Cancel</button>
        <button type="submit" className="button button-primary" aria-disabled={!editing}>{editing ? save : 'Saving…'}</button>
      </footer>
    </>
  )
}
