import { randomUUID } from 'node:crypto';
import { readFile, mkdtemp, rm } from 'node:fs/promises';
import { createServer, request as proxyRequest } from 'node:http';
import { tmpdir } from 'node:os';
import { extname, join, resolve, sep } from 'node:path';

import AxeBuilder from '@axe-core/playwright';
import { chromium, expect, test } from '@playwright/test';

const contentTypes: Record<string, string> = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript',
  '.css': 'text/css',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.woff2': 'font/woff2',
};
const buildDirectory = resolve('dist/studyflow-frontend/browser');

test('a conta continua acessível ao reabrir o navegador e termina ao sair', async () => {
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
      await page.keyboard.press('Tab');
      await expect(page.getByLabel('E-mail')).toBeFocused();
      expect((await new AxeBuilder({ page }).analyze()).violations).toEqual([]);

      await page.getByLabel('E-mail').fill(email);
      await page.getByLabel('Senha', { exact: true }).fill(password);
      await page.getByRole('button', { name: 'Entrar', exact: true }).click();
      await expect(page.getByRole('alert')).toHaveText('E-mail ou senha incorretos.');
      await page.getByRole('link', { name: 'Cadastre-se' }).click();
      await expect(page.getByRole('heading', { name: 'Crie sua conta' })).toBeVisible();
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
    } finally {
      await reopened.close();
    }
  } finally {
    site.closeAllConnections();
    await new Promise<void>((resolve, reject) => site.close(error => error ? reject(error) : resolve()));
    await rm(profile, { recursive: true, force: true });
  }
});
