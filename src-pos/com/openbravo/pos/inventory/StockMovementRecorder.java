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

package com.openbravo.pos.inventory;

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.SentenceExec;
import com.openbravo.pos.forms.AppView;
import com.openbravo.pos.forms.DataLogicSales;
import com.openbravo.pos.forms.DataLogicSystem;
import com.openbravo.pos.printer.TicketParser;
import com.openbravo.pos.scripting.ScriptEngine;
import com.openbravo.pos.scripting.ScriptException;
import com.openbravo.pos.scripting.ScriptFactory;
import com.openbravo.pos.printer.TicketPrinterException;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * Records stock movements to the database and prints the corresponding ticket.
 * Extracted from {@link StockManagement} to isolate persistence and printing
 * logic from the UI.
 */
public class StockMovementRecorder {

    private final DataLogicSales m_dlSales;
    private final DataLogicSystem m_dlSystem;
    private final TicketParser m_TTP;
    private final String m_user;

    public StockMovementRecorder(AppView app, DataLogicSales dlSales,
                                 DataLogicSystem dlSystem, TicketParser ttp) {
        m_dlSales = dlSales;
        m_dlSystem = dlSystem;
        m_TTP = ttp;
        m_user = app.getAppUserView().getUser().getName();
    }

    /**
     * Saves a stock movement record to the database.
     *
     * @param date   movement date
     * @param reason movement reason
     * @param location stock location
     * @param lines  inventory lines to record
     * @throws BasicException if the database operation fails
     */
    public void recordMovement(Date date, MovementReason reason,
                               LocationInfo location, String user,
                               List<InventoryLine> lines) throws BasicException {

        if (reason == MovementReason.OUT_CROSSING) {
            recordMovement(date, MovementReason.OUT_MOVEMENT, location, user, lines);
            recordMovement(date, MovementReason.IN_MOVEMENT, location, user, lines);
            return;
        }

        SentenceExec sent = m_dlSales.getStockDiaryInsert();
        for (InventoryLine inv : lines) {
            sent.exec(new Object[] {
                UUID.randomUUID().toString(),
                date,
                reason.getKey(),
                location.getID(),
                inv.getProductID(),
                inv.getProductAttSetInstId(),
                reason.samesignum(inv.getMultiply()),
                inv.getPrice(),
                m_user
            });
        }
    }

    /**
     * Prints the inventory ticket for a recorded movement.
     *
     * @param invrec the inventory record to print
     * @throws ScriptException if the script evaluation fails
     * @throws TicketPrinterException if printing fails
     */
    public void printTicket(InventoryRecord invrec)
            throws ScriptException, TicketPrinterException {
        String sresource = m_dlSystem.getResourceAsXML("Printer.Inventory");
        if (sresource == null) {
            throw new TicketPrinterException("Printer.Inventory resource not found");
        }
        ScriptEngine script = ScriptFactory.getScriptEngine(ScriptFactory.VELOCITY);
        script.put("inventoryrecord", invrec);
        m_TTP.printTicket(script.eval(sresource).toString());
    }
}