//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
//
//    Mapeador de TicketInfo (vendese) a documento electronico (DE) de
//    FacturaSend (SIFEN, Paraguay). No envia nada por red; solo construye
//    el payload JSON.
package com.openbravo.pos.fiscal.facturasend;

import com.openbravo.pos.customers.CustomerInfoExt;
import com.openbravo.pos.payment.PaymentInfo;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.ticket.TicketLineInfo;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.TimeZone;
import java.util.logging.Logger;

/**
 * Mapea un TicketInfo de vendese a un documento electronico JSON de
 * FacturaSend.
 */
public final class FacturaSendMapper {

    private static final Logger logger = Logger.getLogger("com.openbravo.pos.fiscal.facturasend.FacturaSendMapper");
    private static final SimpleDateFormat ISO_DATE = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");

    static {
        ISO_DATE.setTimeZone(TimeZone.getTimeZone("America/Asuncion"));
    }

    private FacturaSendMapper() {
    }

    /**
     * Construye el JSON del DE para un ticket de venta normal.
     *
     * @param ticket informacion de la venta
     * @param docNumber numero de documento asignado por FE_NUMBERING
     * @param establishment establecimiento SIFEN
     * @param point punto de exposicion SIFEN
     * @param serie serie opcional
     * @param config configuracion FacturaSend
     * @return JSON string del DE (array con un elemento)
     */
    public static String mapTicketToDe(TicketInfo ticket, int docNumber,
            int establishment, String point, String serie, FacturaSendConfig config) {
        StringBuilder sb = new StringBuilder();
        sb.append('[');
        FiscalJson.objectOpen(sb, true);

        boolean first = true;

        FiscalJson.intField(sb, "tipoDocumento", SifenConstants.DOC_TYPE_FACTURA, first);
        first = false;

        Date ticketDate = ticket.getDate();
        FiscalJson.stringField(sb, "fecha", ISO_DATE.format(ticketDate), first);
        first = false;

        FiscalJson.intField(sb, "establecimiento", establishment, first);
        first = false;
        FiscalJson.stringField(sb, "punto", point, first);
        first = false;
        FiscalJson.intField(sb, "numero", docNumber, first);
        first = false;

        if (serie != null && !serie.isEmpty()) {
            FiscalJson.stringField(sb, "serie", serie, first);
            first = false;
        }

        FiscalJson.stringField(sb, "tipoImpuesto", String.valueOf(SifenConstants.TAX_TYPE_IVA), first);
        first = false;
        FiscalJson.intField(sb, "tipoTransaccion", SifenConstants.TRANSACTION_TYPE_GOODS, first);
        first = false;
        FiscalJson.stringField(sb, "moneda", SifenConstants.CURRENCY_PYG, first);
        first = false;

        // factura: datos especificos de la factura
        if (!first) {
            sb.append(',');
        }
        sb.append('"').append(FiscalJson.escapeKey("factura")).append("\":");
        sb.append('{');
        boolean f3 = true;
        FiscalJson.intField(sb, "tipoDocumento", SifenConstants.DOC_TYPE_FACTURA, f3);
        f3 = false;
        FiscalJson.intField(sb, "establecimiento", establishment, f3);
        f3 = false;
        FiscalJson.stringField(sb, "punto", point, f3);
        f3 = false;
        FiscalJson.intField(sb, "numero", docNumber, f3);
        f3 = false;
        FiscalJson.intField(sb, "presencia", 1, f3);
        sb.append('}');
        first = false;

        // cliente como objeto anidado (no string)
        if (!first) {
            sb.append(',');
        }
        sb.append('"').append(FiscalJson.escapeKey("cliente")).append("\":");
        buildClienteJson(sb, ticket);
        first = false;

        // items como array anidado (no string)
        if (!first) {
            sb.append(',');
        }
        sb.append('"').append(FiscalJson.escapeKey("items")).append("\":");
        buildItemsJson(sb, ticket);
        first = false;

        // condicion como objeto anidado (no string)
        if (!first) {
            sb.append(',');
        }
        sb.append('"').append(FiscalJson.escapeKey("condicion")).append("\":");
        buildCondicionJson(sb, ticket);
        first = false;

        // usuario como objeto anidado (no string)
        if (!first) {
            sb.append(',');
        }
        sb.append('"').append(FiscalJson.escapeKey("usuario")).append("\":");
        buildUsuarioJson(sb, config);
        first = false;

        // extras como objeto anidado (no string)
        if (!first) {
            sb.append(',');
        }
        sb.append('"').append(FiscalJson.escapeKey("extras")).append("\":");
        buildExtrasJson(sb, ticket, config);

        FiscalJson.objectClose(sb);
        sb.append(']');
        return sb.toString();
    }

