import { defineConfig, loadEnv } from 'vite';
import createPlugins from './vite/plugins';
import autoprefixer from 'autoprefixer'; // css自动添加兼容性前缀
import path from 'path';

export default defineConfig(({ mode, command }) => {
  const env = loadEnv(mode, process.cwd());
  return {
    // 部署生产环境和开发环境下的URL。
    // 默认情况下，vite 会假设你的应用是被部署在一个域名的根路径上
    // 例如 https://www.ruoyi.vip/。如果应用被部署在一个子路径上，你就需要用这个选项指定这个子路径。例如，如果你的应用被部署在 https://www.ruoyi.vip/admin/，则设置 baseUrl 为 /admin/。
    base: env.VITE_APP_CONTEXT_PATH,
    resolve: {
      alias: {
        '@': path.resolve(__dirname, './src')
      },
      extensions: ['.mjs', '.js', '.ts', '.jsx', '.tsx', '.json', '.vue']
    },
    // https://cn.vitejs.dev/config/#resolve-extensions
    plugins: createPlugins(env, command === 'build'),
    server: {
      // INF/依赖安全：默认仅本机；局域网联调设 VITE_DEV_HOST=0.0.0.0（已升 Vite≥6.4.3）
      host: env.VITE_DEV_HOST || '127.0.0.1',
      port: Number(env.VITE_APP_PORT),
      open: true,
      proxy: {
        [env.VITE_APP_BASE_API]: {
          target: 'http://localhost:8080',
          changeOrigin: true,
          ws: true,
          rewrite: (path) => path.replace(new RegExp('^' + env.VITE_APP_BASE_API), ''),
          // 保留浏览器真实 Host，供后端拼头像/附件同源代理 URL（手机局域网访问）
          // 透传真实客户端 IP：后端 ServletUtils.getClientIP 优先读 X-Forwarded-For / X-Real-IP，
          // 否则回退到 request.getRemoteAddr() 会拿到 Vite 代理回环地址 127.0.0.1，无法区分真实客户端
          configure: (proxy) => {
            proxy.on('proxyReq', (proxyReq, req) => {
              const host = req.headers.host;
              if (host) {
                proxyReq.setHeader('X-Forwarded-Host', host);
              }
              proxyReq.setHeader('X-Forwarded-Proto', 'http');
              const rawIp =
                (req.headers['x-forwarded-for'] as string | undefined) || (req.socket && (req.socket.remoteAddress as string | undefined)) || '';
              const clientIp = rawIp.split(',')[0]?.trim() || '';
              if (clientIp) {
                proxyReq.setHeader('X-Forwarded-For', clientIp);
                proxyReq.setHeader('X-Real-IP', clientIp);
              }
            });
          }
        }
      }
    },
    css: {
      preprocessorOptions: {
        scss: {
          // 全局注入纯 SCSS 变量层（零 CSS 输出），业务样式可直接使用 $brand-primary 等变量
          // 注意：仅注入 _tokens.scss（纯变量），:root/:export 保留在 variables.module.scss 避免重复输出
          additionalData: '@use "@/assets/styles/_tokens.scss" as *;',
          api: 'modern-compiler'
        }
      },
      postcss: {
        plugins: [
          // 浏览器兼容性
          autoprefixer(),
          {
            postcssPlugin: 'internal:charset-removal',
            AtRule: {
              charset: (atRule) => {
                atRule.remove();
              }
            }
          }
        ]
      }
    },
    build: {
      rollupOptions: {
        output: {
          manualChunks(id) {
            if (!id.includes('node_modules')) return undefined;
            if (id.includes('element-plus')) return 'element-plus';
            if (id.includes('echarts')) return 'echarts';
            if (id.includes('vxe-table') || id.includes('xe-utils')) return 'vxe';
            if (id.includes('highlight.js')) return 'highlight';
            if (id.includes('@vueup') || id.includes('quill')) return 'editor';
            if (id.includes(`${path.sep}vue${path.sep}`) || id.includes('vue-router') || id.includes(`${path.sep}pinia${path.sep}`) || id.includes('@vue')) {
              return 'vue-vendor';
            }
            return 'vendor';
          }
        }
      }
    },
    // 预编译
    optimizeDeps: {
      include: [
        'vue',
        'vue-router',
        'pinia',
        'axios',
        '@vueuse/core',
        'echarts',
        'vue-i18n',
        '@vueup/vue-quill',
        'image-conversion',
        'element-plus/es/components/**/css'
      ]
    }
  };
});
