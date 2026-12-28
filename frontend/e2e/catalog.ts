import AxeBuilder from '@axe-core/playwright';
import { expect, type Page } from '@playwright/test';

export async function checkCatalog(page: Page) {
  const button = (name: string) => page.getByRole('button', { name, exact: true });
  const field = page.getByRole('textbox', { name: 'Nome' });
  const save = async (name: string) => {
    await expect(field).toBeFocused();
    await field.fill(name);
    await field.press('Enter');
    await expect(page.getByRole('dialog')).toBeHidden();
  };
  const checkPage = async () => {
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
    expect(await page.locator('app-root').evaluate(root => {
      const bounds = root.getBoundingClientRect();
      return bounds.left === 0 && bounds.top + scrollY === 0
        && bounds.width === document.documentElement.clientWidth && bounds.height >= innerHeight;
    })).toBe(true);
    expect((await new AxeBuilder({ page }).analyze()).violations).toEqual([]);
  };

  await page.getByRole('link', { name: 'Matérias e assuntos' }).click();
  const search = page.getByRole('searchbox', { name: 'Buscar matéria' });
  await search.fill('matematica');
  await expect(button('Arte 4 assuntos')).toHaveCount(0);
  await button('Exibir em lista').click();
  await button('Favoritar Matemática').click();
  await button('Favoritas').click();
  await button('Matemática 4 assuntos').click();
  await expect(page.getByText('Equações e funções')).toBeVisible();
  await expect(button('Renomear matéria')).toHaveCount(0);
  await checkPage();
  await button('Novo assunto').click();
  await save('Trigonometria');
  await expect(button('Renomear Trigonometria')).toBeVisible();
  await button('Voltar às matérias').click();
  await expect(search).toHaveValue('matematica');
  await expect(button('Matemática 5 assuntos')).toBeFocused();
  await button('Limpar busca').click();
  await expect(button('Arte 4 assuntos')).toHaveCount(0);
  await button('Recentes').click();
  await expect(button('Matemática 5 assuntos')).toBeVisible();
  await button('Todas as matérias').click();
  await page.getByLabel('Ordenar por').selectOption('topics');
  await expect(page.getByRole('article').first()).toContainText('Matemática');
  await button('Exibir em grade').click();

  await page.setViewportSize({ width: 1366, height: 900 });
  await checkPage();
  await button('Alternar menu').click();
  await expect(button('Alternar menu')).toHaveAttribute('aria-expanded', 'false');
  const navigation = page.getByRole('navigation', { name: 'Navegação principal' });
  const account = navigation.getByRole('link', { name: 'Minha conta' });
  const catalog = navigation.getByRole('link', { name: 'Matérias' });
  await expect(catalog).toHaveAttribute('aria-current', 'page');
  await account.click();
  await expect(account).toHaveAttribute('aria-current', 'page');
  await expect(button('Alternar menu')).toHaveAttribute('aria-expanded', 'false');
  await catalog.click();
  await expect(catalog).toHaveAttribute('aria-current', 'page');
  await expect(button('Nova matéria')).toBeEnabled();
  await button('Nova matéria').focus();
  await page.keyboard.press('Enter');
  await field.fill('matematica');
  await field.press('Enter');
  await expect(page.getByRole('alert')).toContainText('em uso');
  await checkPage();
  await save('  Cálculo   1  ');
  await expect(page.getByText('Esta matéria ainda não tem assuntos.')).toBeVisible();
  await checkPage();
  await button('Renomear matéria').click();
  await save('Cálculo 2');
  await button('Novo assunto').click();
  await save('Derivadas');
  await button('Renomear Derivadas').click();
  await save('Derivadas parciais');
  await page.reload();
  await button('Favoritas').click();
  await expect(button('Matemática 5 assuntos')).toBeVisible();
  await button('Recentes').click();
  await expect(page.getByRole('article').first()).toContainText('Cálculo 2');
  await button('Cálculo 2 1 assunto').click();
  await expect(button('Renomear Derivadas parciais')).toBeVisible();
  await expect(page.getByRole('button', { name: /Excluir|Ocultar/ })).toHaveCount(0);
  await expect(button('Renomear Trigonometria')).toHaveCount(0);
  await button('Voltar às matérias').click();
  await button('Matemática 5 assuntos').click();
  await expect(button('Renomear Trigonometria')).toBeVisible();
  await button('Novo assunto').click();
  await page.keyboard.press('Escape');
  await expect(page.getByRole('dialog')).toBeHidden();
  await expect(button('Novo assunto')).toBeFocused();
}
