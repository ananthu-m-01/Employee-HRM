// Smooth path through evenly spaced points. The slopes use a harmonic mean, so
// the curve never overshoots the real values between two points.
export function curvePath(points) {
  const step = points[1][0] - points[0][0]
  const slopes = points.slice(1).map(([, y], index) => (y - points[index][1]) / step)
  const tangents = points.map((_, index) => {
    const before = slopes[index - 1] ?? slopes[index]
    const after = slopes[index] ?? slopes[index - 1]
    return before * after <= 0 ? 0 : (2 * before * after) / (before + after)
  })
  return points.reduce((path, [x, y], index) => {
    if (index === 0) return `M${x},${y}`
    const [prevX, prevY] = points[index - 1]
    const third = step / 3
    return `${path}C${prevX + third},${prevY + tangents[index - 1] * third} ${x - third},${y - tangents[index] * third} ${x},${y}`
  }, '')
}
