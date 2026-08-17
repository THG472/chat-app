const { defineConfig } = require('@vue/cli-service');
module.exports = defineConfig({
  publicPath: '/chat-web/',
  transpileDependencies: true,
  devServer: {
    port: 8080,
    proxy: {
      '/chat-server/api': {
        target: 'http://localhost:8088',
        changeOrigin: true
      },
      '/chat-server/ws': {
        target: 'ws://localhost:8088',
        ws: true
      },
      '/chat-server/uploads': {
        target: 'http://localhost:8088',
        changeOrigin: true
      },
      '/uploads': {
        target: 'http://localhost:8088/chat-server',
        changeOrigin: true
      }
    }
  }
});
