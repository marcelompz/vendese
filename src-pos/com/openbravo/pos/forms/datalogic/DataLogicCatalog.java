//    uniCenta oPOS  - Touch Friendly Point Of Sale
//    Copyright (c) 2009-2014 uniCenta & previous Openbravo POS works
//    http://www.unicenta.com
//
//    This file is part of uniCenta oPOS
//
//    uniCenta oPOS is free software: you can redistribute it and/or modify
//    it under the terms of the GNU General Public License as published by
//    the Free Software Foundation, either version 3 of the License, or
//    (at your option) any later version.
//
//   uniCenta oPOS is distributed in the hope that it will be useful,
//    but WITHOUT ANY WARRANTY; without even the implied warranty of
//    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
//    GNU General Public License for more details.
//
//    You should have received a copy of the GNU General Public License
//    along with uniCenta oPOS.  If not, see <http://www.gnu.org/licenses/>.

package com.openbravo.pos.forms.datalogic;

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.*;
import com.openbravo.data.model.Field;
import com.openbravo.data.model.Row;
import com.openbravo.format.Formats;
import com.openbravo.pos.forms.AppLocal;
import com.openbravo.pos.inventory.*;
import com.openbravo.pos.promotion.PromoInfo;
import com.openbravo.pos.promotion.PromoTypeInfo;
import com.openbravo.pos.ticket.CategoryInfo;
import com.openbravo.pos.ticket.ProductInfoExt;
import com.openbravo.pos.ticket.PriceBreakInfo;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

public class DataLogicCatalog {

    protected Session s;
    protected Datas[] stockdiaryDatas;
    protected Datas[] stockdatas;
    protected Row productsRow;
    private static final Logger logger = Logger.getLogger("com.openbravo.pos.forms.datalogic.DataLogicCatalog");

    public DataLogicCatalog() {
        stockdiaryDatas = new Datas[] {
            Datas.STRING,
            Datas.TIMESTAMP,
            Datas.INT,
            Datas.STRING,
            Datas.STRING,
            Datas.STRING,
            Datas.DOUBLE,
            Datas.DOUBLE,
            Datas.STRING};
        stockdatas = new Datas[] {
            Datas.STRING,
            Datas.STRING,
            Datas.STRING,
            Datas.DOUBLE,
            Datas.DOUBLE,
            Datas.DOUBLE};

        productsRow = new Row(
                new Field("ID", Datas.STRING, Formats.STRING),
                new Field(AppLocal.getIntString("label.prodref"), Datas.STRING, Formats.STRING, true, true, true),
                new Field(AppLocal.getIntString("label.prodbarcode"), Datas.STRING, Formats.STRING, false, true, true),
                new Field(AppLocal.getIntString("label.prodname"), Datas.STRING, Formats.STRING, true, true, true),
                new Field("ISCOM", Datas.BOOLEAN, Formats.BOOLEAN),
                new Field("ISSCALE", Datas.BOOLEAN, Formats.BOOLEAN),
                new Field(AppLocal.getIntString("label.prodpricebuy"), Datas.DOUBLE, Formats.CURRENCY, false, true, true),
                new Field(AppLocal.getIntString("label.prodpricesell"), Datas.DOUBLE, Formats.CURRENCY, false, true, true),
                new Field(AppLocal.getIntString("label.prodcategory"), Datas.STRING, Formats.STRING, false, false, true),
                new Field(AppLocal.getIntString("label.taxcategory"), Datas.STRING, Formats.STRING, false, false, true),
                new Field(AppLocal.getIntString("label.attributeset"), Datas.STRING, Formats.STRING, false, false, true),
                new Field("IMAGE", Datas.IMAGE, Formats.NULL),
                new Field("STOCKCOST", Datas.DOUBLE, Formats.CURRENCY),
                new Field("STOCKVOLUME", Datas.DOUBLE, Formats.DOUBLE),
                new Field("ISCATALOG", Datas.BOOLEAN, Formats.BOOLEAN),
                new Field("CATORDER", Datas.INT, Formats.INT),
                new Field("PROPERTIES", Datas.BYTES, Formats.NULL),
                new Field("ISKITCHEN", Datas.BOOLEAN, Formats.BOOLEAN),
                new Field("ISSERVICE", Datas.BOOLEAN, Formats.BOOLEAN),
                new Field(AppLocal.getIntString("label.display"), Datas.STRING, Formats.STRING, false, true, true),
                new Field("ISVPRICE", Datas.BOOLEAN, Formats.BOOLEAN),
                new Field("ISVERPATRIB", Datas.BOOLEAN, Formats.BOOLEAN),
                new Field("TEXTTIP", Datas.STRING, Formats.STRING),
                new Field("WARRANTY", Datas.BOOLEAN, Formats.BOOLEAN),
                new Field(AppLocal.getIntString("label.stockunits"), Datas.DOUBLE, Formats.DOUBLE)
        );
    }

    public void init(Session s) {
        this.s = s;
    }

    public final Row getProductsRow() {
        return productsRow;
    }

