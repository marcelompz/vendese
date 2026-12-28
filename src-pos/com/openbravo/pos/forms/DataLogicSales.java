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

package com.openbravo.pos.forms;

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.*;
import com.openbravo.pos.ticket.PriceBreakInfo;
import com.openbravo.data.model.Field;
import com.openbravo.data.model.Row;
import com.openbravo.format.Formats;
import com.openbravo.pos.customers.CustomerInfoExt;
import com.openbravo.pos.customers.CustomerTransaction;
import com.openbravo.pos.inventory.*;
import com.openbravo.pos.integration.OutboxWriter;
import com.openbravo.pos.mant.FloorsInfo;
import com.openbravo.pos.payment.PaymentInfo;
import com.openbravo.pos.payment.PaymentInfoTicket;
import com.openbravo.pos.promotion.PromoInfo;
import com.openbravo.pos.promotion.PromoTypeInfo;
import com.openbravo.pos.ticket.*;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import com.openbravo.pos.forms.datalogic.*;

/**
 *
 * @author adrianromero
 */
public class DataLogicSales extends BeanFactoryDataSingle {

    protected Session s;
    
    private DataLogicCatalog catalog;
    private DataLogicTicketStore ticketStore;
    private DataLogicCustomers customers;
    private DataLogicCash cash;
    
  // John L addition
    private String pName;
    private Double getTotal;
    private Double getTendered;
    private String getRetMsg;    

 // JG 3 Oct 2013
    public static final String DEBT = "debt";
    public static final String DEBT_PAID = "debtpaid";
    protected static final String PREPAY = "prepay";
    private static final Logger logger = Logger.getLogger("com.openbravo.pos.forms.DataLogicSales");

 // JG 22 Oct 2013
    private String getCardName;
    
    /** Creates a new instance of SentenceContainerGeneric */
    public DataLogicSales() {
    }

    /**
     *
     * @param s
     */
    @Override
    public void init(Session s){
        this.s = s;
        this.catalog = new DataLogicCatalog();
        this.catalog.init(s);
        this.ticketStore = new DataLogicTicketStore();
        this.ticketStore.init(s);
        this.customers = new DataLogicCustomers();
        this.customers.init(s);
        this.cash = new DataLogicCash();
        this.cash.init(s);
    }

    /**
     *
     * @return
     */
    public final Row getProductsRow() {
        return catalog.getProductsRow();
    }

    /**
     * Quantity-based selling prices configured for a product, ordered by
     * minimum quantity.
     */
    public final List<PriceBreakInfo> getPriceBreaks(String productId) throws BasicException {
        return catalog.getPriceBreaks(productId);
    }

    /**
     * Saves the tiers carried in position 25 of the product values array.
     * Called inside the same transaction as the PRODUCTS insert/update, so a
     * failure rolls back both and the editor reports the error to the user.
     */
    @SuppressWarnings("unchecked")
    private void savePriceBreaksInTransaction(Object[] params) throws BasicException {
        catalog.savePriceBreaksInTransaction(params);
    }

    /** Replaces all the quantity price tiers of a product. */
    public final SentenceExec setPriceBreaks(final String productId, final List<PriceBreakInfo> breaks) {
        return catalog.setPriceBreaks(productId, breaks);
    }

 // Utilidades de productos
 // ADDED JG 20.12.10 ISKITCHEN - Kitchen Print + 25.06.2011 ISSERVICE - ISSERVICE
 // ADDED JG 13 NOV 12 ISKITCHEN - DISPLAY for HTML text rendering***
 // ADDED JDL 19.12.12 - Varible Price Product
 // ADDED JDL 09.02.13 Mandatory attribute flag
 // ADDED JDL 10.04.2013 TEXTTIP text 
 // ADDED JDL 25.05.13 Warranty flag
 // JG uniCenta June 2014 includes StockUnits     
     
    /**
     *
     * @param id
     * @return
     * @throws BasicException
     */
    public final ProductInfoExt getProductInfo(String id) throws BasicException {
        return catalog.getProductInfo(id);
    }

    /**
     * ID del producto generico de control de precio manual en la BD activa.
     * @return ID existente o el ID Derby por defecto
     * @throws BasicException si falla la consulta
     */
    public final String getGenericProductID() throws BasicException {
        return catalog.getGenericProductID();
    }

