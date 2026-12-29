// Moves to the first field with a problem after a failed submit.
export function focusFirstError(form) {
  requestAnimationFrame(() => form.querySelector('[aria-invalid]')?.focus())
}
