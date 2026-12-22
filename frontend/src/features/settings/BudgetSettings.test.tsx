import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { beforeEach, describe, expect, it } from 'vitest';
import i18n from '../../i18n/i18n';
import { renderWithProviders } from '../../test/render';
import { server, useMockApi } from '../../test/server';
import { BudgetSettings } from './BudgetSettings';

const base = 'http://127.0.0.1:9999';

const settings = {
  'budget-average-months': '6',
  'budget-inflation-mode': 'IPCA',
  'budget-inflation-value': '0',
  'budget-warning-percent': '80',
};

describe('BudgetSettings', () => {
  useMockApi();
  beforeEach(async () => {
    await i18n.changeLanguage('pt-BR');
    server.use(http.get(`${base}/api/settings`, () => HttpResponse.json(settings)));
  });

  it('RN-32: shows the stored IPCA and updates it on request', async () => {
    let latestMonth: string | null = null;
    server.use(
      http.get(`${base}/api/inflation`, () => HttpResponse.json({ latestMonth, lastFetchFailed: false })),
      http.post(`${base}/api/inflation/refresh`, () => {
        latestMonth = '2026-11';
        return HttpResponse.json({ latestMonth, lastFetchFailed: false });
      }),
    );
    renderWithProviders(<BudgetSettings />);
    expect(await screen.findByText(/IPCA ainda não buscado/)).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: /Atualizar IPCA/ }));
    expect(await screen.findByText(/IPCA guardado até/)).toBeInTheDocument();
  });

  it('RN-32: tells when IBGE could not be reached', async () => {
    server.use(http.get(`${base}/api/inflation`, () => HttpResponse.json({ latestMonth: '2026-10', lastFetchFailed: true })));
    renderWithProviders(<BudgetSettings />);
    expect(await screen.findByText(/Sem conexão com o IBGE/)).toBeInTheDocument();
  });

  it('RN-31, RN-32, RN-33: saves the average window, a percentage correction and the warning share', async () => {
    let body: Record<string, string> | undefined;
    server.use(
      http.get(`${base}/api/inflation`, () => HttpResponse.json({ lastFetchFailed: false })),
      http.patch(`${base}/api/settings`, async ({ request }) => {
        body = (await request.json()) as Record<string, string>;
        return HttpResponse.json({ ...settings, ...body });
      }),
    );
    renderWithProviders(<BudgetSettings />);
    const form = await screen.findByRole('form', { name: 'Orçamentos' });
    await waitFor(() => expect(within(form).getByLabelText('Meses na média')).toHaveValue(6));
    fireEvent.change(within(form).getByLabelText('Meses na média'), { target: { value: '12' } });
    fireEvent.change(within(form).getByLabelText('Correção da média'), { target: { value: 'PERCENT' } });
    fireEvent.change(within(form).getByLabelText('Percentual somado à média'), { target: { value: '4.5' } });
    fireEvent.change(within(form).getByLabelText('Aviso amarelo (% do orçamento)'), { target: { value: '90' } });
    expect(within(form).queryByRole('button', { name: /Atualizar IPCA/ })).not.toBeInTheDocument();
    fireEvent.click(within(form).getByRole('button', { name: 'Salvar' }));
    await waitFor(() =>
      expect(body).toEqual({
        'budget-average-months': '12',
        'budget-inflation-mode': 'PERCENT',
        'budget-inflation-value': '4.5',
        'budget-warning-percent': '90',
      }),
    );
  });
});
