package com.openbravo.pos.ticket;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.DataField;
import com.openbravo.data.loader.DataRead;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import org.junit.Test;

/**
 * Characterization tests for the row-to-product mapping used by
 * {@code DataLogicSales.getProductsRow()}, without a database.
 */
public class ProductInfoExtMappingTest {

    private static final double DELTA = 0.0000001;

    @Test
    public void mapsCoreProductFields() throws BasicException {
        ProductInfoExt product = read(base()
                .with(1, "prod-1")
                .with(2, "REF-1")
                .with(3, "1234567890123")
                .with(4, "Cafe molido")
                .with(7, 5.5)
                .with(8, 12.1)
                .with(9, "IVA21")
                .with(10, "BEBIDAS")
                .with(11, "ATTRSET"));

        assertEquals("prod-1", product.getID());
        assertEquals("REF-1", product.getReference());
        assertEquals("1234567890123", product.getCode());
        assertEquals("Cafe molido", product.getName());
        assertEquals(5.5, product.getPriceBuy(), DELTA);
        assertEquals(12.1, product.getPriceSell(), DELTA);
        assertEquals("IVA21", product.getTaxCategoryID());
        assertEquals("BEBIDAS", product.getCategoryID());
        assertEquals("ATTRSET", product.getAttributeSetID());
    }

    @Test
    public void mapsPresentationAndBehaviorFlags() throws BasicException {
        ProductInfoExt product = read(base()
                .with(5, Boolean.TRUE)
                .with(6, Boolean.TRUE)
                .with(14, Boolean.TRUE)
                .with(15, Boolean.TRUE)
                .with(16, "<b>Cafe</b>")
                .with(17, Boolean.TRUE)
                .with(18, Boolean.TRUE)
                .with(19, "Servir caliente")
                .with(20, Boolean.TRUE));

        assertTrue(product.isCom());
        assertTrue(product.isScale());
        assertTrue(product.isKitchen());
        assertTrue(product.isService());
        assertEquals("<b>Cafe</b>", product.getDisplay());
        assertTrue(product.isVprice());
        assertTrue(product.isVerpatrib());
        assertEquals("Servir caliente", product.getTextTip());
        assertTrue(product.getWarranty());
    }

    @Test
    public void mapsPropertiesBlobAndKeepsNullImage() throws BasicException, IOException {
        Properties properties = new Properties();
        properties.setProperty("product.name", "Cafe molido");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        properties.storeToXML(out, "test", "UTF-8");

        ProductInfoExt product = read(base()
                .with(12, null)
                .with(13, out.toByteArray()));

        assertNull(product.getImage());
        assertEquals("Cafe molido", product.getProperties().getProperty("product.name"));
        assertFalse(product.getProperties().isEmpty());
    }

    @Test
    public void mapsStockUnits() throws BasicException {
        ProductInfoExt product = read(base().with(21, 7.5));
        assertEquals(7.5, product.getStockUnits(), DELTA);
    }

    private static ProductInfoExt read(DataRead row) throws BasicException {
        return (ProductInfoExt) ProductInfoExt.getSerializerRead().readValues(row);
    }

    /** All columns required by the serializer, with neutral defaults. */
    private static FakeDataRead base() {
        return new FakeDataRead()
                .with(1, "id")
                .with(2, "ref")
                .with(3, "code")
                .with(4, "name")
                .with(5, Boolean.FALSE)
                .with(6, Boolean.FALSE)
                .with(7, 0.0)
                .with(8, 0.0)
                .with(9, "TAX")
                .with(10, "CAT")
                .with(11, null)
                .with(12, null)
                .with(13, null)
                .with(14, Boolean.FALSE)
                .with(15, Boolean.FALSE)
                .with(16, null)
                .with(17, Boolean.FALSE)
                .with(18, Boolean.FALSE)
                .with(19, null)
                .with(20, Boolean.FALSE)
                .with(21, 0.0);
    }

    private static final class FakeDataRead implements DataRead {

        private final Map<Integer, Object> values = new HashMap<Integer, Object>();

        FakeDataRead with(int column, Object value) {
            values.put(column, value);
            return this;
        }

        @Override
        public Integer getInt(int columnIndex) throws BasicException {
            return (Integer) values.get(columnIndex);
        }

        @Override
        public String getString(int columnIndex) throws BasicException {
            return (String) values.get(columnIndex);
        }

        @Override
        public Double getDouble(int columnIndex) throws BasicException {
            return (Double) values.get(columnIndex);
        }

        @Override
        public Boolean getBoolean(int columnIndex) throws BasicException {
            return (Boolean) values.get(columnIndex);
        }

        @Override
        public Date getTimestamp(int columnIndex) throws BasicException {
            return (Date) values.get(columnIndex);
        }

        @Override
        public byte[] getBytes(int columnIndex) throws BasicException {
            return (byte[]) values.get(columnIndex);
        }

        @Override
        public Object getObject(int columnIndex) throws BasicException {
            return values.get(columnIndex);
        }

        @Override
        public DataField[] getDataField() throws BasicException {
            return null;
        }
    }
}