    public final List<PriceBreakInfo> getPriceBreaks(String productId) throws BasicException {
        return new PreparedSentence(s,
                "SELECT ID, PRODUCT, MINQUANTITY, PRICESELL FROM PRODUCTS_PRICEBREAKS "
                + "WHERE PRODUCT = ? ORDER BY MINQUANTITY",
                SerializerWriteString.INSTANCE,
                PriceBreakInfo.getSerializerRead()).list(productId);
    }

    @SuppressWarnings("unchecked")
    public void savePriceBreaksInTransaction(Object[] params) throws BasicException {
        if (params == null || params.length < 26) {
            return;
        }
        String productId = (String) params[0];
        Object value = params[25];
        try {
            new PreparedSentence(s,
                    "DELETE FROM PRODUCTS_PRICEBREAKS WHERE PRODUCT = ?",
                    SerializerWriteString.INSTANCE).exec(productId);
            if (value instanceof java.util.List) {
                for (Object item : (java.util.List<?>) value) {
                    PriceBreakInfo b = (PriceBreakInfo) item;
                    new PreparedSentence(s,
                            "INSERT INTO PRODUCTS_PRICEBREAKS (ID, PRODUCT, MINQUANTITY, PRICESELL) "
                            + "VALUES (?, ?, ?, ?)",
                            new SerializerWriteBasic(PriceBreakInfo.FIELDS))
                            .exec(new Object[] {UUID.randomUUID().toString(), productId,
                                 b.getMinQuantity(), b.getPriceSell()});
                }
            }
        } catch (BasicException e) {
            logger.log(Level.SEVERE, "Cannot save quantity price tiers for product " + productId, e);
            throw e;
        }
    }

    public final SentenceExec setPriceBreaks(final String productId, final List<PriceBreakInfo> breaks) {
        return new SentenceExecTransaction(s) {
            @Override
            public int execInTransaction(Object params) throws BasicException {
                new PreparedSentence(s,
                        "DELETE FROM PRODUCTS_PRICEBREAKS WHERE PRODUCT = ?",
                        SerializerWriteString.INSTANCE).exec(productId);
                if (breaks != null) {
                    for (PriceBreakInfo b : breaks) {
                        new PreparedSentence(s,
                                "INSERT INTO PRODUCTS_PRICEBREAKS (ID, PRODUCT, MINQUANTITY, PRICESELL) "
                                + "VALUES (?, ?, ?, ?)",
                                new SerializerWriteBasic(PriceBreakInfo.FIELDS))
                                .exec(new Object[] {UUID.randomUUID().toString(), productId,
                                     b.getMinQuantity(), b.getPriceSell()});
                    }
                }
                return 1;
            }
        };
    }

    public final ProductInfoExt getProductInfo(String id) throws BasicException {
	return (ProductInfoExt) new PreparedSentence(s
		, "SELECT "
                + "PRODUCTS.ID, PRODUCTS.REFERENCE, PRODUCTS.CODE, PRODUCTS.NAME, "
                + "PRODUCTS.ISCOM, PRODUCTS.ISSCALE, "
                + "PRODUCTS.PRICEBUY, PRODUCTS.PRICESELL, "
                + "PRODUCTS.TAXCAT, PRODUCTS.CATEGORY, "
                + "PRODUCTS.ATTRIBUTESET_ID, "
                + "PRODUCTS.IMAGE, "
                + "PRODUCTS.ATTRIBUTES, "
                + "PRODUCTS.ISKITCHEN, PRODUCTS.ISSERVICE, "
                + "PRODUCTS.DISPLAY, "
                + "PRODUCTS.ISVPRICE, PRODUCTS.ISVERPATRIB, "
                + "PRODUCTS.TEXTTIP, PRODUCTS.WARRANTY, "
                + "STOCKCURRENT.UNITS "
                + "FROM PRODUCTS LEFT OUTER JOIN STOCKCURRENT ON (STOCKCURRENT.PRODUCT = PRODUCTS.ID) "
                + "WHERE PRODUCTS.ID = ? "
                + "GROUP BY PRODUCTS.ID, PRODUCTS.REFERENCE, PRODUCTS.NAME"
		, SerializerWriteString.INSTANCE
		, ProductInfoExt.getSerializerRead()).find(id);
    }

    public final ProductInfoExt getProductInfoByCode(String sCode) throws BasicException {
	return (ProductInfoExt) new PreparedSentence(s
		, "SELECT "
                + "PRODUCTS.ID, PRODUCTS.REFERENCE, PRODUCTS.CODE, PRODUCTS.NAME, "
                + "PRODUCTS.ISCOM, PRODUCTS.ISSCALE, "
                + "PRODUCTS.PRICEBUY, PRODUCTS.PRICESELL, "
                + "PRODUCTS.TAXCAT, PRODUCTS.CATEGORY, "
                + "PRODUCTS.ATTRIBUTESET_ID, "
                + "PRODUCTS.IMAGE, "
                + "PRODUCTS.ATTRIBUTES, "
                + "PRODUCTS.ISKITCHEN, PRODUCTS.ISSERVICE, "
                + "PRODUCTS.DISPLAY, "
                + "PRODUCTS.ISVPRICE, PRODUCTS.ISVERPATRIB, "
                + "PRODUCTS.TEXTTIP, PRODUCTS.WARRANTY, "
                + "STOCKCURRENT.UNITS "
                + "FROM PRODUCTS LEFT OUTER JOIN STOCKCURRENT ON (STOCKCURRENT.PRODUCT = PRODUCTS.ID) "
                + "WHERE PRODUCTS.CODE = ?"
		, SerializerWriteString.INSTANCE
		, ProductInfoExt.getSerializerRead()).find(sCode);
    }