    /**
     * Construye el JSON de una nota de credito (tipo 5) vinculada a una
     * factura original.
     *
     * @param ticket informacion de la venta (devolucion)
     * @param docNumber numero de documento asignado por FE_NUMBERING
     * @param establishment establecimiento SIFEN
     * @param point punto de exposicion SIFEN
     * @param serie serie opcional
     * @param config configuracion FacturaSend
     * @param cdcReferencia CDC de la factura original
     * @param numeroReferencia numero de la factura original (ej. 001-002-0000001)
     * @param fechaReferencia fecha de emision de la factura original (ISO)
     * @return JSON string del DE (array con un elemento)
     */
    public static String mapTicketToNotaCredito(TicketInfo ticket, int docNumber,
            int establishment, String point, String serie, FacturaSendConfig config,
            String cdcReferencia, String numeroReferencia, String fechaReferencia) {
        StringBuilder sb = new StringBuilder();
        sb.append('[');
        FiscalJson.objectOpen(sb, true);

        boolean first = true;

        FiscalJson.intField(sb, "tipoDocumento", SifenConstants.DOC_TYPE_NOTA_CREDITO, first);
        first = false;

        Date ticketDate = ticket.getDate();
        FiscalJson.stringField(sb, "fecha", ISO_DATE.format(ticketDate), first);
        first = false;

        FiscalJson.intField(sb, "establecimiento", establishment, first);
        first = false;
        FiscalJson.stringField(sb, "punto", point, first);
        first = false;
        FiscalJson.intField(sb, "numero", docNumber, first);
        first = false;

        if (serie != null && !serie.isEmpty()) {
            FiscalJson.stringField(sb, "serie", serie, first);
            first = false;
        }

        FiscalJson.stringField(sb, "tipoImpuesto", String.valueOf(SifenConstants.TAX_TYPE_IVA), first);
        first = false;
        FiscalJson.intField(sb, "tipoTransaccion", SifenConstants.TRANSACTION_TYPE_GOODS, first);
        first = false;
        FiscalJson.stringField(sb, "moneda", SifenConstants.CURRENCY_PYG, first);
        first = false;

        // factura (datos especificos) con presencia
        if (!first) {
            sb.append(',');
        }
        sb.append('"').append(FiscalJson.escapeKey("factura")).append("\":");
        sb.append('{');
        boolean f3 = true;
        FiscalJson.intField(sb, "tipoDocumento", SifenConstants.DOC_TYPE_NOTA_CREDITO, f3);
        f3 = false;
        FiscalJson.intField(sb, "establecimiento", establishment, f3);
        f3 = false;
        FiscalJson.stringField(sb, "punto", point, f3);
        f3 = false;
        FiscalJson.intField(sb, "numero", docNumber, f3);
        f3 = false;
        FiscalJson.intField(sb, "presencia", 1, f3);
        sb.append('}');
        first = false;

        // Referencia a la factura original
        if (cdcReferencia != null && !cdcReferencia.isEmpty()) {
            if (!first) {
                sb.append(',');
            }
            sb.append('"').append(FiscalJson.escapeKey("documentoAsociado")).append("\":");
            sb.append('{');
            boolean fr = true;
            if (numeroReferencia != null && !numeroReferencia.isEmpty()) {
                FiscalJson.stringField(sb, "numero", numeroReferencia, fr);
                fr = false;
            }
            if (cdcReferencia != null && !cdcReferencia.isEmpty()) {
                FiscalJson.stringField(sb, "cdc", cdcReferencia, fr);
                fr = false;
            }
            if (fechaReferencia != null && !fechaReferencia.isEmpty()) {
                FiscalJson.stringField(sb, "fecha", fechaReferencia, fr);
                fr = false;
            }
            FiscalJson.intField(sb, "formato", 1, fr);
            fr = false;
            FiscalJson.intField(sb, "tipoDocumento", SifenConstants.DOC_TYPE_FACTURA, fr);
            sb.append('}');
            first = false;
        }

        // notaCreditoDebito con motivo
        if (!first) {
            sb.append(',');
        }
        sb.append('"').append(FiscalJson.escapeKey("notaCreditoDebito")).append("\":");
        sb.append('{');
        boolean ncd = true;
        FiscalJson.intField(sb, "motivo", 2, ncd);
        sb.append('}');
        first = false;

        // cliente como objeto anidado
        if (!first) {
            sb.append(',');
        }
        sb.append('"').append(FiscalJson.escapeKey("cliente")).append("\":");
        buildClienteJson(sb, ticket);
        first = false;

        // items como array anidado
        if (!first) {
            sb.append(',');
        }
        sb.append('"').append(FiscalJson.escapeKey("items")).append("\":");
        buildItemsJson(sb, ticket);
        first = false;

        // condicion como objeto anidado
        if (!first) {
            sb.append(',');
        }
        sb.append('"').append(FiscalJson.escapeKey("condicion")).append("\":");
        buildCondicionJson(sb, ticket);
        first = false;

        // usuario como objeto anidado
        if (!first) {
            sb.append(',');
        }
        sb.append('"').append(FiscalJson.escapeKey("usuario")).append("\":");
        buildUsuarioJson(sb, config);
        first = false;

        // extras como objeto anidado
        if (!first) {
            sb.append(',');
        }
        sb.append('"').append(FiscalJson.escapeKey("extras")).append("\":");
        buildExtrasJson(sb, ticket, config);

        FiscalJson.objectClose(sb);
        sb.append(']');
        return sb.toString();
    }

