import AxeBuilder from '@axe-core/playwright';
import { expect, Page } from '@playwright/test';

export async function checkPlanner(page: Page) {
  const button = (name: string) => page.getByRole('button', { name, exact: true });
  const dialog = page.getByRole('dialog');
  const monday = page.getByRole('button', { name: /^Adicionar atividade em Segunda/ });
  const math = button('Segunda, Matemática 08:00 – 09:00');

  await page.setViewportSize({ width: 1440, height: 900 });
  await page.getByRole('link', { name: 'Planejamento' }).click();
  await monday.press('Enter');
  await page.getByLabel('Matéria', { exact: true }).selectOption({ label: 'Matemática' });
  await page.getByRole('radio', { name: 'Verde' }).check();
  await button('Salvar').click();
  await expect(math).toBeVisible();
  await page.getByRole('button', { name: /^Adicionar atividade em Quarta/ }).click();
  await page.getByLabel('Matéria', { exact: true }).selectOption({ label: 'Matemática' });
  await expect(page.getByRole('radio', { name: 'Verde' })).toBeChecked();
  await button('Salvar').click();
  await expect(dialog).toBeHidden();
  await math.click();
  await page.getByRole('radio', { name: 'Azul' }).check();
  await button('Salvar').click();
  await expect(dialog).toBeHidden();
  await monday.click();
  await page.getByLabel('Matéria', { exact: true }).selectOption({ label: 'Cálculo 2' });
  await button('Salvar').click();
  await expect(page.getByRole('alert')).toContainText('nesse horário');
  await page.getByLabel('Início').fill('09:00');
  await page.getByLabel('Término').fill('10:30');
  await button('Salvar').click();
  await expect(dialog).toBeHidden();
  await page.reload();
  await button('Próxima semana').click();
  await expect(math).toBeVisible();
  const custom = button('Segunda, Cálculo 2 09:00 – 10:30');
  await expect(custom).toBeVisible();
  await expect(math).toHaveCSS('border-left-color', 'rgb(37, 99, 235)');
  await expect(button('Quarta, Matemática 08:00 – 09:00')).toHaveCSS('border-left-color', 'rgb(37, 99, 235)');
  await expect(custom).toHaveCSS('border-left-color', 'rgb(124, 58, 237)');
  await page.screenshot({ path: 'test-results/planner.png' });
  for (const [width, height] of [[1440, 812], [1366, 768], [1280, 600], [375, 812], [320, 568]]) {
    await page.setViewportSize({ width, height });
    await expect(custom).toBeVisible();
    await expect.poll(() => page.evaluate(() => {
      const root = document.documentElement;
      const grid = document.querySelector('app-planner section')!;
      return root.scrollWidth <= innerWidth && root.scrollHeight <= innerHeight &&
        grid.scrollHeight <= grid.clientHeight && grid.scrollWidth <= grid.clientWidth;
    })).toBe(true);
    if (width === 1440 || width === 375) {
      expect((await new AxeBuilder({ page }).analyze()).violations).toEqual([]);
    }
  }
  await page.setViewportSize({ width: 375, height: 440 });
  await button('Mais atividades').click();
  await expect(button('Quarta, Matemática 08:00 – 09:00')).toBeInViewport();
  await button('Atividades anteriores').click();
  await page.setViewportSize({ width: 375, height: 812 });
  await custom.click();
  await page.getByLabel('Dia da semana').selectOption({ label: 'Terça' });
  await button('Salvar').click();
  await button('Hoje').click();
  await button('Terça, Cálculo 2 09:00 – 10:30').click();
  await button('Remover atividade').click();
  await expect(dialog).toBeHidden();
  await page.reload();
  await expect(math).toBeVisible();
  await expect(page.getByText('Cálculo 2', { exact: true })).toBeHidden();
}
