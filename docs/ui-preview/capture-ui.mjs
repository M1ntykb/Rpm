// 方案 B 落地后真实页面截图脚本（本地一次性工具，勿提交敏感信息）
// 流程：打开登录页 → 截图验证码 → 等待 .captcha-code.txt 写入答案 → 登录 → 截工作台/用户管理（亮+暗）
// 运行：node capture-ui.mjs   （依赖 npx 缓存里的 playwright-core，用系统 Edge 渲染）
import { createRequire } from 'module';
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const require = createRequire(import.meta.url);
const { chromium } = require(path.join(__dirname, '.npm-cache/_npx/e41f203b7505f1fb/node_modules/playwright-core'));

const BASE = 'http://127.0.0.1:80';
const SHOTS = path.join(__dirname, 'shots');
const CODE_FILE = path.join(__dirname, '.captcha-code.txt');
const USERNAME = process.argv[2] || 'admin';
const PASSWORD = process.argv[3] || '123456';

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

async function waitForCode(timeoutMs = 150000) {
  const start = Date.now();
  while (Date.now() - start < timeoutMs) {
    if (fs.existsSync(CODE_FILE)) {
      const code = fs.readFileSync(CODE_FILE, 'utf8').trim();
      if (code) return code;
    }
    await sleep(500);
  }
  throw new Error('等待验证码文件超时');
}

const browser = await chromium.launch({ channel: 'msedge', headless: true });
const page = await browser.newPage({ viewport: { width: 1440, height: 900 } });

try {
  fs.mkdirSync(SHOTS, { recursive: true });
  await page.goto(`${BASE}/login`, { waitUntil: 'networkidle', timeout: 60000 });
  await sleep(1500);
  await page.screenshot({ path: path.join(SHOTS, '01-login-light.png') });
  console.log('LOGIN_PAGE_READY');

  // 租户下拉（若启用）：选第一项；按 placeholder 定位避免误点标题栏语言选择器
  const tenantInput = page.locator('.login-form input[placeholder*="租户"]');
  if (await tenantInput.count()) {
    await tenantInput.first().click();
    await sleep(600);
    await page.locator('.el-select-dropdown__item').first().click();
    await sleep(300);
  }

  await page.fill('input[autocomplete="username"]', USERNAME);
  await page.fill('input[autocomplete="current-password"]', PASSWORD);

  // 验证码区由 /auth/code 异步渲染，先等它落地
  await sleep(3000);
  const codeInput = page.locator('xpath=//div[contains(@class,"el-form-item")][.//div[contains(@class,"login-code")]]//input');
  const hasCaptcha = (await codeInput.count()) > 0;
  let loggedIn = false;
  if (hasCaptcha) {
    // 等验证码图加载；不可见则点击刷新重试
    for (let i = 0; i < 5; i++) {
      if (await page.locator('img.login-code-img').isVisible().catch(() => false)) break;
      console.log('CAPTCHA_IMG_NOT_VISIBLE, refresh try', i);
      await page.locator('.login-code').click().catch(() => {});
      await sleep(1200);
    }
    console.log('CODE_URL:', await page.evaluate(() => document.querySelector('img.login-code-img')?.src?.slice(0, 80)));
    for (let attempt = 1; attempt <= 3 && !loggedIn; attempt++) {
      if (fs.existsSync(CODE_FILE)) fs.unlinkSync(CODE_FILE);
      // 等验证码图真正加载完成再截，避免截到刷新中途的空白图
      await page
        .waitForFunction(() => { const img = document.querySelector('img.login-code-img'); return img && img.complete && img.naturalWidth > 10; }, { timeout: 10000 })
        .catch(() => console.log('CAPTCHA_WAIT_TIMEOUT'));
      await sleep(400);
      await page.locator('img.login-code-img').screenshot({ path: path.join(SHOTS, 'captcha.png') });
      console.log(`CAPTCHA_READY attempt=${attempt}`);
      const code = await waitForCode();
      await codeInput.fill(code);
      await page.locator('button.login-btn').click();
      try {
        await page.waitForURL('**/index**', { timeout: 8000 });
        loggedIn = true;
      } catch {
        const msgs = await page.locator('.el-message').allTextContents().catch(() => []);
        console.log(`LOGIN_FAILED attempt=${attempt} msgs=${JSON.stringify(msgs)}`);
        await page.screenshot({ path: path.join(SHOTS, `login-fail-${attempt}.png`) }).catch(() => {});
        await sleep(800);
      }
    }
    if (!loggedIn) throw new Error('三次验证码尝试均失败');
  } else {
    console.log('NO_CAPTCHA');
    page.on('response', async (res) => {
      if (res.url().includes('/auth/login')) {
        const body = await res.text().catch(() => '<unreadable>');
        console.log(`AUTH_RESP status=${res.status()} body=${body.slice(0, 400)}`);
      }
    });
    page.on('console', (m) => {
      if (m.type() === 'error') console.log('CONSOLE_ERROR:', m.text().slice(0, 300));
    });
    page.on('pageerror', (e) => console.log('PAGE_ERROR:', String(e).slice(0, 300)));
    await page.locator('button.login-btn').click();
    await sleep(5000);
    const msg = await page.locator('.el-message').allTextContents().catch(() => []);
    const formErrs = await page.locator('.el-form-item__error').allTextContents().catch(() => []);
    console.log('EL_MESSAGE:', JSON.stringify(msg), 'FORM_ERRS:', JSON.stringify(formErrs));
    console.log('CURRENT_URL:', page.url());
    await page.waitForURL('**/index**', { timeout: 12000 });
    loggedIn = true;
  }
  console.log('LOGIN_OK');

  await page.waitForLoadState('networkidle');
  await sleep(2500);
  await page.screenshot({ path: path.join(SHOTS, '02-dashboard-light.png') });
  console.log('SHOT dashboard-light');

  await page.goto(`${BASE}/system/user`, { waitUntil: 'networkidle' });
  await sleep(2500);
  await page.screenshot({ path: path.join(SHOTS, '03-user-light.png') });
  console.log('SHOT user-light');

  // 暗色：写入应用自身的 useDarkKey 存储并重载，让应用以暗色完整启动
  await page.addInitScript(() => { try { localStorage.setItem('useDarkKey', 'true'); } catch {} });
  await page.goto(`${BASE}/system/user`, { waitUntil: 'domcontentloaded' });
  await sleep(4000);
  await page.screenshot({ path: path.join(SHOTS, '04-user-dark.png') });
  console.log('SHOT user-dark');

  await page.goto(`${BASE}/index`, { waitUntil: 'domcontentloaded' });
  await sleep(4000);
  await page.screenshot({ path: path.join(SHOTS, '05-dashboard-dark.png') });
  console.log('SHOT dashboard-dark');

  console.log('DONE');
} catch (err) {
  await page.screenshot({ path: path.join(SHOTS, 'error-state.png') }).catch(() => {});
  console.error('SCRIPT_ERROR:', err.message);
  process.exitCode = 1;
} finally {
  await browser.close();
}