 // ADDED JG 20.12.10 ISKITCHEN - Kitchen Print + 25.06.2011 ISSERVICE - ISSERVICE
 // ADDED JG 13 NOV 12 ISKITCHEN - DISPLAY for HTML text rendering***    
 // ADDED JDL 19.12.12 - Varible Price Product
 // ADDED JDL 09.02.13 Mandatory attribute flag
 // ADDED JDL 10.04.2013 TEXTTIP text 
 // ADDED JDL 25.05.13 Warranty flag
 // JG uniCenta June 2014 includes StockUnits     
     
    /**
     *
     * @param sCode
     * @return
     * @throws BasicException
     */
    public final ProductInfoExt getProductInfoByCode(String sCode) throws BasicException {
        return catalog.getProductInfoByCode(sCode);
    }

 // ADDED JG 20.12.10 ISKITCHEN - Kitchen Print + 25.06.2011 ISSERVICE - ISSERVICE
 // ADDED JG 13 NOV 12 ISKITCHEN - DISPLAY for HTML text rendering***    
 // ADDED JDL 19.12.12 - Varible Price Product
 // ADDED JDL 09.02.13 Mandatory attribute flag
 // ADDED JDL 10.04.2013 TEXTTIP text 
 // ADDED JDL 25.05.13 Warranty flag
 // JG uniCenta June 2014 includes StockUnits     
     
    /**
     *
     * @param sReference
     * @return
     * @throws BasicException
     */
    public final ProductInfoExt getProductInfoByReference(String sReference) throws BasicException {
        return catalog.getProductInfoByReference(sReference);
    }

    // Catalogo de productos
    // ADDED JDL 13.04.13 texttip to category
    // added display name on icon option 14.04.13
 // JG 3 Oct 2013 - Add Catalgue Status (temp holder for eCommerce links)
     
    /**
     *
     * @return
     * @throws BasicException
     */
        public final List<CategoryInfo> getRootCategories() throws BasicException {
           return catalog.getRootCategories();
    }
     
    /**
     *
     * @param category
     * @return
     * @throws BasicException
     */
    public final List<CategoryInfo> getSubcategories(String category) throws BasicException  {
        return catalog.getSubcategories(category);
    }
 // ADDED JG 20.12.10 ISKITCHEN - Kitchen Print + 25.06.2011 ISSERVICE - ISSERVICE
 // ADDED JG 13 NOV 12 DISPLAY - Button display text for HTML rendering***
 // Performance issue with large dataset:
 // SAFE LIMIT = 3000 BEFORE RUNNING OUT OF STACK SPACE
 // Setting JVM -Xms & -Xmx only partial solution  
 // ADDED JDL 19.12.12 - Varible Price Product
 // ADDED JDL 09.02.13 Mandatory attribute flag
 // ADDED JDL 10.04.2013 TEXTTIP text s
 // ADDED JDL 25.05.13 Warranty flag
 // JG uniCenta June 2014 includes StockUnits  
     /**
     *
     * @param category
     * @return
     * @throws BasicException
     */
    public List<ProductInfoExt> getProductCatalog(String category) throws BasicException  {
        return catalog.getProductCatalog(category);
    }
 // ADDED JG 20.12.10 ISKITCHEN - Kitchen Print + 25.06.2011 ISSERVICE - ISSERVICE 
 // ADDED JG 13 NOV 12 DISPLAY - Button display text for HTML rendering***
 // ADDED JDL 19.12.12 - Varible Price Product
 // ADDED JDL 09.02.13 Mandatory attribute flag
 // ADDED JDL 10.04.2013 TEXTTIP text   
 // ADDED JDL 25.05.13 Warranty flag
     
    /**
     *
     * @param id
     * @return
     * @throws BasicException
     */
    public List<ProductInfoExt> getProductComments(String id) throws BasicException {
        return catalog.getProductComments(id);
    }
 // ADDED JG 10 Nov. 12 Promo ***
     
    /**
     *
     * @return
     * @throws BasicException
     */
        public List<PromoInfo> getCurrentPromos() throws BasicException {
        return catalog.getCurrentPromos();
    }
     
    /**
     *
     * @return
     * @throws BasicException
     */
    public PromoInfo[] getPromos() throws BasicException{
            return catalog.getPromos();
        }
     
    /**
     *
     * @return
     */
    public final SentenceList getPromoTypeList() {
            return catalog.getPromoTypeList();
        }
     
