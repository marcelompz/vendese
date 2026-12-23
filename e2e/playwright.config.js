const { defineConfig, devices } = require('@playwright/test');
const path = require('path');

const chromiumExec = path.join(process.env.HOME, '.cache', 'ms-playwright', 'chromium-1255', 'chrome-linux64', 'chrome');

module.exports = defineConfig({
  testDir: './tests',
  fullyParallel: true,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 2 : 0,
  workers: process.env.CI ? 2 : undefined,
  reporter: 'html',
  use: {
    baseURL: 'http://localhost:8080',
    trace: 'on-first-retry',
    screenshot: 'only-on-failure',
    viewport: { width: 1280, height: 720 },
  },
  projects: [
    {
      name: 'chromium',
      use: {
        ...devices['Desktop Chrome'],
        executablePath: chromiumExec,
      },
    },
  ],
  webServer: undefined,
});
