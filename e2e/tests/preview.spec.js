const { test, expect } = require('@playwright/test');
const fs = require('fs');
const path = require('path');

test.describe('Preview Application Page (content validation)', () => {
  const previewPath = path.join(__dirname, '..', '..', 'preview-application.html');

  test('should exist and be readable', () => {
    expect(fs.existsSync(previewPath)).toBe(true);
    const stat = fs.statSync(previewPath);
    expect(stat.size).toBeGreaterThan(0);
  });

  test('should contain JNLP launch button', () => {
    const content = fs.readFileSync(previewPath, 'utf8');
    expect(content).toContain('createWebStartLaunchButton');
    expect(content).toContain('JNLP');
  });

  test('should have correct title', () => {
    const content = fs.readFileSync(previewPath, 'utf8');
    expect(content).toContain('Test page for launching the application via JNLP');
  });

  test('screenshot artifact should exist', () => {
    const screenshotPath = path.join(__dirname, '..', '..', 'docs', 'manual', 'screenshots', 'preview-page.png');
    expect(fs.existsSync(screenshotPath)).toBe(true);
    expect(fs.statSync(screenshotPath).size).toBeGreaterThan(0);
  });
});
