package com.openbravo.data.loader;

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
    }

    @Test
    public void emptyFilterReturnsNullFilterSentence() throws Exception {
        QBFBuilder builder = new QBFBuilder("SELECT * FROM TICKETS ?(QBF_FILTER)", new String[] {"TICKETID"});
        SerializerWrite sw = new SerializerWriteBasic(new Datas[] {Datas.OBJECT, Datas.STRING});
        String sql = builder.getSQL(sw, new Object[] {QBFCompareEnum.COMP_NONE, "value"});
        assertEquals("SELECT * FROM TICKETS (1=1)", sql);
    }

    @Test
    public void equalsFilterIsInserted() throws Exception {
        QBFBuilder builder = new QBFBuilder("SELECT * FROM TICKETS ?(QBF_FILTER)", new String[] {"TICKETID"});
        SerializerWrite sw = new SerializerWriteBasic(new Datas[] {Datas.OBJECT, Datas.STRING});
        String sql = builder.getSQL(sw, new Object[] {QBFCompareEnum.COMP_EQUALS, "T-001"});
        assertEquals("SELECT * FROM TICKETS (TICKETID = 'T-001')", sql);
    }

    @Test
    public void likeFilterIsInserted() throws Exception {
        QBFBuilder builder = new QBFBuilder("SELECT * FROM TICKETS ?(QBF_FILTER)", new String[] {"TICKETID"});
        SerializerWrite sw = new SerializerWriteBasic(new Datas[] {Datas.OBJECT, Datas.STRING});
        String sql = builder.getSQL(sw, new Object[] {QBFCompareEnum.COMP_RE, "T-00%"});
        assertEquals("SELECT * FROM TICKETS (TICKETID LIKE 'T-00%')", sql);
    }

    @Test
    public void multipleFieldsAreCombinedWithAnd() throws Exception {
        QBFBuilder builder = new QBFBuilder("SELECT * FROM TICKETS ?(QBF_FILTER)", new String[] {"TICKETID", "CUSTOMER"});
        SerializerWrite sw = new SerializerWriteBasic(new Datas[] {Datas.OBJECT, Datas.STRING, Datas.OBJECT, Datas.STRING});
        String sql = builder.getSQL(sw, new Object[] {
            QBFCompareEnum.COMP_EQUALS, "T-001",
            QBFCompareEnum.COMP_RE, "C%"
        });
        assertEquals("SELECT * FROM TICKETS (TICKETID = 'T-001' AND CUSTOMER LIKE 'C%')", sql);
    }

    @Test
    public void sentenceWithoutQbfFilterPlaceholderAppendsFilter() throws Exception {
        QBFBuilder builder = new QBFBuilder("SELECT * FROM TICKETS", new String[] {"TICKETID"});
        SerializerWrite sw = new SerializerWriteBasic(new Datas[] {Datas.OBJECT, Datas.STRING});
        String sql = builder.getSQL(sw, new Object[] {QBFCompareEnum.COMP_EQUALS, "T-001"});
        assertEquals("SELECT * FROM TICKETS(TICKETID = 'T-001')", sql);
    }
}
