import vue from '@vitejs/plugin-vue'
import { defineConfig } from 'vite'
import { VitePWA } from 'vite-plugin-pwa'

export default defineConfig({
  server: {
    host: '0.0.0.0'
  },


  plugins: [
    vue(),

    VitePWA({
      registerType: 'autoUpdate',

      // Permite probar la PWA durante el desarrollo con Vite.
      devOptions: {
        enabled: true
      },

      manifest: {
        name: 'Diario Musical',
        short_name: 'Diario',
        description: 'Mi diario personal de canciones y recuerdos',
        theme_color: '#101812',
        background_color: '#101812',
        display: 'standalone',
        start_url: '/',
        icons: [
          {
            src: '/diario.svg',
            sizes: 'any',
            type: 'image/svg+xml',
            purpose: 'any'
          }
        ]
      }
    })
  ]
})