    public final ProductInfoExt getProductInfoByReference(String sReference) throws BasicException {
	return (ProductInfoExt) new PreparedSentence(s
		, "SELECT "
                + "PRODUCTS.ID, PRODUCTS.REFERENCE, PRODUCTS.CODE, PRODUCTS.NAME, "
                + "PRODUCTS.ISCOM, PRODUCTS.ISSCALE, "
                + "PRODUCTS.PRICEBUY, PRODUCTS.PRICESELL, "
                + "PRODUCTS.TAXCAT, PRODUCTS.CATEGORY, "
                + "PRODUCTS.ATTRIBUTESET_ID, "
                + "PRODUCTS.IMAGE, "
                + "PRODUCTS.ATTRIBUTES, "
                + "PRODUCTS.ISKITCHEN, PRODUCTS.ISSERVICE, "
                + "PRODUCTS.DISPLAY, "
                + "PRODUCTS.ISVPRICE, PRODUCTS.ISVERPATRIB, "
                + "PRODUCTS.TEXTTIP, PRODUCTS.WARRANTY, "
                + "STOCKCURRENT.UNITS "
                + "FROM PRODUCTS LEFT OUTER JOIN STOCKCURRENT ON (STOCKCURRENT.PRODUCT = PRODUCTS.ID) "
                + "WHERE PRODUCTS.REFERENCE = ?"
		, SerializerWriteString.INSTANCE
		, ProductInfoExt.getSerializerRead()).find(sReference);
    }

    /**
     * Devuelve el identificador del producto generico de venta (control de
     * precio manual). Las instalaciones Derby usan el ID largo sembrado por
     * Derby-create.sql y las instalaciones SQLite legacy usan {@code xxx999}.
     *
     * @return ID existente en PRODUCTS, o el ID Derby por defecto
     * @throws BasicException si falla la consulta
     */
    public final String getGenericProductID() throws BasicException {
        Object id = new PreparedSentence(s,
                "SELECT ID FROM PRODUCTS WHERE ID IN (?, ?) "
                + "ORDER BY CASE WHEN ID = ? THEN 0 ELSE 1 END",
                new SerializerWriteBasic(new Datas[] {Datas.STRING, Datas.STRING, Datas.STRING}),
                SerializerReadString.INSTANCE).find(new Object[] {
                    "xxx999_999xxx_x9x9x9", "xxx999", "xxx999_999xxx_x9x9x9"});
        return id == null ? "xxx999_999xxx_x9x9x9" : (String) id;
    }

    public final List<CategoryInfo> getRootCategories() throws BasicException {
       return new PreparedSentence(s
        , "SELECT "
            + "ID, "
            + "NAME, "
            + "IMAGE, "
            + "TEXTTIP, "
            + "CATSHOWNAME "
            + "FROM CATEGORIES "
            + "WHERE PARENTID IS NULL AND CATSHOWNAME = " + s.DB.TRUE() + " "
            + "ORDER BY NAME"
        , null
        , CategoryInfo.getSerializerRead()).list();
    }

    public final List<CategoryInfo> getSubcategories(String category) throws BasicException  {
        return new PreparedSentence(s
            , "SELECT "
                + "ID, "
                + "NAME, "
                + "IMAGE, "
                + "TEXTTIP, "
                + "CATSHOWNAME "
                + "FROM CATEGORIES WHERE PARENTID = ? ORDER BY NAME"
            , SerializerWriteString.INSTANCE
            , CategoryInfo.getSerializerRead()).list(category);
    }

    public List<ProductInfoExt> getProductCatalog(String category) throws BasicException  {
	return new PreparedSentence(s
		, "SELECT "
                + "P.ID, "
                + "P.REFERENCE, "
                + "P.CODE, "
                + "P.NAME, "
                + "P.ISCOM, "
                + "P.ISSCALE, "
                + "P.PRICEBUY, "
                + "P.PRICESELL, "
                + "P.TAXCAT, "
                + "P.CATEGORY, "
                + "P.ATTRIBUTESET_ID, "
                + "P.IMAGE, "
                + "P.ATTRIBUTES, "
                + "P.ISKITCHEN, "
                + "P.ISSERVICE, "
                + "P.DISPLAY, "
                + "P.ISVPRICE, "
                + "P.ISVERPATRIB, "
                + "P.TEXTTIP, "
                + "P.WARRANTY, "
                + "P.STOCKUNITS "
		+ "FROM PRODUCTS P, PRODUCTS_CAT O "
                + "WHERE P.ID = O.PRODUCT AND P.CATEGORY = ? "
                + "ORDER BY O.CATORDER, P.NAME "
		, SerializerWriteString.INSTANCE
		, ProductInfoExt.getSerializerRead()).list(category);
    }

