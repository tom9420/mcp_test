import { mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import { describe, expect, it } from 'vitest'
import ElementPlus from 'element-plus'
import AdminLayout from '@/layouts/AdminLayout.vue'
import HomeView from '@/views/HomeView.vue'

describe('admin shell', () => {
  it('renders the empty layout and home status', async () => {
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [
        {
          path: '/',
          component: AdminLayout,
          children: [{ path: '', component: HomeView }],
        },
      ],
    })
    await router.push('/')
    await router.isReady()

    const wrapper = mount(AdminLayout, {
      global: {
        plugins: [createPinia(), router, ElementPlus],
      },
    })

    expect(wrapper.text()).toContain('管理台')
    expect(wrapper.text()).toContain('就绪')
  })
})