    /**
     *
     * @param id
     * @return
     */
    public final SentenceList getCatName(String id) {
            return catalog.getCatName(id);
        }
 // End of Promotion
     
    /**
     *
     * @param id
     * @return
     * @throws BasicException
     */
    public final CategoryInfo getCategoryInfo(String id) throws BasicException {
        return catalog.getCategoryInfo(id);
    }
   
 // Products list
 // ADDED JG 20.12.10 ISKITCHEN - Kitchen Print + 25.06.2011 ISSERVICE - ISSERVICE
 // ADDED JG 13 NOV 12 DISPLAY - Button display text for HTML rendering***
 // ADDED JDL 19.12.12 - Varible Price Product
 // ADDED JDL 09.02.13 Mandatory attribute flag
 // ADDED JDL 10.04.2013 TEXTTIP text
 // ADDED JDL 25.05.13 Warranty flag
 // JG uniCenta June 2014 includes StockUnits 
    public final SentenceList getProductList() {
        return catalog.getProductList();
    }    
     
     
    // Products list
 // ADDED JG 20.12.10 ISKITCHEN - Kitchen Print + 25.06.2011 ISSERVICE - ISSERVICE
 // ADDED JG 13 NOV 12 DISPLAY - Button display text for HTML rendering***
 // ADDED JDL 19.12.12 - Varible Price Product
 // ADDED JDL 09.02.13 Mandatory attribute flag
 // ADDED JDL 10.04.2013 TEXTTIP text 
 // ADDED JDL 25.05.13 Warranty flag
 // JG July 2014 StockUnits
     
 // JG uniCenta June 2014 includes StockUnits 
    public SentenceList getProductListNormal() {
        return catalog.getProductListNormal();
    }
     
 //    public SentenceList getProductListNormal() {
 //    return new StaticSentence(s
 //        , new QBFBuilder(
 //          "SELECT "
 //                + "ID, REFERENCE, CODE, NAME, "
 //                + "ISCOM, ISSCALE, "
 //                + "PRICEBUY, PRICESELL, "
 //                + "TAXCAT, CATEGORY, "
 //                + "ATTRIBUTESET_ID, "
 //                + "IMAGE, ATTRIBUTES, "
 //                + "ISKITCHEN, ISSERVICE, "
 //                + "DISPLAY, "
 //                + "ISVPRICE, ISVERPATRIB, "
 //                + "TEXTTIP, WARRANTY "
 //        + "FROM PRODUCTS "
 //                + "WHERE ISCOM = " + s.DB.FALSE() + " AND ?(QBF_FILTER) ORDER BY REFERENCE",
 //                new String[] {"NAME", "PRICEBUY", "PRICESELL", "CATEGORY", "CODE"})
 //        , new SerializerWriteBasic(new Datas[] {
 //                    Datas.OBJECT, Datas.STRING, 
 //                    Datas.OBJECT, Datas.DOUBLE, 
 //                    Datas.OBJECT, Datas.DOUBLE, 
 //                    Datas.OBJECT, Datas.STRING, 
 //                    Datas.OBJECT, Datas.STRING})
 //        , ProductInfoExt.getSerializerRead());
 //    }    
     
 //Auxiliar list for a filter
 // ADDED JG 20.12.10 ISKITCHEN - Kitchen Print + 25.06.2011 ISSERVICE - ISSERVICE
 // ADDED JG 13 NOV 12 DISPLAY - Button display text for HTML rendering***
 // ADDED JDL 19.12.12 - Varible Price Product
 // ADDED JDL 09.02.13 Mandatory attribute flag
 // ADDED JDL 10.04.2013 TEXTTIP text 
 // ADDED JDL 25.05.13 Warranty flag    
     
 // JG uniCenta June 2014 includes StockUnits 
    public SentenceList getProductListAuxiliar() {
        return catalog.getProductListAuxiliar();
    }
     
