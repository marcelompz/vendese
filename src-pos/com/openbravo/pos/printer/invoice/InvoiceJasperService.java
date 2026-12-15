//    @vendese - Touch Friendly Point Of Sale
//    Fork of uniCenta oPOS - Copyright (c) 2009-2014 uniCenta & previous Openbravo POS works
//
//    This file is part of @vendese and is licensed under the GNU GPL v3.
//    See LICENSE.md for the full license text.

package com.openbravo.pos.printer.invoice;

import com.openbravo.format.Formats;
import com.openbravo.pos.reports.JasperReportLoader;
import com.openbravo.pos.ticket.TicketInfo;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.awt.image.BufferedImage;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.print.PrintService;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperPrintManager;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;

/**
 * Factura preimpresa renderizada con JasperReports (diseño visual en
 * Jaspersoft Studio). Se activa con {@code machine.invoice.jasper=true} y es
 * alternativa a {@link InvoicePrintService} (render Java2D en mm).
 *
 * <p>La plantilla {@code reports/invoice.jrxml} usa el tamaño del formulario y
 * márgenes 0. El detalle se rellena hasta {@link #MAX_LINES} líneas para que la
 * banda de totales quede en una posición fija sobre el preimpreso.</p>
 */
public final class InvoiceJasperService {

    private static final Logger LOGGER = Logger.getLogger(InvoiceJasperService.class.getName());
    private static final String REPORT_PATH = "/com/openbravo/reports/invoice";
    private static final int MAX_LINES = 18;
    private static final float ZOOM = 2.0f;

    private final Properties properties;
    private final JasperReport report;
    private final InvoiceTemplate template;

    public InvoiceJasperService(Properties properties) {
        this(properties, InvoiceTemplate.load(), loadReport());
    }

    /** Constructor con reporte y plantilla inyectados, útil para pruebas. */
    public InvoiceJasperService(Properties properties, InvoiceTemplate template, JasperReport report) {
        this.properties = properties == null ? new Properties() : properties;
        this.template = template == null ? InvoiceTemplate.load() : template;
        this.report = report;
    }