    public List<ProductInfoExt> getProductComments(String id) throws BasicException {
	return new PreparedSentence(s
		, "SELECT "
                + "P.ID, "
                + "P.REFERENCE, "
                + "P.CODE, P.NAME, "
                + "P.ISCOM, "
                + "P.ISSCALE, "
                + "P.PRICEBUY, "
                + "P.PRICESELL, "
                + "P.TAXCAT, "
                + "P.CATEGORY, "
                + "P.ATTRIBUTESET_ID, "
                + "P.IMAGE, "
                + "P.ATTRIBUTES, "
                + "P.ISKITCHEN, "
                + "P.ISSERVICE, "
                + "P.DISPLAY, "
                + "P.ISVPRICE, "
                + "P.ISVERPATRIB, "
                + "P.TEXTTIP, "
                + "P.WARRANTY "
                + "FROM PRODUCTS P, "
                + "PRODUCTS_CAT O, PRODUCTS_COM M "
                + "WHERE P.ID = O.PRODUCT AND P.ID = M.PRODUCT2 AND M.PRODUCT = ? "
		+ "AND P.ISCOM = " + s.DB.TRUE() + " " +
		  "ORDER BY O.CATORDER, P.NAME"
		, SerializerWriteString.INSTANCE
		, ProductInfoExt.getSerializerRead()).list(id);
    }

    public List<PromoInfo> getCurrentPromos() throws BasicException {
        boolean sqlite = "SQLite".equalsIgnoreCase(s.DB.getName());
        String startDate = sqlite
                ? "date(substr(startdate, 1, 4) || '-' || substr(startdate, 5, 2) || '-' || substr(startdate, 7, 2))"
                : "DATE(concat(substring(startdate, 1,4), '-',substring(startdate, 5,2), '-',substring(startdate, 7,2)))";
        String endDate = sqlite
                ? "date(substr(enddate, 1, 4) || '-' || substr(enddate, 5, 2) || '-' || substr(enddate, 7, 2))"
                : "DATE(concat(substring(enddate, 1,4), '-',substring(enddate, 5,2), '-',substring(enddate, 7,2)))";
        String startTime = sqlite
                ? "time(substr(starthour, 1, 2) || ':' || substr(starthour, 3, 2) || ':00')"
                : "time(concat(starthour,':00:00'))";
        String endTime = sqlite
                ? "time(substr(endhour, 1, 2) || ':' || substr(endhour, 3, 2) || ':00')"
                : "time(concat(endhour,':00:00'))";
        String nowDate = sqlite ? "date('now','localtime')" : "current_date";
        String nowTime = sqlite ? "time('now','localtime')" : "current_time";
        return new PreparedSentence(s
            , "SELECT "
                + "ID, "
                + "NAME, "
                + "STARTHOUR, "
                + "ENDHOUR, "
                + "ARTICLE, "
                + "ARTICLECATEGORY, "
                + "TYPE, "
                + "AMOUNT, "
                + "QTYMIN, "
                + "QTYMAX, "
                + "QTYSTEP, "
                + "AMOUNTSTEP, "
                + "BONUSARTICLE, "
                + "BONUSARTICLEDESC "
                + "FROM PROMO_HEADER "
                + "WHERE " + startDate + " <= " + nowDate + " "
                + "AND " + endDate + " >= " + nowDate + " "
                + "AND " + startTime + " <= " + nowTime + " AND " + endTime + " >= " + nowTime + " "
                + "ORDER BY TYPE DESC"
            , null
            , PromoInfo.getSerializerRead()).list();
    }

    public PromoInfo[] getPromos() throws BasicException{
            List<PromoInfo> _promos = getCurrentPromos();
            PromoInfo[] _tabpromo = new PromoInfo[_promos.size()];
            return _promos.toArray(_tabpromo);
    }

    public final SentenceList getPromoTypeList() {
            return new PreparedSentence(s
                , "SELECT ID, "
                    + "DESCRIPTION "
                    + "FROM PROMO_TYPE "
                    + "ORDER BY ID"
                , null
                , new SerializerReadClass(PromoTypeInfo.class));
    }

    public final SentenceList getCatName(String id) {
            return new PreparedSentence(s
                , "SELECT "
                    + "ID "
                    + "FROM CATEGORIES WHERE ID = ?"
                , null
                , new SerializerReadClass(PromoTypeInfo.class));
    }

    public final CategoryInfo getCategoryInfo(String id) throws BasicException {
        return (CategoryInfo) new PreparedSentence(s
        , "SELECT "
                + "ID, "
                + "NAME, "
                + "IMAGE, "
                + "TEXTTIP, "
                + "CATSHOWNAME "
                + "FROM CATEGORIES "
                + "WHERE ID = ? "
                + "ORDER BY NAME"
        , SerializerWriteString.INSTANCE
        , CategoryInfo.getSerializerRead()).find(id);
    }

