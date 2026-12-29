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
//    along with uniCenta oPOS.  If not, see <http://www.gnu.org/licenses/>

package com.openbravo.pos.forms;

import java.io.*;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Creation and Editing of stored settings
 * unicentaopos.properties
 * @author JG uniCenta
 * @author adrianromero
 */
public class AppConfig implements AppProperties {

    private static final Logger logger = Logger.getLogger("com.openbravo.pos.forms.AppConfig");

    /** Marker used to migrate existing installations to the Spanish locale once. */
    private static final String LOCALE_MIGRATION_KEY = "locale.migration";
    private static final String APP_VERSION_MARKER = "es-3.81";
     
    private static AppConfig m_instance = null;
    private Properties m_propsconfig;
    private File configfile;
      
    /**
     *
     * @param args
     */
    public AppConfig(String[] args) {
        if (args.length == 0) {
            init(getDefaultConfig());
        } else {
            init(new File(args[0]));
        }
    }
    
    /**
     *
     * @param configfile
     */
    public AppConfig(File configfile) {
        init(configfile);
    }
    
    private void init(File configfile) {
        this.configfile = configfile;
        m_propsconfig = new Properties();

        logger.log(Level.INFO, "Reading configuration file: {0}", configfile.getAbsolutePath());
    }
    
    private static final String DEFAULT_PROPERTIES = AppLocal.BRAND_ID + ".properties";
    private static final String LEGACY_PROPERTIES = AppLocal.APP_ID + ".properties";

    public static File getDefaultConfig() {
        File preferred = new File(new File(System.getProperty("user.home")), DEFAULT_PROPERTIES);
        File legacy = new File(new File(System.getProperty("user.home")), LEGACY_PROPERTIES);
        if (preferred.isFile() || !legacy.isFile()) {
            return preferred;
        }
        return legacy;
    }

    /**
     * Resolves the properties file to save to. If we are currently reading a legacy
     * file, new saves go to the preferred vendese.properties without deleting the legacy one.
     */
    private File getSaveConfigFile() {
        File preferred = new File(new File(System.getProperty("user.home")), DEFAULT_PROPERTIES);
        File legacy = new File(new File(System.getProperty("user.home")), LEGACY_PROPERTIES);
        if (configfile != null && configfile.equals(legacy) && legacy.isFile() && !preferred.isFile()) {
            return preferred;
        }
        return configfile;
    }
    
    /**
     *
     * @param sKey
     * @return keypair from .properties filename
     */
    @Override
    public String getProperty(String sKey) {
        return m_propsconfig.getProperty(sKey);
    }
    
    /**
     *
     * @return Machine name
     */
    @Override
    public String getHost() {
        return getProperty("machine.hostname");
    }

    /**
     *
     * @return .properties filename
     */
    @Override
    public File getConfigFile() {
        return configfile;
    }
    
    /**
     * Update .properties resource keypair values
     * @param sKey
     * @param sValue
     */
    public void setProperty(String sKey, String sValue) {
        if (sValue == null) {
            m_propsconfig.remove(sKey);
        } else {
            m_propsconfig.setProperty(sKey, sValue);
        }
    }
    
   /**
     * Local machine identity
     * @return Machine name from OS
     */
    private String getLocalHostName() {
        try {
            return java.net.InetAddress.getLocalHost().getHostName();
        } catch (java.net.UnknownHostException eUH) {
            return "localhost";
        }
    }
   
    /**
     *
     * @return Delete .properties filename
     */
    public boolean delete() {
        loadDefault();
        return configfile.delete();
    }

    /**
     * Get instance settings
     * @Read .properties resource files
     */
    public void load() {

        loadDefault();

        try {
            InputStream in = new FileInputStream(configfile);
            if (in != null) {
                m_propsconfig.load(in);
                in.close();
            }
        } catch (IOException e){
            loadDefault();
        }
    
    }

    /**
     * One-time migration for installations created with an older version:
     * they kept the system locale (typically English). Forces Spanish once,
     * remembers it in the properties file and persists the change.
     *
     * @return true when the locale was changed
     */
    public boolean ensureDefaultSpanish() {
        if (APP_VERSION_MARKER.equals(m_propsconfig.getProperty(LOCALE_MIGRATION_KEY))) {
            return false;
        }
        m_propsconfig.setProperty("user.language", "es");
        m_propsconfig.setProperty("user.country", "ES");
        m_propsconfig.setProperty("user.variant", "");
        m_propsconfig.setProperty(LOCALE_MIGRATION_KEY, APP_VERSION_MARKER);
        try {
            save();
        } catch (IOException e) {
            logger.log(Level.WARNING, "Cannot persist the Spanish locale migration", e);
        }
        return true;
    }

