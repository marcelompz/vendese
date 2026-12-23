const { test, expect } = require('@playwright/test');
const fs = require('fs');
const path = require('path');

const srcDir = path.join(__dirname, '..', '..', 'src-pos', 'com', 'openbravo', 'pos', 'fiscal', 'facturasend');

test.describe('FacturaSend Fiscal Code', () => {
  test('should have FacturaSendConfig.java', () => {
    const file = path.join(srcDir, 'FacturaSendConfig.java');
    expect(fs.existsSync(file)).toBe(true);
    const content = fs.readFileSync(file, 'utf8');
    expect(content).toContain('class FacturaSendConfig');
    expect(content).toContain('getTenantId');
    expect(content).toContain('getEstablishment');
    expect(content).toContain('getPoint');
  });

  test('should have FacturaSendClient.java', () => {
    const file = path.join(srcDir, 'FacturaSendClient.java');
    expect(fs.existsSync(file)).toBe(true);
    const content = fs.readFileSync(file, 'utf8');
    expect(content).toContain('class FacturaSendClient');
    expect(content).toContain('postLoteCreate');
  });

  test('should have FacturaSendMapper.java', () => {
    const file = path.join(srcDir, 'FacturaSendMapper.java');
    expect(fs.existsSync(file)).toBe(true);
    const content = fs.readFileSync(file, 'utf8');
    expect(content).toContain('mapTicketToDe');
    expect(content).toContain('buildCondicionJson');
    expect(content).toContain('buildItemsJson');
    expect(content).toContain('buildClienteJson');
  });

  test('should have FiscalPayloadValidator.java', () => {
    const file = path.join(srcDir, 'FiscalPayloadValidator.java');
    expect(fs.existsSync(file)).toBe(true);
    const content = fs.readFileSync(file, 'utf8');
    expect(content).toContain('class FiscalPayloadValidator');
    expect(content).toContain('validate(TicketInfo');
  });

  test('should have FiscalNumberingService.java', () => {
    const file = path.join(srcDir, 'FiscalNumberingService.java');
    expect(fs.existsSync(file)).toBe(true);
    const content = fs.readFileSync(file, 'utf8');
    expect(content).toContain('class FiscalNumberingService');
    expect(content).toContain('nextNumber');
  });

  test('should have SifenConstants.java', () => {
    const file = path.join(srcDir, 'SifenConstants.java');
    expect(fs.existsSync(file)).toBe(true);
    const content = fs.readFileSync(file, 'utf8');
    expect(content).toContain('DOC_TYPE_FACTURA');
    expect(content).toContain('TAX_TYPE_IVA');
    expect(content).toContain('CURRENCY_PYG');
  });

  test('should have FiscalJson.java helper', () => {
    const file = path.join(srcDir, 'FiscalJson.java');
    expect(fs.existsSync(file)).toBe(true);
    const content = fs.readFileSync(file, 'utf8');
    expect(content).toContain('class FiscalJson');
    expect(content).toContain('stringField');
    expect(content).toContain('intField');
    expect(content).toContain('numberField');
    expect(content).toContain('boolField');
  });

  test('fiscal source screenshot artifacts should exist', () => {
    const screenshotDir = path.join(__dirname, '..', '..', 'docs', 'manual', 'screenshots');
    const files = ['FacturaSendMapper', 'FiscalPayloadValidator', 'FiscalNumberingService', 'FacturaSendConfig', 'SifenConstants'];
    for (const f of files) {
      const screenshotPath = path.join(screenshotDir, `facturasend-${f}.png`);
      expect(fs.existsSync(screenshotPath)).toBe(true);
      expect(fs.statSync(screenshotPath).size).toBeGreaterThan(0);
    }
  });
});