    public final SentenceList getProductList() {
	return new StaticSentence(s
		, new QBFBuilder(
		"SELECT "
                + "PRODUCTS.ID, PRODUCTS.REFERENCE, PRODUCTS.CODE, PRODUCTS.NAME, "
                + "PRODUCTS.ISCOM, PRODUCTS.ISSCALE, "
                + "PRODUCTS.PRICEBUY, PRODUCTS.PRICESELL, "
                + "PRODUCTS.TAXCAT, PRODUCTS.CATEGORY, "
                + "PRODUCTS.ATTRIBUTESET_ID, "
                + "PRODUCTS.IMAGE, PRODUCTS.ATTRIBUTES, "
                + "PRODUCTS.ISKITCHEN, PRODUCTS.ISSERVICE, "
                + "PRODUCTS.DISPLAY, "
                + "PRODUCTS.ISVPRICE, PRODUCTS.ISVERPATRIB, "
                + "PRODUCTS.TEXTTIP, PRODUCTS.WARRANTY, "
                + "STOCKCURRENT.UNITS "
                + "FROM PRODUCTS LEFT OUTER JOIN STOCKCURRENT ON (STOCKCURRENT.PRODUCT = PRODUCTS.ID) "
                + "WHERE ?(QBF_FILTER) "
                + "ORDER BY PRODUCTS.REFERENCE, PRODUCTS.NAME",
                new String[] {"NAME", "PRICEBUY", "PRICESELL", "CATEGORY", "CODE", "UNITS"})
		, new SerializerWriteBasic(new Datas[] {
                    Datas.OBJECT, Datas.STRING,
                    Datas.OBJECT, Datas.DOUBLE,
                    Datas.OBJECT, Datas.DOUBLE,
                    Datas.OBJECT, Datas.STRING,
                    Datas.OBJECT, Datas.STRING,
                    Datas.OBJECT, Datas.DOUBLE,
                })
		, ProductInfoExt.getSerializerRead());
    }

    public SentenceList getProductListNormal() {
	return new StaticSentence(s
		, new QBFBuilder(
		  "SELECT "
                + "PRODUCTS.ID, PRODUCTS.REFERENCE, PRODUCTS.CODE, PRODUCTS.NAME, "
                + "PRODUCTS.ISCOM, PRODUCTS.ISSCALE, "
                + "PRODUCTS.PRICEBUY, PRODUCTS.PRICESELL, "
                + "PRODUCTS.TAXCAT, PRODUCTS.CATEGORY, "
                + "PRODUCTS.ATTRIBUTESET_ID, "
                + "PRODUCTS.IMAGE, PRODUCTS.ATTRIBUTES, "
                + "PRODUCTS.ISKITCHEN, PRODUCTS.ISSERVICE, "
                + "PRODUCTS.DISPLAY, "
                + "PRODUCTS.ISVPRICE, PRODUCTS.ISVERPATRIB, "
                + "PRODUCTS.TEXTTIP, PRODUCTS.WARRANTY, "
                + "STOCKCURRENT.UNITS "
                + "FROM PRODUCTS LEFT OUTER JOIN STOCKCURRENT ON (STOCKCURRENT.PRODUCT = PRODUCTS.ID) "
                + "WHERE PRODUCTS.ISCOM = " + s.DB.FALSE() + " AND ?(QBF_FILTER) "
                + "ORDER BY PRODUCTS.REFERENCE, PRODUCTS.NAME",
                new String[] {"NAME", "PRICEBUY", "PRICESELL", "CATEGORY", "CODE", "UNITS"})
		, new SerializerWriteBasic(new Datas[] {
                    Datas.OBJECT, Datas.STRING,
                    Datas.OBJECT, Datas.DOUBLE,
                    Datas.OBJECT, Datas.DOUBLE,
                    Datas.OBJECT, Datas.STRING,
                    Datas.OBJECT, Datas.STRING,
                    Datas.OBJECT, Datas.DOUBLE
                })
		, ProductInfoExt.getSerializerRead());
    }

    public SentenceList getProductListAuxiliar() {
  	 return new StaticSentence(s
		, new QBFBuilder(
		  "SELECT "
                + "PRODUCTS.ID, PRODUCTS.REFERENCE, PRODUCTS.CODE, PRODUCTS.NAME, "
                + "PRODUCTS.ISCOM, PRODUCTS.ISSCALE, "
                + "PRODUCTS.PRICEBUY, PRODUCTS.PRICESELL, "
                + "PRODUCTS.TAXCAT, PRODUCTS.CATEGORY, "
                + "PRODUCTS.ATTRIBUTESET_ID, "
                + "PRODUCTS.IMAGE, PRODUCTS.ATTRIBUTES, "
                + "PRODUCTS.ISKITCHEN, PRODUCTS.ISSERVICE, "
                + "PRODUCTS.DISPLAY, "
                + "PRODUCTS.ISVPRICE, PRODUCTS.ISVERPATRIB, "
                + "PRODUCTS.TEXTTIP, PRODUCTS.WARRANTY, "
                + "STOCKCURRENT.UNITS "
                + "FROM PRODUCTS LEFT OUTER JOIN STOCKCURRENT ON (STOCKCURRENT.PRODUCT = PRODUCTS.ID) "
                + "WHERE PRODUCTS.ISCOM = " + s.DB.TRUE() + " AND ?(QBF_FILTER) "
                + "ORDER BY PRODUCTS.REFERENCE", new String[] {"NAME", "PRICEBUY", "PRICESELL", "CATEGORY", "CODE"})
		, new SerializerWriteBasic(new Datas[] {
                    Datas.OBJECT, Datas.STRING,
                    Datas.OBJECT, Datas.DOUBLE,
                    Datas.OBJECT, Datas.DOUBLE,
                    Datas.OBJECT, Datas.STRING,
                    Datas.OBJECT, Datas.STRING})
		, ProductInfoExt.getSerializerRead());
    }

