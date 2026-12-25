const DESIGN_WIDTH = 375
const BASE_FONT_SIZE = 37.5

export function applyViewportRem(): () => void {
  const setRootFontSize = (): void => {
    const width = document.documentElement.clientWidth || DESIGN_WIDTH
    const fontSize = (width / DESIGN_WIDTH) * BASE_FONT_SIZE
    document.documentElement.style.fontSize = `${fontSize}px`
  }

  setRootFontSize()
  window.addEventListener('resize', setRootFontSize)

  return () => {
    window.removeEventListener('resize', setRootFontSize)
  }
}
