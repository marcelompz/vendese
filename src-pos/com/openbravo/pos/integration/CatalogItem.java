//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
package com.openbravo.pos.integration;

/**
 * Ítem de catálogo entrante de OmniFlow (Fase 3). Representa una categoría,
 * producto o impuesto con su identificador externo para el mapeo en
 * {@link ExternalEntityMap}.
 */
public final class CatalogItem {

    public final String entityType; // "CATEGORY" | "PRODUCT" | "TAX"
    public final String externalId; // ID en OmniFlow
    public final String localId;    // ID local en vendese (puede ser null si no existe aún)
    public final String name;
    public final String parentId;   // external ID del padre (categoría o tax category)
    public final Double rate;       // para TAX
    public final Double priceBuy;   // para PRODUCT
    public final Double priceSell;  // para PRODUCT
    public final String reference;  // para PRODUCT
    public final String code;       // para PRODUCT
    public final Integer catShowName; // para CATEGORY
    public final String syncStatus;   // "SYNCED" | "PENDING" | "ERROR"

    public CatalogItem(String entityType, String externalId, String localId,
            String name, String parentId, Double rate, Double priceBuy,
            Double priceSell, String reference, String code,
            Integer catShowName, String syncStatus) {
        this.entityType = entityType;
        this.externalId = externalId;
        this.localId = localId;
        this.name = name;
        this.parentId = parentId;
        this.rate = rate;
        this.priceBuy = priceBuy;
        this.priceSell = priceSell;
        this.reference = reference;
        this.code = code;
        this.catShowName = catShowName;
        this.syncStatus = syncStatus;
    }

    public boolean isCategory() {
        return "CATEGORY".equals(entityType);
    }

    public boolean isProduct() {
        return "PRODUCT".equals(entityType);
    }

    public boolean isTax() {
        return "TAX".equals(entityType);
    }
}
