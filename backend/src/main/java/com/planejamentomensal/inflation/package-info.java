/**
 * Monthly IPCA rates published by IBGE, fetched in the background and kept for use without internet, so category
 * budget estimates can be corrected by inflation.
 *
 * <p>Implements RN-32 and the IPCA exception of RNF-06 (see {@code docs/SPEC.md}).</p>
 *
 * <p>Layers: {@code api} (controllers, DTOs, assemblers), {@code application} (one use case per class
 * and its ports), {@code domain} (entities, value objects, policies) and {@code infra} (JPA repositories,
 * HTTP adapters).</p>
 */
package com.planejamentomensal.inflation;