    private static void buildClienteJson(StringBuilder sb, TicketInfo ticket) {
        sb.append('{');
        boolean first = true;

        CustomerInfoExt customer = ticket.getCustomer();
        String ruc = customer != null ? customer.getTaxid() : null;
        String name = customer != null ? customer.getName() : null;
        String fantasyName = customer != null ? customer.getSifenFantasyName() : null;
        String address = customer != null ? customer.getAddress() : null;
        String addressNumber = customer != null ? customer.getSifenAddressNumber() : null;
        String phone = customer != null ? customer.getPhone() : null;
        String phone2 = customer != null ? customer.getPhone2() : null;
        String email = customer != null ? customer.getEmail() : null;

        boolean contribuyente = ruc != null && !ruc.isEmpty() && !"000000".equals(ruc);

        FiscalJson.boolField(sb, "contribuyente", contribuyente, first);
        first = false;

        if (contribuyente) {
            FiscalJson.stringField(sb, "ruc", ruc, first);
            first = false;
        }

        FiscalJson.stringField(sb, "razonSocial", name != null ? name : "SIN NOMBRE", first);
        first = false;

        String displayName = (fantasyName != null && !fantasyName.isEmpty()) ? fantasyName : name;
        FiscalJson.stringField(sb, "nombreFantasia", displayName != null ? displayName : "", first);
        first = false;

        int tipoOperacion;
        if (contribuyente) {
            tipoOperacion = SifenConstants.CUSTOMER_OPERATION_B2B;
        } else {
            String country = customer != null ? customer.getSifenCountryCode() : null;
            tipoOperacion = (country != null && SifenConstants.COUNTRY_PARAGUAY.equals(country))
                    ? SifenConstants.CUSTOMER_OPERATION_B2C : SifenConstants.CUSTOMER_OPERATION_B2F;
        }
        FiscalJson.intField(sb, "tipoOperacion", tipoOperacion, first);
        first = false;

        String countryCode = customer != null ? customer.getSifenCountryCode() : null;
        if (countryCode == null || countryCode.isEmpty()) {
            countryCode = SifenConstants.COUNTRY_PARAGUAY;
        }
        FiscalJson.stringField(sb, "pais", countryCode, first);
        first = false;

        String customerCode = customer != null ? customer.getId() : "000000";
        if (customerCode == null || customerCode.isEmpty()) {
            customerCode = "000000";
        }
        if (customerCode.length() > 15) {
            customerCode = customerCode.substring(0, 15);
        }
        FiscalJson.stringField(sb, "codigo", customerCode, first);
        first = false;

        if (address != null && !address.isEmpty()) {
            FiscalJson.stringField(sb, "direccion", address, first);
            first = false;
        }
        if (addressNumber != null && !addressNumber.isEmpty()) {
            FiscalJson.stringField(sb, "numeroCasa", addressNumber, first);
            first = false;
        }

        Integer deptCode = customer != null ? customer.getSifenDeptCode() : null;
        Integer distCode = customer != null ? customer.getSifenDistCode() : null;
        Integer cityCode = customer != null ? customer.getSifenCityCode() : null;
        if (deptCode != null) {
            FiscalJson.intField(sb, "departamento", deptCode, first);
            first = false;
        }
        if (distCode != null) {
            FiscalJson.intField(sb, "distrito", distCode, first);
            first = false;
        }
        if (cityCode != null) {
            FiscalJson.intField(sb, "ciudad", cityCode, first);
            first = false;
        }

        if (phone != null && !phone.isEmpty()) {
            FiscalJson.stringField(sb, "telefono", phone, first);
            first = false;
        }
        if (phone2 != null && !phone2.isEmpty()) {
            FiscalJson.stringField(sb, "celular", phone2, first);
            first = false;
        }
        if (email != null && !email.isEmpty()) {
            FiscalJson.stringField(sb, "email", email, first);
            first = false;
        }

        Integer taxpayerType = customer != null ? customer.getSifenTaxpayerType() : null;
        if (taxpayerType == null) {
            String cleaned = ruc != null ? ruc.replaceAll("[-\\s.]", "") : "";
            taxpayerType = (cleaned.length() >= 8)
                    ? SifenConstants.TAXPAYER_TYPE_LEGAL : SifenConstants.TAXPAYER_TYPE_NATURAL;
        }
        FiscalJson.intField(sb, "tipoContribuyente", taxpayerType, first);

        sb.append('}');
    }

