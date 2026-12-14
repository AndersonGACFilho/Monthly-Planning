package com.planejamentomensal.category.domain;

import com.planejamentomensal.shared.domain.Money;

/**
 * Editable data of a category (RF-06, IMP-65, RF-18).
 *
 * @param name         name
 * @param parentId     parent category, or {@code null}
 * @param color        colour as {@code #RRGGBB}
 * @param icon         icon name from the interface icon set
 * @param subscription {@code true} when single card purchases in it are subscriptions
 * @param budget       monthly budget, or {@code null} for none
 * @since 1.0
 */
public record CategoryDetails(String name, Long parentId, String color, String icon, boolean subscription,
        Money budget) {

    /**
     * Creates the data of a category without budget.
     *
     * @param name         name
     * @param parentId     parent category, or {@code null}
     * @param color        colour as {@code #RRGGBB}
     * @param icon         icon name from the interface icon set
     * @param subscription {@code true} when single card purchases in it are subscriptions
     */
    public CategoryDetails(String name, Long parentId, String color, String icon, boolean subscription) {
        this(name, parentId, color, icon, subscription, null);
    }
}
