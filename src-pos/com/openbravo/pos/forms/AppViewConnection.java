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
import com.openbravo.data.loader.ConnectionPool;
import com.openbravo.data.loader.Session;
import com.openbravo.pos.util.AltEncrypter;
import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 *
 * @author adrianromero
 */
public class AppViewConnection {

    private static final Logger LOGGER = Logger.getLogger(AppViewConnection.class.getName());
    
    /** Creates a new instance of AppViewConnection */
    private AppViewConnection() {
    }
    
    /**
     *
     * @param props
     * @return
     * @throws BasicException
     */
    public static Session createSession(AppProperties props) throws BasicException {
               
        try{

            // register the database driver
            if (isJavaWebStart()) {
                Class.forName(props.getProperty("db.driver"), true, Thread.currentThread().getContextClassLoader());
            } else {
                String sDriverLib = resolveBundledDriverLibrary(props.getProperty("db.driverlib"), props);
                validateDriverLibrary(sDriverLib, props);
                ClassLoader cloader = new URLClassLoader(new URL[] {new File(sDriverLib).toURI().toURL()});
                DriverManager.registerDriver(new DriverWrapper((Driver) Class.forName(props.getProperty("db.driver"), true, cloader).newInstance()));
            }

            String sDBUser = props.getProperty("db.user");
            String sDBPassword = props.getProperty("db.password");        
            if (sDBUser != null && sDBPassword != null && sDBPassword.startsWith("crypt:")) {
                // the password is encrypted
                AltEncrypter cypher = new AltEncrypter("cypherkey" + sDBUser);
                sDBPassword = cypher.decrypt(sDBPassword.substring(6));
            }   

            String sURL = props.getProperty("db.URL");

            // Añade timeouts JDBC si no están ya en la URL (soporta PostgreSQL y otros drivers modernos).
            String connectTimeout = props.getProperty("db.connect.timeout.ms");
            if (connectTimeout == null || connectTimeout.isEmpty()) {
                connectTimeout = "10000";
            }
            String socketTimeout = props.getProperty("db.socket.timeout.ms");
            if (socketTimeout == null || socketTimeout.isEmpty()) {
                socketTimeout = "30000";
            }
            if (sURL != null && !sURL.contains("connectTimeout") && !sURL.contains("socketTimeout")) {
                String sep = sURL.contains("?") ? "&" : "?";
                sURL = sURL + sep + "connectTimeout=" + connectTimeout + "&socketTimeout=" + socketTimeout;
            }

            // Configura el pool de conexiones compartido (SaaS / multi-terminal).
            // Se crea una sola vez; las sesiones posteriores reusan el mismo pool.
            if (Session.getSharedPool() == null) {
                String poolMaxStr = props.getProperty("db.pool.max");
                int poolMax = (poolMaxStr == null || poolMaxStr.isEmpty()) ? 10 : Integer.parseInt(poolMaxStr);
                String poolTimeoutStr = props.getProperty("db.pool.timeout.ms");
                long poolTimeout = (poolTimeoutStr == null || poolTimeoutStr.isEmpty()) ? 30000L : Long.parseLong(poolTimeoutStr);
                ConnectionPool pool = new ConnectionPool(sURL, sDBUser, sDBPassword, poolMax, poolTimeout);
                Session.setSharedPool(pool);
            }

             return new Session(sURL, sDBUser, sDBPassword);     

// JG 16 May use multicatch
        } catch (InstantiationException | IllegalAccessException | MalformedURLException | ClassNotFoundException e) {
            throw new BasicException(AppLocal.getIntString("message.databasedrivererror"), e);
        } catch (SQLException eSQL) {
            throw new BasicException(AppLocal.getIntString("message.databaseconnectionerror"), eSQL);
        }   
    }

