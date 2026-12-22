//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
//
//    SIFEN / FacturaSend constants: document types, transaction types, IVA
//    types, unit codes and country code used when mapping a vendese ticket
//    to a FacturaSend electronic document (DE). All values are opt-in and
//    configurable; none is hardcoded into a payload without a configurable
//    fallback.
package com.openbravo.pos.fiscal.facturasend;

/**
 * C\u00f3digos y cat\u00e1logos de referencia SIFEN (Paraguay) para FacturaSend.
 *
 * <p>La fase 1 solo emite facturas (tipo 1). Los dem\u00e1s tipos (NC, ND,
 * remisi\u00f3n) se contemplan para fases posteriores y nunca se usan con
 * importes negativos como factura.</p>
 */
public final class SifenConstants {

    private SifenConstants() {
    }

    /** Tipo de documento DE: Factura electr\u00f3nica. */
    public static final int DOC_TYPE_FACTURA = 1;
    /** Tipo de documento DE: Nota de cr\u00e9dito. */
    public static final int DOC_TYPE_NOTA_CREDITO = 5;
    /** Tipo de documento DE: Nota de d\u00e9bito. */
    public static final int DOC_TYPE_NOTA_DEBITO = 6;
    /** Tipo de documento DE: Remisi\u00f3n. */
    public static final int DOC_TYPE_REMISION = 7;

    /** Tipo de transacci\u00f3n: venta de mercader\u00eda (fase 1). */
    public static final int TRANSACTION_TYPE_GOODS = 1;
    /** Tipo de transacci\u00f3n: prestaci\u00f3n de servicios. */
    public static final int TRANSACTION_TYPE_SERVICES = 2;

    /** Tipo de impuesto: IVA. */
    public static final int TAX_TYPE_IVA = 1;

    /** C\u00f3digo de unidad de medida SIFEN: Unidad (por defecto). */
    public static final int UNIT_CODE_UNIT = 77;

    /** C\u00f3digo ISO/SIFEN de Pa\u00eds: Paraguay. */
    public static final String COUNTRY_PARAGUAY = "PRY";

    /** Moneda por defecto de la fase 1: Guaran\u00ed paraguayo. */
    public static final String CURRENCY_PYG = "PYG";

    /** Tipo de contribuyente: persona f\u00edsica. */
    public static final int TAXPAYER_TYPE_NATURAL = 1;
    /** Tipo de contribuyente: persona jur\u00eddica. */
    public static final int TAXPAYER_TYPE_LEGAL = 2;

    /** Tipo de operaci\u00f3n del cliente: B2B (con RUC). */
    public static final int CUSTOMER_OPERATION_B2B = 1;
    /** Tipo de operaci\u00f3n del cliente: B2C (sin RUC, Pa\u00eds PRY). */
    public static final int CUSTOMER_OPERATION_B2C = 2;
    /** Tipo de operaci\u00f3n del cliente: B2F (sin RUC, Pa\u00eds distinto de PRY). */
    public static final int CUSTOMER_OPERATION_B2F = 4;

    /** Condici\u00f3n de venta: contado. */
    public static final int PAYMENT_CONDITION_CASH = 1;
    /** Condici\u00f3n de venta: cr\u00e9dito. */
    public static final int PAYMENT_CONDITION_CREDIT = 2;

    /** Medio de pago SIFEN: efectivo. */
    public static final int PAYMENT_MEANS_CASH = 1;
    /** Medio de pago SIFEN: cheque. */
    public static final int PAYMENT_MEANS_CHECK = 2;
    /** Medio de pago SIFEN: tarjeta de cr\u00e9dito. */
    public static final int PAYMENT_MEANS_CREDIT_CARD = 3;
    /** Medio de pago SIFEN: tarjeta de d\u00e9bito. */
    public static final int PAYMENT_MEANS_DEBIT_CARD = 4;

    /** IVA tipo: gravado. */
    public static final int IVA_TYPE_TAXED = 1;
    /** IVA tipo: exonerado. */
    public static final int IVA_TYPE_EXEMPTED = 2;
    /** IVA tipo: exento. */
    public static final int IVA_TYPE_EXEMPT = 3;
    /** IVA tipo: gravado parcial. */
    public static final int IVA_TYPE_PARTIAL = 4;

    /** Proporci\u00f3n de IVA por defecto (100%). */
    public static final double IVA_PROPORTION_DEFAULT = 100.0;

    /** Tasa de IVA 0%. */
    public static final double IVA_RATE_0 = 0.0;
    /** Tasa de IVA 5%. */
    public static final double IVA_RATE_5 = 0.05;
    /** Tasa de IVA 10%. */
    public static final double IVA_RATE_10 = 0.10;

    /** Longitud esperada de un CDC de SIFEN (44 d\u00edgitos). */
    public static final int CDC_LENGTH = 44;
}
