import { useQueryClient } from '@tanstack/react-query';
import { RefreshCw } from 'lucide-react';
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { refreshInflation, useInflation } from '../../api/generated/endpoints/inflation-controller/inflation-controller';
import { changeSettings } from '../../api/generated/endpoints/settings-controller/settings-controller';
import { reportError } from '../../app/queryClient';
import { Field } from '../../shared/components/Field';
import { MoneyInput } from '../../shared/components/MoneyInput';
import { formatPeriod } from '../../shared/format';
import { useSaved } from '../../shared/hooks/useSaved';
import { type SettingsMap, useSettingsMap } from './GeneralSettings';

const KEYS = ['budget-average-months', 'budget-inflation-mode', 'budget-inflation-value', 'budget-warning-percent'];

/**
 * Category budget settings: months in the average, how the average is corrected (IPCA, percentage or amount), the
 * warning percentage, and the state of the stored IPCA with a button to update it (RN-31 to RN-33).
 *
 * @returns the section
 */
export function BudgetSettings() {
  const { t } = useTranslation();
  const saved = useSaved();
  const queryClient = useQueryClient();
  const settings = useSettingsMap();
  const { data: inflation } = useInflation();
  const [changes, setChanges] = useState<SettingsMap>({});
  const [refreshing, setRefreshing] = useState(false);
  const draft: SettingsMap = { ...settings, ...changes };
  const set = (key: string, value: string) => setChanges((d) => ({ ...d, [key]: value }));
  const mode = draft['budget-inflation-mode'] ?? 'IPCA';
  const value = draft['budget-inflation-value'] ?? '0';

  const refresh = async () => {
    setRefreshing(true);
    try {
      await refreshInflation();
      await queryClient.invalidateQueries();
    } catch (error) {
      reportError(error);
    } finally {
      setRefreshing(false);
    }
  };

  return (
    <form
      className="panel form-grid"
      aria-labelledby="budget-settings-title"
      onSubmit={async (event) => {
        event.preventDefault();
        try {
          await changeSettings(Object.fromEntries(KEYS.filter((k) => draft[k] !== undefined).map((k) => [k, draft[k]!])));
          setChanges({});
          await saved();
        } catch (error) {
          reportError(error);
        }
      }}
    >
      <h2 id="budget-settings-title" className="col-span-full text-lg font-semibold">
        {t('settings.budgets')}
      </h2>
      <p className="col-span-full text-sm text-(--color-text-muted)">{t('settings.budgetsHint')}</p>
      <Field label={t('settings.budgetAverageMonths')} htmlFor="budget-average-months">
        <input
          id="budget-average-months"
          type="number"
          min={1}
          max={24}
          className="input"
          value={draft['budget-average-months'] ?? ''}
          onChange={(e) => set('budget-average-months', e.target.value)}
        />
      </Field>
      <Field label={t('settings.budgetInflationMode')} htmlFor="budget-inflation-mode">
        <select id="budget-inflation-mode" className="input" value={mode} onChange={(e) => set('budget-inflation-mode', e.target.value)}>
          <option value="IPCA">{t('settings.inflationIpca')}</option>
          <option value="PERCENT">{t('settings.inflationPercent')}</option>
          <option value="AMOUNT">{t('settings.inflationAmount')}</option>
        </select>
      </Field>
      {mode === 'PERCENT' && (
        <Field label={t('settings.budgetInflationPercent')} htmlFor="budget-inflation-value">
          <input
            id="budget-inflation-value"
            type="number"
            min={0}
            step={0.01}
            className="input"
            value={value}
            onChange={(e) => set('budget-inflation-value', e.target.value)}
          />
        </Field>
      )}
      {mode === 'AMOUNT' && (
        <Field label={t('settings.budgetInflationAmount')} htmlFor="budget-inflation-value">
          <MoneyInput
            id="budget-inflation-value"
            value={Number(value)}
            onChange={(amount) => set('budget-inflation-value', String(amount ?? 0))}
          />
        </Field>
      )}
      <Field label={t('settings.budgetWarning')} htmlFor="budget-warning-percent">
        <input
          id="budget-warning-percent"
          type="number"
          min={1}
          max={100}
          className="input"
          value={draft['budget-warning-percent'] ?? ''}
          onChange={(e) => set('budget-warning-percent', e.target.value)}
        />
      </Field>
      {mode === 'IPCA' && (
        <div className="col-span-full flex flex-wrap items-center gap-3 text-sm">
          <span role="status">
            {inflation?.latestMonth
              ? t('settings.ipcaUntil', { month: formatPeriod(inflation.latestMonth) })
              : t('settings.ipcaNone')}
          </span>
          {inflation?.lastFetchFailed && <span className="text-amber-700 dark:text-amber-400">{t('settings.ipcaOffline')}</span>}
          <button type="button" className="button" disabled={refreshing} onClick={refresh}>
            <RefreshCw size={14} aria-hidden /> {t('settings.ipcaRefresh')}
          </button>
        </div>
      )}
      <div className="col-span-full flex justify-end">
        <button type="submit" className="button button-primary">
          {t('action.save')}
        </button>
      </div>
    </form>
  );
}
