package com.openbravo.data.loader;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

/**
 * Regression tests for QBF (Query By Filter) builder placeholder substitution.
 */
public class QBFBuilderTest {

    @Test
    public void nullParamsReturnsNullFilterSentence() throws Exception {
        QBFBuilder builder = new QBFBuilder("SELECT * FROM TICKETS ?(QBF_FILTER)", new String[] {"TICKETID"});
        String sql = builder.getSQL(null, null);
        assertEquals("SELECT * FROM TICKETS (1=1)", sql);
        Object[] params = builder.getParameters(null, null);
        assertEquals(0, params.length);
    }

    @Test
    public void emptyFilterReturnsNullFilterSentence() throws Exception {
        QBFBuilder builder = new QBFBuilder("SELECT * FROM TICKETS ?(QBF_FILTER)", new String[] {"TICKETID"});
        SerializerWrite sw = new SerializerWriteBasic(new Datas[] {Datas.OBJECT, Datas.STRING});
        String sql = builder.getSQL(sw, new Object[] {QBFCompareEnum.COMP_NONE, "value"});
        assertEquals("SELECT * FROM TICKETS (1=1)", sql);
        Object[] params = builder.getParameters(sw, new Object[] {QBFCompareEnum.COMP_NONE, "value"});
        assertEquals(0, params.length);
    }

    @Test
    public void equalsFilterIsInserted() throws Exception {
        QBFBuilder builder = new QBFBuilder("SELECT * FROM TICKETS ?(QBF_FILTER)", new String[] {"TICKETID"});
        SerializerWrite sw = new SerializerWriteBasic(new Datas[] {Datas.OBJECT, Datas.STRING});
        String sql = builder.getSQL(sw, new Object[] {QBFCompareEnum.COMP_EQUALS, "T-001"});
        assertEquals("SELECT * FROM TICKETS (TICKETID = ?)", sql);
        Object[] params = builder.getParameters(sw, new Object[] {QBFCompareEnum.COMP_EQUALS, "T-001"});
        assertEquals(1, params.length);
        assertEquals("T-001", params[0]);
    }

    @Test
    public void likeFilterIsInserted() throws Exception {
        QBFBuilder builder = new QBFBuilder("SELECT * FROM TICKETS ?(QBF_FILTER)", new String[] {"TICKETID"});
        SerializerWrite sw = new SerializerWriteBasic(new Datas[] {Datas.OBJECT, Datas.STRING});
        String sql = builder.getSQL(sw, new Object[] {QBFCompareEnum.COMP_RE, "T-00%"});
        assertEquals("SELECT * FROM TICKETS (TICKETID LIKE ?)", sql);
        Object[] params = builder.getParameters(sw, new Object[] {QBFCompareEnum.COMP_RE, "T-00%"});
        assertEquals(1, params.length);
        assertEquals("T-00%", params[0]);
    }

    @Test
    public void multipleFieldsAreCombinedWithAnd() throws Exception {
        QBFBuilder builder = new QBFBuilder("SELECT * FROM TICKETS ?(QBF_FILTER)", new String[] {"TICKETID", "CUSTOMER"});
        SerializerWrite sw = new SerializerWriteBasic(new Datas[] {Datas.OBJECT, Datas.STRING, Datas.OBJECT, Datas.STRING});
        String sql = builder.getSQL(sw, new Object[] {
            QBFCompareEnum.COMP_EQUALS, "T-001",
            QBFCompareEnum.COMP_RE, "C%"
        });
        assertEquals("SELECT * FROM TICKETS (TICKETID = ? AND CUSTOMER LIKE ?)", sql);
        Object[] params = builder.getParameters(sw, new Object[] {
            QBFCompareEnum.COMP_EQUALS, "T-001",
            QBFCompareEnum.COMP_RE, "C%"
        });
        assertEquals(2, params.length);
        assertEquals("T-001", params[0]);
        assertEquals("C%", params[1]);
    }

    @Test
    public void sentenceWithoutQbfFilterPlaceholderAppendsFilter() throws Exception {
        QBFBuilder builder = new QBFBuilder("SELECT * FROM TICKETS", new String[] {"TICKETID"});
        SerializerWrite sw = new SerializerWriteBasic(new Datas[] {Datas.OBJECT, Datas.STRING});
        String sql = builder.getSQL(sw, new Object[] {QBFCompareEnum.COMP_EQUALS, "T-001"});
        assertEquals("SELECT * FROM TICKETS(TICKETID = ?)", sql);
        Object[] params = builder.getParameters(sw, new Object[] {QBFCompareEnum.COMP_EQUALS, "T-001"});
        assertEquals(1, params.length);
        assertEquals("T-001", params[0]);
    }
}
