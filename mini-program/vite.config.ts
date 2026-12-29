import { defineConfig } from 'vite'
import uniModule from '@dcloudio/vite-plugin-uni'
const uni = (uniModule as unknown as { default?: () => unknown }).default ?? uniModule
export default defineConfig({ plugins: [uni()] })
