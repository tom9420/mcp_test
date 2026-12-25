import { describe, expect, it } from 'vitest'
import { applyViewportRem } from '@/utils/viewport'

describe('viewport rem baseline', () => {
  it('sets root font size from the design width', () => {
    Object.defineProperty(document.documentElement, 'clientWidth', {
      configurable: true,
      value: 375,
    })

    const stop = applyViewportRem()
    expect(document.documentElement.style.fontSize).toBe('37.5px')
    stop()
  })
})
