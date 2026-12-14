import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import type { CategoryRow } from '../../api/generated/model';
import { CategoryIcon } from '../../shared/components/CategoryIcon';
import { MoneyText } from '../../shared/components/MoneyText';
import { formatPercent } from '../../shared/format';
import { BudgetCell } from './BudgetCell';
import { useCategoryMap } from '../../shared/hooks/useLookups';
import { CategoryChart, UNCLASSIFIED_COLOR } from './CategoryChart';
import { CategoryItemsDialog } from './CategoryItemsDialog';

/** Props of {@link CategoryBreakdown}. */
export interface CategoryBreakdownProps {
  /** Category rows of the overview, largest first. */
  rows: CategoryRow[];
  /** Billing period shown. */
  period: string;
  /** Member filter of the overview, or `null` for everyone. */
  member: number | null;
}

/**
 * Expense by category as a doughnut and a table (RF-12, UI-07); a slice or a category name lists every item of
 * that category, fixed and variable expenses as well as card entries (RF-38). For the whole household the table also
 * shows each category's budget (RF-18).
 *
 * @param props - {@link CategoryBreakdownProps}
 * @returns the section
 */
export function CategoryBreakdown({ rows, period, member }: CategoryBreakdownProps) {
  const { t } = useTranslation();
  const categories = useCategoryMap();
  const [selected, setSelected] = useState<CategoryRow | null>(null);
  // Card entries without a category are listed under the system "not classified" category
  const unclassifiedId = [...categories.values()].find((c) => c.system)?.id;
  const showBudget = member == null;
  const nameOf = (row: CategoryRow) =>
    (row.categoryId != null ? categories.get(row.categoryId)?.name : undefined) ?? t('overview.unclassified');

  return (
    <section className="grid gap-4 wide:grid-cols-2" aria-labelledby="by-category-title">
      <h2 id="by-category-title" className="text-lg font-semibold wide:col-span-2">
        {t('overview.byCategory')}
      </h2>
      <CategoryChart rows={rows} onSelect={setSelected} />
      <div className="overflow-x-auto">
        <table className="table">
          <thead>
            <tr>
              <th scope="col">{t('overview.category')}</th>
              <th scope="col" className="text-right">
                {t('recurrence.amount')}
              </th>
              {showBudget && (
                <th scope="col" className="text-right">
                  {t('overview.budget')}
                </th>
              )}
              <th scope="col" className="text-right">
                {t('overview.share')}
              </th>
              <th scope="col" className="text-right">
                {t('overview.variation')}
              </th>
            </tr>
          </thead>
          <tbody>
            {rows.map((row) => {
              const category = row.categoryId != null ? categories.get(row.categoryId) : undefined;
              const name = nameOf(row);
              return (
                <tr key={row.categoryId ?? 'none'}>
                  <th scope="row" className="font-normal">
                    <button
                      type="button"
                      className="inline-flex items-center gap-2 text-left hover:underline"
                      title={t('overview.openCategory', { category: name })}
                      onClick={() => setSelected(row)}
                    >
                      <CategoryIcon icon={category?.icon} color={category?.color ?? UNCLASSIFIED_COLOR} />
                      {name}
                      {category?.subscription && <span className="badge">{t('category.subscription')}</span>}
                    </button>
                  </th>
                  <td className="text-right">
                    <MoneyText value={row.amount} />
                  </td>
                  {showBudget && (
                    <td className="text-right">
                      <BudgetCell row={row} />
                    </td>
                  )}
                  <td className="text-right">{formatPercent(row.percentOfTotal)}</td>
                  <td className={`text-right ${(row.variation ?? 0) > 0 ? 'text-red-600' : 'text-emerald-700'}`}>
                    {row.variation == null ? '—' : `${row.variation > 0 ? '+' : ''}${formatPercent(row.variation)}`}
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
      {selected && (
        <CategoryItemsDialog
          categoryId={selected.categoryId ?? null}
          name={nameOf(selected)}
          budget={showBudget ? selected.budget : undefined}
          entriesCategoryId={selected.categoryId ?? unclassifiedId}
          period={period}
          member={member}
          onClose={() => setSelected(null)}
        />
      )}
    </section>
  );
}