 //    public SentenceList getProductListAuxiliar() {
 //     return new StaticSentence(s
 //        , new QBFBuilder(
 //          "SELECT ID, "
 //                 + "REFERENCE, "
 //                 + "CODE, "
 //                 + "NAME, "
 //                 + "ISCOM, "
 //                 + "ISSCALE, "
 //                 + "PRICEBUY, "
 //                 + "PRICESELL, "
 //                 + "TAXCAT, "
 //                 + "CATEGORY, "
 //                 + "ATTRIBUTESET_ID, "
 //                 + "IMAGE, "
 //                 + "ATTRIBUTES, "
 //                 + "ISKITCHEN, "
 //                 + "ISSERVICE, "
 //                 + "DISPLAY, "
 //                 + "ISVPRICE, "
 //                 + "ISVERPATRIB, "
 //                 + "TEXTTIP, "
 //                 + "WARRANTY "
 //         + "FROM PRODUCTS "
 //                 + "WHERE ISCOM = " + s.DB.TRUE() + " AND ?(QBF_FILTER) "
 //                 + "ORDER BY REFERENCE", new String[] {"NAME", "PRICEBUY", "PRICESELL", "CATEGORY", "CODE"})
 //        , new SerializerWriteBasic(new Datas[] {
 //                    Datas.OBJECT, Datas.STRING, 
 //                    Datas.OBJECT, Datas.DOUBLE, 
 //                    Datas.OBJECT, Datas.DOUBLE, 
 //                    Datas.OBJECT, Datas.STRING, 
 //                    Datas.OBJECT, Datas.STRING})
 //        , ProductInfoExt.getSerializerRead());
 //    }    
     
    //Tickets and Receipt list
     
    /**
     *
     * @return
     */
        public SentenceList getTicketsList() {
         return ticketStore.getTicketsList();
    }
     
    //User list
     
    /**
     *
     * @return
     */
        public final SentenceList getUserList() {
        return ticketStore.getUserList();
    }
    
    // Listados para combo
     
    /**
     *
     * @return
     */
        public final SentenceList getTaxList() {
        return ticketStore.getTaxList();
    }
     
 // JG 3 Oct 2013 - Add Catalogue Status (temp holder for eCommerce links)
     
    /**
     *
     * @return
     */
        public final SentenceList getCategoriesList() {
        return ticketStore.getCategoriesList();
    }
     
    /**
     *
     * @return
     */
    public final SentenceList getTaxCustCategoriesList() {
        return ticketStore.getTaxCustCategoriesList();
    }
    
    /**
     *
     * @return
     * @throws BasicException
     */
        @SuppressWarnings("unchecked")
    public final List<CustomerTransaction> getCustomersTransactionList() throws BasicException {
        return customers.getCustomersTransactionList();
    }
    
    /**
     *
     * @return
     */
    public final SentenceList getTaxCategoriesList() {
        return ticketStore.getTaxCategoriesList();
    }
     
    /**
     *
     * @return
     */
    public final SentenceList getAttributeSetList() {
        return ticketStore.getAttributeSetList();
    }
     
    /**
     *
     * @return
     */
    public final SentenceList getLocationsList() {
        return ticketStore.getLocationsList();
    }
     
    /**
     *
     * @return
     */
    public final SentenceList getFloorsList() {
        return ticketStore.getFloorsList();
    }
     
    /**
     *
     * @param card
     * @return
     * @throws BasicException
     */
    public CustomerInfoExt findCustomerExt(String card) throws BasicException {
        return customers.findCustomerExt(card);
    }
     
    /**
     *
     * @param id
     * @return
     * @throws BasicException
     */
    public CustomerInfoExt loadCustomerExt(String id) throws BasicException {
        return customers.loadCustomerExt(id);
    }
   
    /**
     *
     * @param id
     * @return
     * @throws BasicException
     */
    public final boolean isCashActive(String id) throws BasicException {
        return cash.isCashActive(id);
    }
     
    /**
     *
     * @param tickettype
     * @param ticketid
     * @return
     * @throws BasicException
     */
    public final TicketInfo loadTicket(final int tickettype, final int ticketid) throws BasicException {
        return ticketStore.loadTicket(tickettype, ticketid);
    }
     
    /**
     *
     * @param ticket
     * @param location
     * @throws BasicException
     */
    public final void saveTicket(final TicketInfo ticket, final String location) throws BasicException {
        ticketStore.saveTicket(ticket, location);
    }
     
    /**
     *
     * @param ticket
     * @param location
     * @throws BasicException
     */
    public final void deleteTicket(final TicketInfo ticket, final String location) throws BasicException {
        ticketStore.deleteTicket(ticket, location);
    }
     
    /**
     *
     * @return
     * @throws BasicException
     */
    public final Integer getNextPickupIndex() throws BasicException {
        return ticketStore.getNextPickupIndex();
    }
     
    /**
     *
     * @return
     * @throws BasicException
     */
    public final Integer getNextTicketIndex() throws BasicException {
        return ticketStore.getNextTicketIndex();
    }
     