    public final SentenceList getProductCatQBF() {
  	return new StaticSentence(s
		, new QBFBuilder(
                        "SELECT P.ID, "
                                + "P.REFERENCE, P.CODE, P.NAME, P.ISCOM, "
                                + "P.ISSCALE, P.PRICEBUY, P.PRICESELL, "
                                + "P.CATEGORY, P.TAXCAT, P.ATTRIBUTESET_ID, "
                                + "P.IMAGE, P.STOCKCOST, P.STOCKVOLUME, "
                                + "CASE WHEN C.PRODUCT IS NULL "
                                + "THEN " + s.DB.FALSE() + " ELSE " + s.DB.TRUE() + " END, "
                                + "C.CATORDER, P.ATTRIBUTES, P.ISKITCHEN, "
                                + "P.ISSERVICE, P.DISPLAY, P.ISVPRICE, "
                                + "P.ISVERPATRIB, P.TEXTTIP, P.WARRANTY, P.STOCKUNITS " +
			"FROM PRODUCTS P LEFT OUTER JOIN PRODUCTS_CAT C "
                                + "ON P.ID = C.PRODUCT " +
			"WHERE ?(QBF_FILTER) " +
			"ORDER BY P.REFERENCE",
                        new String[] {
                            "P.NAME", "P.PRICEBUY", "P.PRICESELL", "P.CATEGORY", "P.CODE"})
		, new SerializerWriteBasic(new Datas[] {
                    Datas.OBJECT, Datas.STRING,
                    Datas.OBJECT, Datas.DOUBLE,
                    Datas.OBJECT, Datas.DOUBLE,
                    Datas.OBJECT, Datas.STRING,
                    Datas.OBJECT, Datas.STRING})
		, productsRow.getSerializerRead());
    }

    public final SentenceExec getProductCatInsert() {
	return new SentenceExecTransaction(s) {
            @Override
		public int execInTransaction(Object params) throws BasicException {
			Object[] values = (Object[]) params;
			int i = new PreparedSentence(s
                , "INSERT INTO PRODUCTS (ID, "
                        + "REFERENCE, CODE, NAME, ISCOM, "
                        + "ISSCALE, PRICEBUY, PRICESELL, CATEGORY, TAXCAT, "
                        + "ATTRIBUTESET_ID, IMAGE, STOCKCOST, STOCKVOLUME, "
                        + "ATTRIBUTES, ISKITCHEN, ISSERVICE, DISPLAY, ISVPRICE, "
                        + "ISVERPATRIB, TEXTTIP, WARRANTY, STOCKUNITS) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
				, new SerializerWriteBasicExt(productsRow.getDatas(),
                                         new int[]{0,
                                             1, 2, 3, 4,
                                             5, 6, 7, 8, 9,
                                             10, 11, 12, 13,
                                             16, 17, 18, 19, 20,
                                             21, 22, 23, 24})).exec(params);
                        new PreparedSentence(s
                            , "INSERT INTO STOCKCURRENT (LOCATION, PRODUCT, UNITS) VALUES ('0', ?, 0.0)"
                            , new SerializerWriteBasicExt(productsRow.getDatas(), new int[] {0})).exec(params);

                        if (i > 0) {
                            savePriceBreaksInTransaction(values);
                        }
			if (i > 0 && ((Boolean)values[14])) {
				return new PreparedSentence(s
					, "INSERT INTO PRODUCTS_CAT (PRODUCT, CATORDER) VALUES (?, ?)"
					, new SerializerWriteBasicExt(productsRow.getDatas(), new int[] {0, 15})).exec(params);
			} else {
				return i;
			}
		}
	};
    }

