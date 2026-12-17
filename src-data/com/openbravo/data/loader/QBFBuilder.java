//    uniCenta oPOS  - Touch Friendly Point Of Sale
//    Copyright (c) 2009-2027 @vendese
//    http://
//
//    This file is part of uniCenta oPOS.
//
//    uniCenta oPOS is free software: you can redistribute it and/or modify
//    it under the terms of the GNU General Public License as published by
//    the Free Software Foundation, either version 3 of the License, or
//    (at your option) any later version.
//
//    uniCenta oPOS is distributed in the hope that it will be useful,
//    but WITHOUT ANY WARRANTY; without even the implied warranty of
//    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
//    GNU General Public License for more details.
//
//    You should have received a copy of the GNU General Public License
//    along with uniCenta oPOS.  If not, see <http://www.gnu.org/licenses/>.

package com.openbravo.data.loader;

import com.openbravo.basic.BasicException;

/**
 * QBF (Query By Filter) builder parametrizado. Construye una sentencia SQL con
 * placeholders {@code ?} para los valores de filtro, y devuelve los valores
 * por separado mediante {@link #getParameters(SerializerWrite, Object)}. Esto
 * permite usar {@link PreparedStatement} y evitar inyección SQL en consultas
 * dinámicas.
 */
public class QBFBuilder implements ISQLBuilderParameterized {

    private final String m_sSentNullFilter;
    private final String m_sSentBeginPart;
    private final String m_sSentEndPart;

    private final String[] m_asFindFields;

    public QBFBuilder(String sSentence, String[] asFindFields) {
        int iPos = sSentence.indexOf("?(QBF_FILTER)");
        if (iPos < 0) {
            m_sSentBeginPart = sSentence;
            m_sSentEndPart = "";
            m_sSentNullFilter = sSentence;
        } else {
            m_sSentBeginPart = sSentence.substring(0, iPos);
            m_sSentEndPart = sSentence.substring(iPos + 13);
            m_sSentNullFilter = m_sSentBeginPart + "(1=1)" + m_sSentEndPart;
        }
        m_asFindFields = asFindFields;
    }

    @Override
    public String getSQL(SerializerWrite sw, Object params) throws BasicException {
        QBFParameter mydw = new QBFParameter(m_asFindFields);
        if (sw == null || params == null) {
            return m_sSentNullFilter;
        } else {
            sw.writeValues(mydw, params);
            String sFilter = mydw.getFilter();
            if (sFilter.length() == 0) {
                return m_sSentNullFilter;
            } else {
                return m_sSentBeginPart + "(" + sFilter + ")" + m_sSentEndPart;
            }
        }
    }

    @Override
    public Object[] getParameters(SerializerWrite sw, Object params) throws BasicException {
        QBFParameter mydw = new QBFParameter(m_asFindFields);
        if (sw == null || params == null) {
            return new Object[0];
        } else {
            sw.writeValues(mydw, params);
            return mydw.getParameters();
        }
    }

    private static class QBFParameter implements DataWrite {

        private final String[] m_asFindFields;
        private final QBFCompareEnum[] m_aiCondFields;
        private final Object[] m_aParams;

        public QBFParameter(String[] asFindFields) {
            m_asFindFields = asFindFields;
            m_aiCondFields = new QBFCompareEnum[asFindFields.length];
            m_aParams = new Object[asFindFields.length];

            for (int i = 0; i < m_aParams.length; i++) {
                m_aParams[i] = null;
            }
        }

        @Override
        public void setDouble(int paramIndex, Double dValue) throws BasicException {
            if ((paramIndex - 1) % 2 == 0) {
                throw new BasicException(LocalRes.getIntString("exception.nocompare"));
            } else {
                m_aParams[(paramIndex - 1) / 2] = dValue;
            }
        }

        @Override
        public void setBoolean(int paramIndex, Boolean bValue) throws BasicException {
            if ((paramIndex - 1) % 2 == 0) {
                throw new BasicException(LocalRes.getIntString("exception.nocompare"));
            } else {
                m_aParams[(paramIndex - 1) / 2] = bValue;
            }
        }

        @Override
        public void setInt(int paramIndex, Integer iValue) throws BasicException {
            if ((paramIndex - 1) % 2 == 0) {
                throw new BasicException(LocalRes.getIntString("exception.nocompare"));
            } else {
                m_aParams[(paramIndex - 1) / 2] = iValue;
            }
        }

        @Override
        public void setString(int paramIndex, String sValue) throws BasicException {
            if ((paramIndex - 1) % 2 == 0) {
                throw new BasicException(LocalRes.getIntString("exception.nocompare"));
            } else {
                m_aParams[(paramIndex - 1) / 2] = sValue;
            }
        }

        @Override
        public void setTimestamp(int paramIndex, java.util.Date dValue) throws BasicException {
            if ((paramIndex - 1) % 2 == 0) {
                throw new BasicException(LocalRes.getIntString("exception.nocompare"));
            } else {
                m_aParams[(paramIndex - 1) / 2] = dValue;
            }
        }

        @Override
        public void setBytes(int paramIndex, byte[] value) throws BasicException {
            if ((paramIndex - 1) % 2 == 0) {
                throw new BasicException(LocalRes.getIntString("exception.nocompare"));
            } else {
                throw new BasicException("Param type not allowed");
            }
        }

        @Override
        public void setObject(int paramIndex, Object value) throws BasicException {
            if ((paramIndex - 1) % 2 == 0) {
                if (value instanceof QBFCompareEnum) {
                    m_aiCondFields[(paramIndex - 1) / 2] = (QBFCompareEnum) value;
                } else {
                    throw new BasicException(LocalRes.getIntString("exception.nocompare"));
                }
            } else {
                m_aParams[(paramIndex - 1) / 2] = value;
            }
        }

        public String getFilter() {
            StringBuilder sFilter = new StringBuilder();

            String sItem;
            for (int i = 0; i < m_asFindFields.length; i++) {
                sItem = m_aiCondFields[i].getExpression(m_asFindFields[i], "?");
                if (sItem != null) {
                    if (sFilter.length() > 0) {
                        sFilter.append(" AND ");
                    }
                    sFilter.append(sItem);
                }
            }

            return sFilter.toString();
        }

        public Object[] getParameters() {
            int count = 0;
            for (int i = 0; i < m_aiCondFields.length; i++) {
                if (m_aiCondFields[i] != null && m_aiCondFields[i] != QBFCompareEnum.COMP_NONE) count++;
            }
            Object[] result = new Object[count];
            int j = 0;
            for (int i = 0; i < m_aiCondFields.length; i++) {
                if (m_aiCondFields[i] != null && m_aiCondFields[i] != QBFCompareEnum.COMP_NONE) {
                    result[j++] = m_aParams[i];
                }
            }
            return result;
        }
    }
}