    private static JasperReport loadReport() {
        try {
            return JasperReportLoader.load(InvoiceJasperService.class, REPORT_PATH);
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "No se pudo cargar " + REPORT_PATH + ".jrxml", e);
            return null;
        }
    }

    public boolean isEnabled() {
        return Boolean.parseBoolean(properties.getProperty("machine.invoice.jasper", "false"));
    }

    /** Imprime solo si la opción está activada; nunca lanza hacia la UI. */
    public boolean printIfEnabled(TicketInfo ticket) {
        if (!isEnabled()) {
            return false;
        }
        return print(ticket);
    }

    /** Rellena el reporte y lo imprime sobre la impresora configurada. */
    public boolean print(TicketInfo ticket) {
        if (ticket == null || report == null) {
            return false;
        }
        try {
            InvoiceData data = InvoiceData.fromTicket(ticket);

            Map<String, Object> params = new HashMap<String, Object>();
            params.put("documentNumber", data.getDocumentNumber());
            params.put("date", data.getDateText());
            params.put("saleCondition", data.getSaleCondition());
            params.put("customerName", data.getCustomerName());
            params.put("customerRuc", data.getCustomerRuc());
            params.put("address", data.getAddress());
            params.put("phone", data.getPhone());
            params.put("exemptTotal", currency(data.getExemptTotal()));
            params.put("tax5Total", currency(data.getTax5Total()));
            params.put("tax10Total", currency(data.getTax10Total()));
            params.put("tax5Amount", currency(data.getTax5Amount()));
            params.put("tax10Amount", currency(data.getTax10Amount()));
            params.put("grandTotal", currency(data.getGrandTotal()));
            params.put("amountInWords", data.getAmountInWords());

            List<Map<String, ?>> rows = new ArrayList<Map<String, ?>>();
            for (InvoiceData.Line line : data.getLines()) {
                Map<String, Object> row = new HashMap<String, Object>();
                row.put("qty", quantity(line.getQuantity()));
                row.put("description", line.getDescription());
                row.put("unitPrice", currency(line.getUnitPrice()));
                boolean exempt = line.getBucket() == InvoiceData.TaxBucket.EXEMPT;
                boolean tax5 = line.getBucket() == InvoiceData.TaxBucket.TAX5;
                row.put("amountExempt", exempt ? currency(line.getAmount()) : "");
                row.put("amountTax5", tax5 ? currency(line.getAmount()) : "");
                row.put("amountTax10", (!exempt && !tax5) ? currency(line.getAmount()) : "");
                rows.add(row);
            }
            padRows(rows);

            JasperPrint jasperPrint = JasperFillManager.fillReport(
                    report, params, new JRMapCollectionDataSource(rows));

            Image page = JasperPrintManager.printPageToImage(jasperPrint, 0, ZOOM);
            if (page == null) {
                return false;
            }
            BufferedImage image = toBufferedImage(page);

            double width = template.mmToPoints(template.getPageWidthMm());
            double height = template.mmToPoints(template.getPageHeightMm());
            Paper paper = new Paper();
            paper.setSize(width, height);
            paper.setImageableArea(0.0, 0.0, width, height);

            PrinterJob job = PrinterJob.getPrinterJob();
            configurePrinter(job);
            PageFormat pageFormat = job.defaultPage();
            pageFormat.setPaper(paper);
            pageFormat.setOrientation(PageFormat.PORTRAIT);

            final BufferedImage finalImage = image;
            final double finalWidth = width;
            final double finalHeight = height;
            job.setPrintable(new java.awt.print.Printable() {
                @Override
                public int print(java.awt.Graphics g, PageFormat pf, int pageIndex) {
                    if (pageIndex > 0) {
                        return java.awt.print.Printable.NO_SUCH_PAGE;
                    }
                    g.drawImage(finalImage, 0, 0, (int) finalWidth, (int) finalHeight, null);
                    return java.awt.print.Printable.PAGE_EXISTS;
                }
            }, pageFormat);
            job.print();
            return true;
        } catch (JRException e) {
            LOGGER.log(Level.WARNING, "No se pudo renderizar la factura Jasper", e);
        } catch (PrinterException e) {
            LOGGER.log(Level.WARNING, "No se pudo imprimir la factura Jasper", e);
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "No se pudo preparar la factura Jasper", e);
        }
        return false;
    }

    /**
     * Rellena la lista de detalle hasta {@link #MAX_LINES} con filas en blanco
     * para que la banda de totales quede en posición fija. Cada clave va con
     * cadena vacía (no ausente): JR 4.5 pinta literal {@code "null"} los campos
     * sin valor en las filas de relleno.
     */
    static void padRows(List<Map<String, ?>> rows) {
        while (rows.size() < MAX_LINES) {
            Map<String, Object> blank = new HashMap<String, Object>();
            blank.put("qty", "");
            blank.put("description", "");
            blank.put("unitPrice", "");
            blank.put("amountExempt", "");
            blank.put("amountTax5", "");
            blank.put("amountTax10", "");
            rows.add(blank);
        }
    }

    private static String currency(double value) {
        return Formats.CURRENCY.formatValue(value);
    }

    private static String quantity(double value) {
        return new DecimalFormat("0.##").format(value);
    }

    private static BufferedImage toBufferedImage(Image image) {
        int width = image.getWidth(null);
        int height = image.getHeight(null);
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(image, 0, 0, null);
        g.dispose();
        return out;
    }

    private void configurePrinter(PrinterJob job) {
        String name = properties.getProperty("machine.invoice.printername", "(Default)");
        if (name == null || name.length() == 0 || "(Default)".equals(name)) {
            return;
        }
        PrintService[] services = PrinterJob.lookupPrintServices();
        for (PrintService service : services) {
            if (service.getName().equals(name)) {
                try {
                    job.setPrintService(service);
                } catch (PrinterException e) {
                    LOGGER.log(Level.WARNING, "No se pudo seleccionar la impresora " + name, e);
                }
                return;
            }
        }
        LOGGER.warning("No se encontró la impresora de facturas " + name + "; se usa la predeterminada");
    }
}