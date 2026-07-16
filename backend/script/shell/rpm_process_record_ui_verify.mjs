/**
 * 过程记录页 Playwright 截图验收（需前端 + 后端已启动）
 * node script/shell/rpm_process_record_ui_verify.mjs
 */
import { chromium } from 'playwright';
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const outDir = path.resolve(__dirname, '../../docs/_ui_verify');
const baseUrl = process.env.RPM_UI_BASE || 'http://127.0.0.1:80';
const username = process.env.RPM_UI_USER || 'admin';
const password = process.env.RPM_UI_PWD || '123456';
const projectId = process.env.RPM_UI_PROJECT_ID || '490003';

fs.mkdirSync(outDir, { recursive: true });

const browser = await chromium.launch({ headless: true });
const page = await browser.newPage({ viewport: { width: 1440, height: 900 } });

try {
  await page.goto(`${baseUrl}/login`, { waitUntil: 'networkidle', timeout: 60000 });

  const userInput = page.locator('input[placeholder*="用户"], input[type="text"]').first();
  const pwdInput = page.locator('input[type="password"]').first();
  await userInput.fill(username);
  await pwdInput.fill(password);
  await page.locator('button:has-text("登"), button:has-text("Login"), button[type="button"]').first().click();
  await page.waitForURL(/^(?!.*login).*$/, { timeout: 60000 });
  await page.waitForTimeout(2000);

  await page.goto(`${baseUrl}/rpm/processTrace?projectId=${projectId}`, {
    waitUntil: 'networkidle',
    timeout: 60000
  });
  await page.waitForTimeout(2500);
  await page.screenshot({ path: path.join(outDir, '06-process-record-single.png'), fullPage: true });

  const traceFilter = page.locator('.el-select').filter({ hasText: /事件类型|Event type/ }).first();
  if (await traceFilter.count()) {
    await traceFilter.click();
    await page.locator('.el-select-dropdown__item:has-text("里程碑"), .el-select-dropdown__item:has-text("Milestone")').first().click();
    await page.waitForTimeout(2000);
    await page.screenshot({ path: path.join(outDir, '07-process-record-filter.png'), fullPage: true });
  }

  console.log(`screenshots saved to ${outDir}`);
} catch (err) {
  await page.screenshot({ path: path.join(outDir, 'error-process-record.png'), fullPage: true });
  console.error(err);
  process.exitCode = 1;
} finally {
  await browser.close();
}