    public final SentenceExec getProductCatUpdate() {
	return new SentenceExecTransaction(s) {
            @Override
		public int execInTransaction(Object params) throws BasicException {
			Object[] values = (Object[]) params;
			int i = new PreparedSentence(s
                                 , "UPDATE PRODUCTS SET ID = ?, REFERENCE = ?, "
                                         + "CODE = ?, NAME = ?, ISCOM = ?, "
                                         + "ISSCALE = ?, PRICEBUY = ?, "
                                         + "PRICESELL = ?, CATEGORY = ?, "
                                         + "TAXCAT = ?, ATTRIBUTESET_ID = ?, "
                                         + "IMAGE = ?, STOCKCOST = ?, "
                                         + "STOCKVOLUME = ?, ATTRIBUTES = ?, "
                                         + "ISKITCHEN = ?, ISSERVICE = ?, "
                                         + "DISPLAY = ?, ISVPRICE = ?, "
                                         + "ISVERPATRIB = ?, TEXTTIP = ?, "
                                         + "WARRANTY = ? "
                                         + "WHERE ID = ?"
				, new SerializerWriteBasicExt(productsRow.getDatas(),
                                         new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9,
                                             10, 11, 12, 13, 16, 17, 18, 19, 20,
                                             21, 22, 23, 0})).exec(params);

                        if (i > 0) {
                            savePriceBreaksInTransaction(values);
                        }
			if (i > 0) {
				if (((Boolean)values[14])) {
					if (new PreparedSentence(s
							, "UPDATE PRODUCTS_CAT SET CATORDER = ? WHERE PRODUCT = ?"
							, new SerializerWriteBasicExt(productsRow.getDatas(), new int[] {15, 0})).exec(params) == 0) {
						new PreparedSentence(s
							, "INSERT INTO PRODUCTS_CAT (PRODUCT, CATORDER) VALUES (?, ?)"
							, new SerializerWriteBasicExt(productsRow.getDatas(), new int[] {0, 15})).exec(params);
					}
				} else {
					new PreparedSentence(s
						, "DELETE FROM PRODUCTS_CAT WHERE PRODUCT = ?"
						, new SerializerWriteBasicExt(productsRow.getDatas(), new int[] {0})).exec(params);
				}
			}
			return i;
		}
	};
    }

    public final SentenceExec getProductCatDelete() {
        return new SentenceExecTransaction(s) {
            @Override
            public int execInTransaction(Object params) throws BasicException {
                new PreparedSentence(s
                    , "DELETE FROM PRODUCTS_CAT WHERE PRODUCT = ?"
                    , new SerializerWriteBasicExt(productsRow.getDatas(), new int[] {0})).exec(params);
                return new PreparedSentence(s
                    , "DELETE FROM PRODUCTS WHERE ID = ?"
                    , new SerializerWriteBasicExt(productsRow.getDatas(), new int[] {0})).exec(params);

            }
        };
    }

    public final SentenceExec getStockDiaryInsert() {
        return new SentenceExecTransaction(s) {
            @Override
            public int execInTransaction(Object params) throws BasicException {
                int updateresult = ((Object[]) params)[5] == null
                    ? new PreparedSentence(s
                        , "UPDATE STOCKCURRENT SET UNITS = (UNITS + ?) WHERE LOCATION = ? AND PRODUCT = ? AND ATTRIBUTESETINSTANCE_ID IS NULL"
                        , new SerializerWriteBasicExt(stockdiaryDatas, new int[] {6, 3, 4})).exec(params)
                    : new PreparedSentence(s
                        , "UPDATE STOCKCURRENT SET UNITS = (UNITS + ?) WHERE LOCATION = ? AND PRODUCT = ? AND ATTRIBUTESETINSTANCE_ID = ?"
                        , new SerializerWriteBasicExt(stockdiaryDatas, new int[] {6, 3, 4, 5})).exec(params);

                if (updateresult == 0) {
                    new PreparedSentence(s
                        , "INSERT INTO STOCKCURRENT (LOCATION, PRODUCT, ATTRIBUTESETINSTANCE_ID, UNITS) VALUES (?, ?, ?, ?)"
                        , new SerializerWriteBasicExt(stockdiaryDatas, new int[] {3, 4, 5, 6})).exec(params);
                }
                return new PreparedSentence(s
                    , "INSERT INTO STOCKDIARY (ID, DATENEW, REASON, LOCATION, PRODUCT, ATTRIBUTESETINSTANCE_ID, UNITS, PRICE, AppUser) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)"
                    , new SerializerWriteBasicExt(stockdiaryDatas, new int[] {0, 1, 2, 3, 4, 5, 6, 7, 8})).exec(params);
            }
        };
    }

    public final SentenceExec getStockDiaryDelete() {
        return new SentenceExecTransaction(s) {
            @Override
            public int execInTransaction(Object params) throws BasicException {
                int updateresult = ((Object[]) params)[5] == null
                        ? new PreparedSentence(s
                            , "UPDATE STOCKCURRENT SET UNITS = (UNITS - ?) WHERE LOCATION = ? AND PRODUCT = ? AND ATTRIBUTESETINSTANCE_ID IS NULL"
                            , new SerializerWriteBasicExt(stockdiaryDatas, new int[] {6, 3, 4})).exec(params)
                        : new PreparedSentence(s
                            , "UPDATE STOCKCURRENT SET UNITS = (UNITS - ?) WHERE LOCATION = ? AND PRODUCT = ? AND ATTRIBUTESETINSTANCE_ID = ?"
                            , new SerializerWriteBasicExt(stockdiaryDatas, new int[] {6, 3, 4, 5})).exec(params);

                if (updateresult == 0) {
                    new PreparedSentence(s
                        , "INSERT INTO STOCKCURRENT (LOCATION, PRODUCT, ATTRIBUTESETINSTANCE_ID, UNITS) VALUES (?, ?, ?, -(?))"
                        , new SerializerWriteBasicExt(stockdiaryDatas, new int[] {3, 4, 5, 6})).exec(params);
                }
                return new PreparedSentence(s
                    , "DELETE FROM STOCKDIARY WHERE ID = ?"
                    , new SerializerWriteBasicExt(stockdiaryDatas, new int[] {0})).exec(params);
            }
        };
    }

    public final SentenceExec getCatalogCategoryAdd() {
        return new PreparedSentence(s
                , "INSERT INTO PRODUCTS_CAT(PRODUCT, CATORDER) SELECT ID, " + s.DB.INTEGER_NULL() + " FROM PRODUCTS WHERE CATEGORY = ?"
                , SerializerWriteString.INSTANCE);
    }

    public final SentenceExec getCatalogCategoryDel() {
        return new PreparedSentence(s
                , "DELETE FROM PRODUCTS_CAT WHERE PRODUCT IN (SELECT ID FROM PRODUCTS WHERE CATEGORY = ?)"
                , SerializerWriteString.INSTANCE);
    }

    public final TableDefinition getTableCategories() {
        return new TableDefinition(s,
            "CATEGORIES"
            , new String[] {"ID", "NAME", "PARENTID", "IMAGE", "TEXTTIP", "CATSHOWNAME"}
            , new String[] {"ID", AppLocal.getIntString("Label.Name"), "", AppLocal.getIntString("label.image")}
            , new Datas[] {Datas.STRING, Datas.STRING, Datas.STRING, Datas.IMAGE, Datas.STRING, Datas.BOOLEAN}
            , new Formats[] {Formats.STRING, Formats.STRING, Formats.STRING, Formats.NULL, Formats.STRING, Formats.BOOLEAN}
            , new int[] {0}
        );
    }

    public final TableDefinition getTableTaxes() {
        return new TableDefinition(s,
            "TAXES"
            , new String[] {"ID", "NAME", "CATEGORY", "CUSTCATEGORY", "PARENTID", "RATE", "RATECASCADE", "RATEORDER"}
            , new String[] {"ID", AppLocal.getIntString("Label.Name"), AppLocal.getIntString("label.taxcategory"), AppLocal.getIntString("label.custtaxcategory"), AppLocal.getIntString("label.taxparent"), AppLocal.getIntString("label.dutyrate"), AppLocal.getIntString("label.cascade"), AppLocal.getIntString("label.order")}
            , new Datas[] {Datas.STRING, Datas.STRING, Datas.STRING, Datas.STRING, Datas.STRING, Datas.DOUBLE, Datas.BOOLEAN, Datas.INT}
            , new Formats[] {Formats.STRING, Formats.STRING, Formats.STRING, Formats.STRING, Formats.STRING, Formats.PERCENT, Formats.BOOLEAN, Formats.INT}
            , new int[] {0}
        );
    }

    public final TableDefinition getTableTaxCustCategories() {
        return new TableDefinition(s,
            "TAXCUSTCATEGORIES"
            , new String[] {"ID", "NAME"}
            , new String[] {"ID", AppLocal.getIntString("Label.Name")}
            , new Datas[] {Datas.STRING, Datas.STRING}
            , new Formats[] {Formats.STRING, Formats.STRING}
            , new int[] {0}
        );
    }

    public final TableDefinition getTableTaxCategories() {
        return new TableDefinition(s,
            "TAXCATEGORIES"
            , new String[] {"ID", "NAME"}
            , new String[] {"ID", AppLocal.getIntString("Label.Name")}
            , new Datas[] {Datas.STRING, Datas.STRING}
            , new Formats[] {Formats.STRING, Formats.STRING}
            , new int[] {0}
        );
    }

    public final TableDefinition getTableLocations() {
        return new TableDefinition(s,
            "LOCATIONS"
            , new String[] {"ID", "NAME", "ADDRESS"}
            , new String[] {"ID", AppLocal.getIntString("label.locationname"), AppLocal.getIntString("label.locationaddress")}
            , new Datas[] {Datas.STRING, Datas.STRING, Datas.STRING}
            , new Formats[] {Formats.STRING, Formats.STRING, Formats.STRING}
            , new int[] {0}
        );
    }

    public final double findProductStock(String warehouse, String id, String attsetinstid) throws BasicException {

        PreparedSentence p = attsetinstid == null
                ? new PreparedSentence(s, "SELECT UNITS FROM STOCKCURRENT WHERE LOCATION = ? AND PRODUCT = ? AND ATTRIBUTESETINSTANCE_ID IS NULL"
                    , new SerializerWriteBasic(Datas.STRING, Datas.STRING)
                    , SerializerReadDouble.INSTANCE)
                : new PreparedSentence(s, "SELECT UNITS FROM STOCKCURRENT WHERE LOCATION = ? AND PRODUCT = ? AND ATTRIBUTESETINSTANCE_ID = ?"
                    , new SerializerWriteBasic(Datas.STRING, Datas.STRING, Datas.STRING)
                    , SerializerReadDouble.INSTANCE);

        Double d = (Double) p.find(warehouse, id, attsetinstid);
        return d == null ? 0.0 : d;
    }
}