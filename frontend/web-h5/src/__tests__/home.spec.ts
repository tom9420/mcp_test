import { mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import { describe, expect, it } from 'vitest'
import Vant from 'vant'
import HomeView from '@/views/HomeView.vue'

describe('HomeView', () => {
  it('renders the empty shell status', async () => {
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [{ path: '/', component: HomeView }],
    })
    await router.push('/')
    await router.isReady()

    const wrapper = mount(HomeView, {
      global: {
        plugins: [createPinia(), router, Vant],
      },
    })

    expect(wrapper.text()).toContain('就绪')
  })
})