    /**
     *
     * @return
     * @throws BasicException
     */
    public final Integer getNextTicketRefundIndex() throws BasicException {
        return ticketStore.getNextTicketRefundIndex();
    }
     
    /**
     *
     * @return
     * @throws BasicException
     */
    public final Integer getNextTicketPaymentIndex() throws BasicException {
        return ticketStore.getNextTicketPaymentIndex();
    }
     
 // ADDED JG 20.12.10 ISKITCHEN - Kitchen Print + 25.06.2011 ISSERVICE - ISSERVICE
 // ADDED JG 13 NOV 12 DISPLAY - Button display text for HTML rendering***
 // ADDED JDL 19.12.12 - Varible Price Product
 // ADDED JDL 09.02.13 Mandatory attribute flag
 // ADDED JDL 10.04.2013 TEXTTIP text 
 // ADDED JDL 25.05.13 Warranty flag
     
    /**
     *
     * @return
     */
    public final SentenceList getProductCatQBF() {
        return catalog.getProductCatQBF();
    }
     
 // ADDED JG 20.12.10 ISKITCHEN - Kitchen Print + 25.06.2011 ISSERVICE - ISSERVICE
 // ADDED JG 13 NOV 12 DISPLAY - Button display text for HTML rendering***
 // ADDED JDL 19.12.12 - Varible Price Product
 // ADDED JDL 09.02.13 Mandatory attribute flag
 // ADDED JDL 10.04.2013 TEXTTIP text 
 // ADDED JDL 25.05.13 Warranty flag
     
    /**
     *
     * @return
     */
    
    public final SentenceExec getProductCatInsert() {
        return catalog.getProductCatInsert();
    }
     
    /**
     *
     * @return
     */
    public final SentenceExec getProductCatUpdate() {
        return catalog.getProductCatUpdate();
    }
     
    /**
     *
     * @return
     */
    public final SentenceExec getProductCatDelete() {
        return catalog.getProductCatDelete();
    }
     
    /**
     *
     * @return
     */
    public final SentenceExec getDebtUpdate() {
        return ticketStore.getDebtUpdate();
    }
     
    /**
     *
     * @return
     */
    public final SentenceExec getStockDiaryInsert() {
        return ticketStore.getStockDiaryInsert();
    }
     
    /**
     *
     * @return
     */
    public final SentenceExec getStockDiaryDelete() {
        return ticketStore.getStockDiaryDelete();
    }
     
    /**
     *
     * @return
     */
    public final SentenceExec getPaymentMovementInsert() {
        return ticketStore.getPaymentMovementInsert();
    }
     
    /**
     *
     * @return
     */
    public final SentenceExec getPaymentMovementDelete() {
        return ticketStore.getPaymentMovementDelete();
    }

    public final java.util.List<Object> getPaymentMovements(String money) throws BasicException {
        return ticketStore.getPaymentMovements(money);
    }
     
    /**
     *
     * @param warehouse
     * @param id
     * @param attsetinstid
     * @return
     * @throws BasicException
     */
    public final double findProductStock(String warehouse, String id, String attsetinstid) throws BasicException {
        return catalog.findProductStock(warehouse, id, attsetinstid);
    }
     
    /**
     *
     * @return
     */
    public final SentenceExec getCatalogCategoryAdd() {
        return catalog.getCatalogCategoryAdd();
    }
     
    /**
     *
     * @return
     */
    public final SentenceExec getCatalogCategoryDel() {
        return catalog.getCatalogCategoryDel();
    }
     
 // JG 3 Oct 2013 - Add Catalgue Status (temp holder for eCommerce links)
     
    /**
     *
     * @return
     */
        public final TableDefinition getTableCategories() {
        return catalog.getTableCategories();
    }
     
    /**
     *
     * @return
     */
    public final TableDefinition getTableTaxes() {
        return catalog.getTableTaxes();
    }
     
    /**
     *
     * @return
     */
    public final TableDefinition getTableTaxCustCategories() {
        return catalog.getTableTaxCustCategories();
    }
     
    /**
     *
     * @return
     */
    public final TableDefinition getTableTaxCategories() {
        return catalog.getTableTaxCategories();
    }
     
    /**
     *
     * @return
     */
    public final TableDefinition getTableLocations() {
        return catalog.getTableLocations();
    }
}