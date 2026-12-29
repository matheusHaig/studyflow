import { randomUUID } from 'node:crypto';
import { readFile, mkdtemp, rm } from 'node:fs/promises';
import { createServer, request as proxyRequest } from 'node:http';
import { tmpdir } from 'node:os';
import { extname, join, resolve, sep } from 'node:path';

import AxeBuilder from '@axe-core/playwright';
import { chromium, expect, test } from '@playwright/test';
import { checkCatalog } from './catalog';
import { checkPlanner } from './planner';

const contentTypes: Record<string, string> = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript',
  '.css': 'text/css',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.woff2': 'font/woff2',
};
const buildDirectory = resolve('dist/studyflow-frontend/browser');

test('a sessão persiste ao reabrir o navegador e o catálogo respeita a conta', async () => {
  const backend = process.env['STUDYFLOW_E2E_BACKEND'];
  if (!backend) throw new Error('Execute AccountBrowserIT para iniciar a API de teste.');

  const site = createServer(async (incoming, response) => {
    const url = new URL(incoming.url ?? '/', 'http://localhost');
    if (url.pathname.startsWith('/api/')) {
      const outgoing = proxyRequest(new URL(url.pathname + url.search, backend), {
        method: incoming.method,
        headers: incoming.headers,
      }, (upstream) => {
        response.writeHead(upstream.statusCode ?? 502, upstream.headers);
        upstream.pipe(response);
      });
      outgoing.on('error', () => response.writeHead(502).end());
      incoming.pipe(outgoing);
      return;
    }

    const asset = extname(url.pathname) ? url.pathname.slice(1) : 'index.html';
    const assetPath = resolve(buildDirectory, asset);
    if (!assetPath.startsWith(buildDirectory + sep)) {
      response.writeHead(404).end();
      return;
    }
    try {
      const body = await readFile(assetPath);
      response.writeHead(200, { 'Content-Type': contentTypes[extname(asset)] ?? 'application/octet-stream' });
      response.end(body);
    } catch {
      response.writeHead(404).end();
    }
  });
  await new Promise<void>((resolve, reject) => {
    site.once('error', reject);
    site.listen(0, '127.0.0.1', resolve);
  });
  const address = site.address();
  if (!address || typeof address === 'string') throw new Error('Servidor de teste sem porta TCP');
  const origin = `http://127.0.0.1:${address.port}`;
  const profile = await mkdtemp(join(tmpdir(), 'studyflow-browser-'));
  const options = {
    executablePath: process.env['STUDYFLOW_CHROMIUM_PATH'],
    headless: true,
    viewport: { width: 375, height: 812 },
    reducedMotion: 'reduce' as const,
  };
  const email = `${randomUUID()}@example.org`;
  const password = ` ${randomUUID()} `;
  try {
    const browser = await chromium.launchPersistentContext(profile, options);
    try {
      const page = browser.pages()[0];
      await page.goto(origin + '/conta');
      await expect(page).toHaveURL(origin + '/entrar');
      await expect(page.getByText(/Ainda não há recuperação de senha/)).toBeVisible();
      const shell = page.locator('app-root');
      await expect(shell).toHaveCSS('border-radius', '16px');
      expect((await shell.boundingBox())?.x).toBeGreaterThan(0);
      await page.keyboard.press('Tab');
      await expect(page.getByLabel('E-mail')).toBeFocused();
      expect((await new AxeBuilder({ page }).analyze()).violations).toEqual([]);

      await page.getByLabel('E-mail').fill(email);
      await page.getByLabel('Senha', { exact: true }).fill(password);
      await page.getByRole('button', { name: 'Entrar', exact: true }).click();
      await expect(page.getByRole('alert')).toHaveText('E-mail ou senha incorretos.');
      await page.getByRole('link', { name: 'Cadastre-se' }).click();
      await expect(page.getByRole('heading', { name: 'Crie sua conta' })).toBeVisible();
      await expect(shell).toHaveCSS('border-radius', '0px');
      expect(await shell.boundingBox()).toMatchObject({ x: 0, y: 0, width: options.viewport.width });
      const passwordInput = page.getByLabel('Senha', { exact: true });
      await page.getByLabel('E-mail').fill(email.toUpperCase());
      await passwordInput.fill(password);
      await expect(passwordInput).toHaveAttribute('type', 'password');
      await expect(passwordInput).toHaveValue(password);
      await page.getByRole('button', { name: 'Mostrar senha', exact: true }).click();
      await expect(passwordInput).toHaveAttribute('type', 'text');
      await expect(passwordInput).toHaveValue(password);
      await page.getByRole('button', { name: 'Ocultar senha', exact: true }).click();
      await expect(passwordInput).toHaveAttribute('type', 'password');
      await expect(passwordInput).toHaveValue(password);

      const confirmation = page.getByLabel('Confirmar senha', { exact: true });
      const submit = page.getByRole('button', { name: 'Criar conta', exact: true });
      await submit.click();
      await expect(confirmation).toBeFocused();
      await confirmation.fill('divergente');
      await submit.click();
      await expect(page.getByRole('alert')).toHaveText('As senhas precisam ser iguais.');
      expect((await new AxeBuilder({ page }).analyze()).violations).toEqual([]);
      await confirmation.fill(password);
      await submit.click();
      await expect(page).toHaveURL(origin + '/conta');
      await expect(page.getByText(email, { exact: true })).toBeVisible();
      await page.reload();
      await expect(page.getByText(email, { exact: true })).toBeVisible();
      const main = page.getByRole('main');
      await expect(main.getByRole('heading')).toHaveText([
        'Minha conta', 'Conta pessoal', 'Meu espaço de estudos', 'Sessão',
      ]);
      await expect(main.getByRole('region', { name: 'Conta pessoal' })).toContainText(email);
      await expect(main.getByRole('link', { name: /Matérias e assuntos/ })).toHaveAttribute('href', '/materias');
      await expect(main.getByRole('button', { name: 'Sair', exact: true })).toBeEnabled();
      expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
      expect((await new AxeBuilder({ page }).analyze()).violations).toEqual([]);
    } finally {
      await browser.close();
    }

    const reopened = await chromium.launchPersistentContext(profile, options);
    try {
      const page = reopened.pages()[0];
      await page.goto(origin + '/conta');
      await expect(page.getByText(email, { exact: true })).toBeVisible();
      await page.getByRole('button', { name: 'Sair' }).click();
      await expect(page).toHaveURL(origin + '/entrar');
      await page.goto(origin + '/conta');
      await expect(page).toHaveURL(origin + '/entrar');
      await page.getByLabel('E-mail').fill(email);
      await page.getByLabel('Senha', { exact: true }).fill(password);
      await page.getByRole('button', { name: 'Entrar', exact: true }).click();
      await expect(page.getByText(email, { exact: true })).toBeVisible();
      await test.step('Consultar e personalizar o catálogo', () => checkCatalog(page));
      await test.step('Organizar a rotina semanal', () => checkPlanner(page));
      await test.step('Verificar o catálogo com outra conta', async () => {
        await reopened.clearCookies();
        await page.goto(origin + '/materias');
        await expect(page).toHaveURL(origin + '/entrar');
        await page.getByRole('link', { name: 'Cadastre-se' }).click();
        await expect(page.getByRole('heading', { name: 'Crie sua conta' })).toBeVisible();
        const secondEmail = `${randomUUID()}@example.org`;
        await page.getByLabel('E-mail').fill(secondEmail);
        await page.getByLabel('Senha', { exact: true }).fill(password);
        await page.getByLabel('Confirmar senha', { exact: true }).fill(password);
        await page.getByRole('button', { name: 'Criar conta', exact: true }).click();
        await expect(page.getByText(secondEmail, { exact: true })).toBeVisible();
        await page.getByRole('link', { name: 'Matérias e assuntos' }).click();
        await page.getByRole('button', { name: 'Favoritas', exact: true }).click();
        await expect(page.getByRole('article')).toHaveCount(0);
        await page.getByRole('button', { name: 'Recentes', exact: true }).click();
        await expect(page.getByRole('article')).toHaveCount(0);
        await page.getByRole('button', { name: 'Todas as matérias' }).click();
        await expect(page.getByRole('button', { name: /^Cálculo 2 / })).toHaveCount(0);
        await page.getByRole('button', { name: 'Matemática 4 assuntos', exact: true }).click();
        await expect(page.getByText('Equações e funções', { exact: true })).toBeVisible();
        await expect(page.getByText('Trigonometria', { exact: true })).toHaveCount(0);
        await expect(page.getByRole('button', { name: /Renomear/ })).toHaveCount(0);

        await page.getByRole('button', { name: 'Novo assunto', exact: true }).click();
        const name = page.getByRole('textbox', { name: 'Nome' });
        await name.fill('Funções trigonométricas');
        await name.press('Enter');
        await expect(page.getByRole('button', { name: 'Renomear Funções trigonométricas' })).toBeVisible();
      });
    } finally {
      await reopened.close();
    }
  } finally {
    site.closeAllConnections();
    await new Promise<void>((resolve, reject) => site.close(error => error ? reject(error) : resolve()));
    await rm(profile, { recursive: true, force: true });
  }
});
