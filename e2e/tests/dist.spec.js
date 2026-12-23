const { test, expect } = require('@playwright/test');
const fs = require('fs');
const path = require('path');
const { execSync } = require('child_process');

const distDir = path.join(__dirname, '..', '..', 'build', 'dist');

test.describe('Distribution Artifacts', () => {
  test('should contain the binary distribution ZIP', () => {
    const binZip = path.join(distDir, 'vendese_3.87.1_bin.zip');
    expect(fs.existsSync(binZip)).toBe(true);
    const stat = fs.statSync(binZip);
    expect(stat.size).toBeGreaterThan(0);
  });

  test('should contain the source distribution ZIP', () => {
    const srcZip = path.join(distDir, 'vendese_3.87.1_src.zip');
    expect(fs.existsSync(srcZip)).toBe(true);
    const stat = fs.statSync(srcZip);
    expect(stat.size).toBeGreaterThan(0);
  });

  test('binary ZIP should contain vendese.jar', () => {
    const binZip = path.join(distDir, 'vendese_3.87.1_bin.zip');
    const output = execSync(`unzip -l "${binZip}"`, { encoding: 'utf8' });
    expect(output).toContain('vendese.jar');
  });

  test('should contain FacturaSend fiscal classes', () => {
    const srcZip = path.join(distDir, 'vendese_3.87.1_src.zip');
    const output = execSync(`unzip -l "${srcZip}"`, { encoding: 'utf8' });
    expect(output).toContain('FacturaSendMapper');
    expect(output).toContain('FiscalPayloadValidator');
    expect(output).toContain('FiscalNumberingService');
    expect(output).toContain('FacturaSendConfig');
  });

  test('should contain SQLite upgrade script for 3.87.1', () => {
    const srcZip = path.join(distDir, 'vendese_3.87.1_src.zip');
    const output = execSync(`unzip -l "${srcZip}"`, { encoding: 'utf8' });
    expect(output).toContain('SQLite-upgrade-3.87.1.sql');
  });

  test('dist directory screenshot artifact should exist', () => {
    const screenshotPath = path.join(__dirname, '..', '..', 'docs', 'manual', 'screenshots', 'dist-directory.png');
    expect(fs.existsSync(screenshotPath)).toBe(true);
    expect(fs.statSync(screenshotPath).size).toBeGreaterThan(0);
  });
});