    private static void buildItemsJson(StringBuilder sb, TicketInfo ticket) {
        List<TicketLineInfo> lines = ticket.getLines();
        if (lines == null || lines.isEmpty()) {
            sb.append("[]");
            return;
        }
        sb.append('[');
        boolean firstItem = true;
        for (TicketLineInfo line : lines) {
            if (!firstItem) {
                sb.append(',');
            }
            firstItem = false;
            sb.append('{');
            boolean first = true;

            String code = line.getProductID() != null ? line.getProductID() : "";
            FiscalJson.stringField(sb, "codigo", code, first);
            first = false;

            String desc = line.getProductName() != null ? line.getProductName() : "";
            FiscalJson.stringField(sb, "descripcion", desc, first);
            first = false;

            double units = line.getMultiply();
            FiscalJson.numberField(sb, "cantidad", units, first, true);
            first = false;

            double price = line.getPrice();
            FiscalJson.numberField(sb, "precioUnitario", price, first, true);
            first = false;

            int ivaTipo = mapIvaTipo(line.getTaxRate());
            FiscalJson.intField(sb, "ivaTipo", ivaTipo, first);
            first = false;

            double ivaProp = 100.0;
            FiscalJson.numberField(sb, "ivaProporcion", ivaProp, first, false);
            first = false;

            double rate = line.getTaxRate();
            FiscalJson.numberField(sb, "iva", rate * 100.0, first, false);
            first = false;

            String ncm = null;
            if (ncm != null && !ncm.isEmpty()) {
                FiscalJson.stringField(sb, "ncm", ncm, first);
                first = false;
            }

            String unitCode = String.valueOf(SifenConstants.UNIT_CODE_UNIT);
            FiscalJson.stringField(sb, "unidadMedida", unitCode, first);

            sb.append('}');
        }
        sb.append(']');
    }

