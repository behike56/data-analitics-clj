import { fileURLToPath } from 'node:url';
import { defineConfig } from '@playwright/test';

const port = process.env.PRACTICE_WEB_PORT ?? '18080';
const baseURL = `http://127.0.0.1:${port}`;

export default defineConfig({
  outputDir: '../target/browser-test',
  use: { baseURL, browserName: 'chromium' },
  webServer: {
    command: 'make -C practice web',
    cwd: fileURLToPath(new URL('../../', import.meta.url)),
    env: { PRACTICE_WEB_PORT: port },
    url: baseURL,
    reuseExistingServer: false,
    stdout: 'pipe',
    timeout: 90_000,
  },
});
