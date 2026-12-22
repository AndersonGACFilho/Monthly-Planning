import { useTranslation } from 'react-i18next';
import type { CategoryRow } from '../../api/generated/model';
import { MoneyText } from '../../shared/components/MoneyText';
import { formatMoney, formatPercent } from '../../shared/format';

const TONES: Record<string, string> = {
  OVER: 'font-medium text-red-700 dark:text-red-400',
  WARNING: 'font-medium text-amber-700 dark:text-amber-400',
  OK: 'text-(--color-text-muted)',
};

/**
 * Budget of a category row: the amount, marked when estimated, and how much of it was used or passed (RF-18, RN-33).
 *
 * @param props - the category row
 * @returns the cell content, or a dash without budget
 */
export function BudgetCell({ row }: { row: CategoryRow }) {
  const { t } = useTranslation();
  if (row.budget == null) {
    return <span className="text-(--color-text-muted)">—</span>;
  }
  const status = row.budgetStatus ?? 'OK';
  return (
    <span className="inline-flex flex-col items-end gap-0.5">
      <MoneyText value={row.budget} />
      {row.budgetSource === 'ESTIMATED' && (
        <span className="text-xs text-(--color-text-muted)" title={t('overview.estimatedHint')}>
          {t('overview.estimated')}
        </span>
      )}
      <span className={`text-xs ${TONES[status] ?? TONES.OK}`}>
        {status === 'OVER'
          ? t('overview.overBudgetBy', { amount: formatMoney(row.overBudget) })
          : t('overview.budgetUsed', { percent: formatPercent(row.budgetPercentUsed) })}
      </span>
    </span>
  );
}
