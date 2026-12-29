const TONES = 5

export default function Avatar({ name, large = false }) {
  const initials = name.split(' ').map((part) => part[0]).join('').slice(0, 2)
  // The same person always gets the same colour.
  const tone = [...name].reduce((sum, letter) => sum + letter.codePointAt(0), 0) % TONES
  return <span className={`avatar avatar-${tone}${large ? ' avatar-large' : ''}`} aria-hidden="true">{initials}</span>
}
