import { expect, test } from '@playwright/test';
import { api, texts } from './support';

test('RF-18, RN-33: a category over its budget shows how much it passed in the overview', async ({ page }, info) => {
  const t = texts(info);
  const client = await api();
  const now = new Date();
  const period = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`;
  const today = `${period}-${String(now.getDate()).padStart(2, '0')}`;
  const members = (await (await client.get('/api/members')).json()) as { _embedded: { members: { id: number }[] } };
  const name = `Orçamento ${info.project.name}`.slice(0, 40);
  const category = (await (
    await client.post('/api/categories', { data: { name, color: '#16a34a', icon: 'shopping-cart', budget: 10 } })
  ).json()) as { id: number };
  const expense = await client.post('/api/variable-expenses', {
    data: {
      expenseDate: today,
      billingPeriod: period,
      description: 'Feira E2E',
      memberId: members._embedded.members[0]!.id,
      categoryId: category.id,
      amount: 25,
      paymentMethod: 'PIX',
    },
  });
  expect(expense.ok()).toBeTruthy();
  const expenseId = ((await expense.json()) as { id: number }).id;
  const summary = (await (await client.get(`/api/summaries/${period}`)).json()) as { overBudgetCount: number };
  const locale = String(info.project.use.locale);
  const money = (value: number) => new Intl.NumberFormat(locale, { style: 'currency', currency: 'BRL' }).format(value).replace(/\s/g, ' ');

  await page.goto('/');
  const row = page.getByRole('row').filter({ has: page.getByRole('rowheader', { name }) });
  await expect(row).toContainText(t('overview.overBudgetBy', { amount: money(15) }).replace(/\s/g, ' '));
  const count = summary.overBudgetCount;
  await expect(page.getByText(t(count === 1 ? 'overview.overBudget_one' : 'overview.overBudget_other', { count }))).toBeVisible();

  await client.delete(`/api/variable-expenses/${expenseId}`);
  await client.delete(`/api/categories/${category.id}`);
  await client.dispose();
});