    /**
     * Resolves the driver library to load. After reinstalling or moving the
     * application, {@code db.driverlib} usually still points to the previous
     * installation (for example {@code C:/unicenta/lib/derby.jar}). When that
     * happens and the application bundles a JAR with the same file name in its
     * own {@code lib} directory, the bundled copy is used so the connection
     * keeps working without editing the configuration. The library is still
     * loadable only from inside the application directory.
     *
     * @param sDriverLib value configured in {@code db.driverlib}
     * @param props configuration being used to open the connection
     * @return the value to load, or the original one when no bundled copy applies
     */
    static String resolveBundledDriverLibrary(String sDriverLib, AppProperties props) {
        if (sDriverLib == null || sDriverLib.trim().length() == 0) {
            return sDriverLib;
        }
        if ("true".equalsIgnoreCase(props.getProperty("db.driverlib.allowexternal"))) {
            return sDriverLib;
        }
        try {
            File driver = new File(sDriverLib).getCanonicalFile();
            File appDir = applicationDirectory();
            if (driver.isFile() && isInside(appDir, driver)) {
                return sDriverLib;
            }
            File bundled = new File(new File(appDir, "lib"), driver.getName());
            if (bundled.isFile()) {
                LOGGER.log(Level.WARNING, "db.driverlib points outside the application "
                        + "directory ({0}); using the bundled library {1}",
                        new Object[]{sDriverLib, bundled.getAbsolutePath()});
                return bundled.getAbsolutePath();
            }
            String modernName = modernDriverJarFor(driver.getName());
            if (modernName != null) {
                File modernJar = new File(new File(appDir, "lib"), modernName);
                if (modernJar.isFile()) {
                    LOGGER.log(Level.WARNING, "db.driverlib uses the legacy driver library "
                            + "{0} which is no longer bundled; using {1} instead",
                            new Object[]{driver.getName(), modernJar.getAbsolutePath()});
                    return modernJar.getAbsolutePath();
                }
            }
        } catch (IOException e) {
            // validateDriverLibrary reports the problem with a user facing message.
            LOGGER.log(Level.FINE, "Cannot resolve db.driverlib " + sDriverLib, e);
        }
        return sDriverLib;
    }

    /**
     * Driver JARs that were bundled in older releases and pruned in Fase 3 of
     * PLAN-AJUSTES-2026-12-15, mapped to the modern driver bundled instead.
     * Existing installations keep working without editing unicentaopos.properties:
     * the modern MySQL jar still provides the legacy com.mysql.jdbc.Driver class.
     */
    private static String modernDriverJarFor(String jarName) {
        if ("mysql-connector-java-5.1.26-bin.jar".equals(jarName)) {
            return "mysql-connector-j-8.4.0.jar";
        }
        if ("postgresql-9.2-1003.jdbc4.jar".equals(jarName)) {
            return "postgresql-42.7.7.jar";
        }
        return null;
    }

    private static File applicationDirectory() throws IOException {
        String dirname = System.getProperty("dirname.path");
        return new File(dirname == null ? System.getProperty("user.dir") : dirname)
                .getCanonicalFile();
    }

    private static boolean isInside(File dir, File file) {
        return file.getPath().startsWith(dir.getPath() + File.separator);
    }

    /**
     * Rejects driver libraries that are missing, are not JAR/ZIP files or live
     * outside the application directory. Loading a class from an arbitrary path
     * configured in unicentaopos.properties is equivalent to arbitrary code
     * execution. Deployments with an approved system-wide driver directory can
     * opt out explicitly with {@code db.driverlib.allowexternal=true}.
     */
    private static void validateDriverLibrary(String sDriverLib, AppProperties props)
            throws BasicException {
        if (sDriverLib == null || sDriverLib.trim().length() == 0) {
            throw new BasicException("db.driverlib is not configured");
        }
        try {
            File driver = new File(sDriverLib).getCanonicalFile();
            if (!driver.isFile()) {
                throw new BasicException("Database driver library does not exist: " + sDriverLib);
            }
            String name = driver.getName().toLowerCase(Locale.ENGLISH);
            if (!name.endsWith(".jar") && !name.endsWith(".zip")) {
                throw new BasicException("Database driver library must be a JAR or ZIP: " + sDriverLib);
            }
            if ("true".equalsIgnoreCase(props.getProperty("db.driverlib.allowexternal"))) {
                return;
            }
            if (!isInside(applicationDirectory(), driver)) {
                throw new BasicException("Database driver library is outside the application directory: "
                        + sDriverLib + " (set db.driverlib.allowexternal=true to allow it explicitly)");
            }
        } catch (IOException e) {
            throw new BasicException("Cannot resolve database driver library: " + sDriverLib, e);
        }
    }

    private static boolean isJavaWebStart() {

        try {
            Class.forName("javax.jnlp.ServiceManager");
            return true;
        } catch (ClassNotFoundException ue) {
            return false;
        }
    }
}
