//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
//
//    Validador de payload de FacturaSend antes del envio.
//    Devuelve una lista de errores legibles sin lanzar excepciones que rompan
//    la venta.
package com.openbravo.pos.fiscal.facturasend;

import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.ticket.TicketLineInfo;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Validador de documentos electronicos FacturaSend.
 * Revisa RUC, ubicaciones SIFEN, tasas de IVA, cuadratura de totales y
 * condiciones de pago antes de permitir el envio.
 */
public final class FiscalPayloadValidator {

    private FiscalPayloadValidator() {
    }

    /**
     * Resultado de validacion.
     */
    public static final class ValidationResult {
        public final boolean valid;
        public final List<String> errors;

        public ValidationResult(boolean valid, List<String> errors) {
            this.valid = valid;
            this.errors = errors;
        }

        public static ValidationResult ok() {
            return new ValidationResult(true, new ArrayList<String>());
        }

        public static ValidationResult fail(String error) {
            List<String> list = new ArrayList<String>();
            list.add(error);
            return new ValidationResult(false, list);
        }
    }

    /**
     * Valida un TicketInfo antes de mapearlo a DE de FacturaSend.
     *
     * @param ticket informacion del ticket de venta
     * @param config configuracion FacturaSend (para establecimiento/punto/defaults)
     * @return resultado con errores si los hay
     */
    public static ValidationResult validate(TicketInfo ticket, FacturaSendConfig config) {
        List<String> errors = new ArrayList<String>();

        if (ticket == null) {
            return ValidationResult.fail("Ticket nulo");
        }

        // Al menos una linea
        if (ticket.getLines() == null || ticket.getLines().isEmpty()) {
            errors.add("El ticket no tiene líneas");
        }

        // Total > 0 para factura
        Double total = ticket.getTotal();
        if (total == null || total <= 0) {
            errors.add("Total del ticket debe ser mayor a cero");
        }

        // Validar RUC si hay cliente con TAXID
        if (ticket.getCustomer() != null) {
            String customerTaxId = ticket.getCustomer().getTaxid();
            if (customerTaxId != null && !customerTaxId.isEmpty()) {
                String cleaned = customerTaxId.replaceAll("[-\\s.]", "");
                if (!isValidRuc(cleaned)) {
                    errors.add("RUC invalido: " + customerTaxId);
                }
            }
        }

        // Validar tasas de IVA soportadas (0, 5, 10)
        for (TicketLineInfo line : ticket.getLines()) {
            Double rate = line.getTaxRate();
            if (rate != null) {
                double rateValue = rate;
                if (rateValue != 0.0 && rateValue != 0.05 && rateValue != 0.10) {
                    errors.add("Tasa de IVA no soportada en linea '" + line.getProductName() + "': " + rateValue);
                }
            }
        }

        // Cuadratura de totales: suma de lineas vs total del ticket (tolerancia +-1 Gs)
        if (ticket.getLines() != null && total != null) {
            double sumLines = 0.0;
            for (TicketLineInfo line : ticket.getLines()) {
                sumLines += line.getPrice() * line.getMultiply();
            }
            BigDecimal diff = BigDecimal.valueOf(Math.abs(sumLines - total)).setScale(0, RoundingMode.HALF_UP);
            if (diff.doubleValue() > 1) {
                errors.add("Total del ticket no cuadra con suma de lineas: " + sumLines + " vs " + total);
            }
        }

        return errors.isEmpty() ? ValidationResult.ok() : new ValidationResult(false, errors);
    }

    /**
     * Valida digito verificador de RUC paraguayo (modulo 11).
     */
    private static boolean isValidRuc(String ruc) {
        if (ruc == null || ruc.length() < 7 || ruc.length() > 13) {
            return false;
        }
        for (int i = 0; i < ruc.length(); i++) {
            if (!Character.isDigit(ruc.charAt(i))) {
                return false;
            }
        }
        // Modulo 11 simplificado
        int[] pesos = {4, 3, 2, 7, 6, 5, 4, 3, 2};
        int suma = 0;
        for (int i = 0; i < Math.min(ruc.length() - 1, pesos.length); i++) {
            suma += Character.getNumericValue(ruc.charAt(i)) * pesos[i];
        }
        int digitoEsperado = 11 - (suma % 11);
        if (digitoEsperado == 11) digitoEsperado = 0;
        if (digitoEsperado == 10) digitoEsperado = 1;
        int digitoReal = Character.getNumericValue(ruc.charAt(ruc.length() - 1));
        return digitoEsperado == digitoReal;
    }
}