    /**
     *
     * @return 0 or 00 number keypad boolean true/false
     */
    public Boolean isPriceWith00() {
        String prop = getProperty("pricewith00");
        if (prop == null) {
            return false;
        } else {
            return prop.equals("true");
        }
    }

    /**
     * Save values to .properties file
     * @throws IOException
     */
    public void save() throws IOException {
        
        File target = getSaveConfigFile();
        OutputStream out = new FileOutputStream(target);
        if (out != null) {
            m_propsconfig.store(out, AppLocal.APP_NAME + ". Configuration file.");
            out.close();
        }
        this.configfile = target;
    }
    
    /**
     * Resolves the default SQLite database file. Existing installations keep using
     * the legacy unicentaopos-database.db if it already exists; new installs use vendese-database.db.
     */
    private File resolveDefaultDatabaseFile() {
        File preferred = new File(new File(System.getProperty("user.home")), AppLocal.BRAND_ID + "-database.db");
        File legacy = new File(new File(System.getProperty("user.home")), AppLocal.APP_ID + "-database.db");
        if (preferred.exists() || !legacy.exists()) {
            return preferred;
        }
        return legacy;
    }

    /**
     * Settings over-rides
     * @throws IOException
     */
    
    private void loadDefault() {
        
        m_propsconfig = new Properties();
        
        String dirname = System.getProperty("dirname.path");
        dirname = dirname == null ? "./" : dirname;

        File home = new File(System.getProperty("user.home"));
        File dbDir = new File(home, "unicentaopos-database");

        if (dbDir.exists()) {
            // Instalación previa: conservar URL de SQLite para migración transparente.
            m_propsconfig.setProperty("db.driverlib", new File(new File(dirname), "lib/sqlite-jdbc-3.45.0.0.jar").getAbsolutePath());
            m_propsconfig.setProperty("db.driver", "org.sqlite.JDBC");
            m_propsconfig.setProperty("db.URL", "jdbc:sqlite:" + resolveDefaultDatabaseFile().getAbsolutePath());
        } else {
            // Nueva instalación: SQLite como motor por defecto.
            m_propsconfig.setProperty("db.driverlib", new File(new File(dirname), "lib/sqlite-jdbc-3.45.0.0.jar").getAbsolutePath());
            m_propsconfig.setProperty("db.driver", "org.sqlite.JDBC");
            m_propsconfig.setProperty("db.URL", "jdbc:sqlite:" + resolveDefaultDatabaseFile().getAbsolutePath());
        }
        m_propsconfig.setProperty("db.user", "");
        m_propsconfig.setProperty("db.password", "");

        // Defaults del pool de conexiones (SaaS / multi-terminal). Se aplican
        // a cualquier motor JDBC y pueden sobrescribirse en vendese.properties.
        m_propsconfig.setProperty("db.pool.max", "10");
        m_propsconfig.setProperty("db.pool.timeout.ms", "30000");
        m_propsconfig.setProperty("db.connect.timeout.ms", "10000");
        m_propsconfig.setProperty("db.socket.timeout.ms", "30000");

//        m_propsconfig.setProperty("db.driverlib", new File(new File(dirname), "lib/hsqldb.jar").getAbsolutePath());
//        m_propsconfig.setProperty("db.driver", "org.hsqldb.jdbcDriver");
//        m_propsconfig.setProperty("db.URL", "jdbc:hsqldb:file:" + new File(new File(System.getProperty("user.home")), AppLocal.APP_ID + "-db").getAbsolutePath() + ";shutdown=true");
//        m_propsconfig.setProperty("db.user", "SA");
//        m_propsconfig.setProperty("db.password", "");
        
//        m_propsconfig.setProperty("db.driverlib", new File(new File(dirname), "lib/mariadb-java-client-3.5.3.jar").getAbsolutePath());
//        m_propsconfig.setProperty("db.driver", "org.mariadb.jdbc.Driver");
//        m_propsconfig.setProperty("db.URL", "jdbc:mariadb://localhost:3306/database");
//        m_propsconfig.setProperty("db.user", "user");
//        m_propsconfig.setProperty("db.password", "password");

//        m_propsconfig.setProperty("db.driverlib", new File(new File(dirname), "lib/mysql-connector-j-8.4.0.jar").getAbsolutePath());
//        m_propsconfig.setProperty("db.driver", "com.mysql.cj.jdbc.Driver");
//        m_propsconfig.setProperty("db.URL", "jdbc:mysql://localhost:3306/database");
//        m_propsconfig.setProperty("db.user", "user");
//        m_propsconfig.setProperty("db.password", "password");

//        m_propsconfig.setProperty("db.driverlib", new File(new File(dirname), "lib/postgresql-42.7.7.jar").getAbsolutePath());
//        m_propsconfig.setProperty("db.driver", "org.postgresql.Driver");
//        m_propsconfig.setProperty("db.URL", "jdbc:postgresql://localhost:5432/database");
//        m_propsconfig.setProperty("db.user", "user");
//        m_propsconfig.setProperty("db.password", "password");


 /**
  * 
  * Default component settings
  */       
        m_propsconfig.setProperty("machine.hostname", getLocalHostName());
        
        // Spanish is the default locale of this distribution. The user can
        // still change it in Configuracion -> Locale.
        m_propsconfig.setProperty("user.language", "es");
        m_propsconfig.setProperty("user.country", "ES");
        m_propsconfig.setProperty("user.variant", "");

        // Moneda principal por defecto: Guaranies paraguayo (PYG), sin decimales y miles con punto.
        m_propsconfig.setProperty("format.currency", "'G.' #,##0");
        
        m_propsconfig.setProperty("swing.defaultlaf", System.getProperty("swing.defaultlaf", "javax.swing.plaf.metal.MetalLookAndFeel"));
//        m_propsconfig.setProperty("swing.defaultlaf", System.getProperty("swing.defaultlaf", "javax.swing.plaf.synth.SynthLookAndFeel"));        
        
        m_propsconfig.setProperty("machine.printer", "screen");
        m_propsconfig.setProperty("machine.printer.2", "Not defined");
        m_propsconfig.setProperty("machine.printer.3", "Not defined");
        m_propsconfig.setProperty("machine.printer.4", "Not defined");
        m_propsconfig.setProperty("machine.printer.5", "Not defined");
        m_propsconfig.setProperty("machine.printer.6", "Not defined");

        // Factura preimpresa: desactivada por defecto; el talonario sigue siendo el del ticket.
        m_propsconfig.setProperty("machine.invoice.preprinted", "false");
        m_propsconfig.setProperty("machine.invoice.printername", "(Default)");
                
        m_propsconfig.setProperty("machine.display", "screen");
        m_propsconfig.setProperty("machine.scale", "Not defined");
        m_propsconfig.setProperty("machine.screenmode", "window"); // fullscreen / window
        m_propsconfig.setProperty("machine.ticketsbag", "standard");
        m_propsconfig.setProperty("machine.scanner", "Not defined");
        m_propsconfig.setProperty("till.cash.opening.required", "true");
        m_propsconfig.setProperty("till.cash.opening.suggest.previous", "true");
        m_propsconfig.setProperty("till.cash.count.blind", "false");
        m_propsconfig.setProperty("till.cash.difference.threshold", "0");
        m_propsconfig.setProperty("till.cash.difference.requires.note", "true");
        
        m_propsconfig.setProperty("payment.gateway", "external");
        m_propsconfig.setProperty("payment.magcardreader", "Not defined");
        m_propsconfig.setProperty("payment.testmode", "false");
        m_propsconfig.setProperty("payment.commerceid", "");
        m_propsconfig.setProperty("payment.commercepassword", "password");
        
        m_propsconfig.setProperty("machine.printername", "(Default)");

        // Receipt printer paper set to 72mmx200mm

// JG 7 May 14 Epson ESC/POS settings
        m_propsconfig.setProperty("paper.receipt.x", "10");
        m_propsconfig.setProperty("paper.receipt.y", "10");
// JG 7 May 14 Star Micronics settings
//        m_propsconfig.setProperty("paper.receipt.x", "10");
//        m_propsconfig.setProperty("paper.receipt.y", "287");
        m_propsconfig.setProperty("paper.receipt.width", "190");
        m_propsconfig.setProperty("paper.receipt.height", "546");
        m_propsconfig.setProperty("paper.receipt.mediasizename", "A4");

        // Normal printer paper for A4
        m_propsconfig.setProperty("paper.standard.x", "72");
        m_propsconfig.setProperty("paper.standard.y", "72");
        m_propsconfig.setProperty("paper.standard.width", "451");
        m_propsconfig.setProperty("paper.standard.height", "698");
        m_propsconfig.setProperty("paper.standard.mediasizename", "A4");

        m_propsconfig.setProperty("machine.uniqueinstance", "false");
        
//JG July 2014 - Thank you Ron Isaacson On-screen receipt defauls to 42 columns
        m_propsconfig.setProperty("screen.receipt.columns", "42");        
        

    }
}