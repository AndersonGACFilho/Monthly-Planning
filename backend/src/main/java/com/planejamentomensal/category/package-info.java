/**
 * Spending categories, the "not classified" default and the initial seed.
 *
 * <p>Implements RF-06, RF-07, RF-18 (the budget of a category), I18N-07 (see {@code docs/SPEC.md}).</p>
 *
 * <p>Layers: {@code api} (controllers, DTOs, assemblers), {@code application} (one use case per class
 * and its ports), {@code domain} (entities, value objects, policies) and {@code infra} (JPA repositories,
 * file adapters).</p>
 */
package com.planejamentomensal.category;