    private static int mapIvaTipo(Double taxRate) {
        if (taxRate == null || taxRate == 0.0) {
            return SifenConstants.IVA_TYPE_EXEMPT;
        }
        return SifenConstants.IVA_TYPE_TAXED;
    }

    private static void buildCondicionJson(StringBuilder sb, TicketInfo ticket) {
        sb.append('{');
        boolean first = true;

        int tipoCondicion = SifenConstants.PAYMENT_CONDITION_CASH;
        List<PaymentInfo> payments = ticket.getPayments();
        if (payments != null) {
            for (PaymentInfo p : payments) {
                if ("debt".equals(p.getName())) {
                    tipoCondicion = SifenConstants.PAYMENT_CONDITION_CREDIT;
                    break;
                }
            }
        }
        FiscalJson.intField(sb, "tipo", tipoCondicion, first);
        first = false;

        sb.append(",\"entregas\":[");
        boolean firstEntrega = true;
        if (payments != null) {
            for (PaymentInfo p : payments) {
                if ("cashin".equals(p.getName()) || "cashout".equals(p.getName())) {
                    continue;
                }
                if (!firstEntrega) {
                    sb.append(',');
                }
                firstEntrega = false;
                sb.append('{');
                boolean f2 = true;
                int medio = mapPaymentMeans(p.getName());
                FiscalJson.intField(sb, "tipo", medio, f2);
                f2 = false;
                FiscalJson.stringField(sb, "moneda", SifenConstants.CURRENCY_PYG, f2);
                f2 = false;
                FiscalJson.numberField(sb, "total", p.getTotal(), f2, true);
                f2 = false;
                FiscalJson.numberField(sb, "vuelto", 0.0, f2, true);
                sb.append('}');
            }
        }
        sb.append(']');

        sb.append('}');
    }

    private static int mapPaymentMeans(String paymentName) {
        if ("cash".equals(paymentName) || "cashrefund".equals(paymentName)) {
            return SifenConstants.PAYMENT_MEANS_CASH;
        }
        return SifenConstants.PAYMENT_MEANS_CASH;
    }

    private static void buildUsuarioJson(StringBuilder sb, FacturaSendConfig config) {
        sb.append('{');
        boolean first = true;

        FiscalJson.stringField(sb, "documentoTipo", "1", first);
        first = false;
        FiscalJson.stringField(sb, "documentoNumero", config != null ? config.getTenantId() : "", first);
        first = false;
        FiscalJson.stringField(sb, "nombre", config != null ? config.getTenantId() : "vendedor", first);
        first = false;
        FiscalJson.stringField(sb, "cargo", "Responsable", first);
        first = false;
        FiscalJson.stringField(sb, "email", "", first);

        sb.append('}');
    }

    private static void buildExtrasJson(StringBuilder sb, TicketInfo ticket, FacturaSendConfig config) {
        sb.append('{');
        boolean first = true;

        FiscalJson.stringField(sb, "vendese_document_id", ticket.getId(), first);
        first = false;
        FiscalJson.stringField(sb, "vendese_ticket_id", ticket.getId(), first);
        first = false;
        FiscalJson.stringField(sb, "terminal", config != null ? config.getTenantId() : "", first);

        sb.append('}');
    }
}
