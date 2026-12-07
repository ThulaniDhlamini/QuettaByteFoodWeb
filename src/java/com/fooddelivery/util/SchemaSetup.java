package com.fooddelivery.util;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Creates the optional tables and columns added after the first release
 * (map coordinates, notifications, messages) the first time they are needed,
 * so an existing database keeps working without running a migration script.
 */
public final class SchemaSetup {

    private static volatile boolean coordinatesReady = false;
    private static volatile boolean notificationsReady = false;
    private static volatile boolean messagesReady = false;
    private static volatile boolean statusesChecked = false;
    private static volatile Boolean scheduleColumn = null;
    private static final Logger LOG = Logger.getLogger(SchemaSetup.class.getName());
    private static final String[] ORDER_STATUSES =
            {"PENDING", "CONFIRMED", "PREPARING", "OUT_FOR_DELIVERY", "DELIVERED", "CANCELLED"};

    private SchemaSetup() {
    }

    public static synchronized void ensureCoordinates() throws SQLException {
        if (coordinatesReady) {
            return;
        }
        try (Connection con = DBConnection.getConnection()) {
            DatabaseMetaData meta = con.getMetaData();
            for (String table : new String[]{"SHOPS", "ADDRESSES"}) {
                for (String column : new String[]{"LATITUDE", "LONGITUDE"}) {
                    boolean exists;
                    try (ResultSet rs = meta.getColumns(null, "APP", table, column)) {
                        exists = rs.next();
                    }
                    if (!exists) {
                        run(con, "ALTER TABLE APP." + table + " ADD COLUMN " + column + " DOUBLE");
                    }
                }
            }
        }
        coordinatesReady = true;
    }

    public static synchronized void ensureNotifications() throws SQLException {
        if (notificationsReady) {
            return;
        }
        try (Connection con = DBConnection.getConnection()) {
            run(con, "CREATE TABLE APP.NOTIFICATIONS ("
                    + "NOTIFICATION_ID BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, "
                    + "USER_ID BIGINT NOT NULL, "
                    + "MESSAGE VARCHAR(500) NOT NULL, "
                    + "LINK VARCHAR(200), "
                    + "IS_READ BOOLEAN NOT NULL DEFAULT FALSE, "
                    + "CREATED_AT TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)");
        }
        notificationsReady = true;
    }

    public static synchronized void ensureMessages() throws SQLException {
        if (messagesReady) {
            return;
        }
        try (Connection con = DBConnection.getConnection()) {
            run(con, "CREATE TABLE APP.MESSAGES ("
                    + "MESSAGE_ID BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, "
                    + "ORDER_ID BIGINT NOT NULL, "
                    + "SENDER_ID BIGINT NOT NULL, "
                    + "BODY VARCHAR(1000) NOT NULL, "
                    + "CREATED_AT TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)");
        }
        messagesReady = true;
    }

    /** True when ORDERS.SCHEDULED_FOR exists (it is added on first use). Never throws. */
    public static synchronized boolean scheduleAvailable() {
        if (scheduleColumn != null) {
            return scheduleColumn;
        }
        boolean ok = false;
        try (Connection con = DBConnection.getConnection()) {
            boolean exists;
            try (ResultSet rs = con.getMetaData().getColumns(null, "APP", "ORDERS", "SCHEDULED_FOR")) {
                exists = rs.next();
            }
            if (!exists) {
                run(con, "ALTER TABLE APP.ORDERS ADD COLUMN SCHEDULED_FOR TIMESTAMP");
            }
            ok = true;
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Could not add ORDERS.SCHEDULED_FOR; scheduled drop-off is unavailable", e);
        }
        scheduleColumn = ok;
        return ok;
    }

    /**
     * Older databases may restrict ORDERS.ORDER_STATUS to a different list of values
     * (SQLState 23513 when the shop accepts an order). This finds such a check constraint and
     * replaces it with one that allows the statuses the app uses, first converting common
     * legacy values (ACCEPTED, COMPLETED, ...) to their modern equivalents. Never throws.
     */
    public static synchronized void ensureOrderStatuses() {
        if (statusesChecked) {
            return;
        }
        try (Connection con = DBConnection.getConnection()) {
            List<String> outdated = new ArrayList<String>();
            String sql = "SELECT C.CONSTRAINTNAME, K.CHECKDEFINITION FROM SYS.SYSCHECKS K "
                    + "INNER JOIN SYS.SYSCONSTRAINTS C ON C.CONSTRAINTID = K.CONSTRAINTID "
                    + "INNER JOIN SYS.SYSTABLES T ON T.TABLEID = C.TABLEID "
                    + "INNER JOIN SYS.SYSSCHEMAS S ON S.SCHEMAID = T.SCHEMAID "
                    + "WHERE T.TABLENAME = 'ORDERS' AND S.SCHEMANAME = 'APP'";
            try (PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String definition = rs.getString(2) == null ? "" : rs.getString(2).toUpperCase();
                    if (!definition.contains("ORDER_STATUS")) {
                        continue;
                    }
                    for (String status : ORDER_STATUSES) {
                        if (!definition.contains("'" + status + "'")) {
                            outdated.add(rs.getString(1));
                            break;
                        }
                    }
                }
            }
            if (!outdated.isEmpty()) {
                for (String name : outdated) {
                    try (Statement st = con.createStatement()) {
                        st.executeUpdate("ALTER TABLE APP.ORDERS DROP CONSTRAINT \"" + name + "\"");
                    }
                    LOG.info("Dropped outdated order status constraint " + name);
                }
                String[][] legacy = {
                    {"CONFIRMED", "'ACCEPTED', 'ASSIGNED', 'APPROVED'"},
                    {"PREPARING", "'READY', 'READY_FOR_PICKUP', 'COOKING', 'IN_PROGRESS', 'PROCESSING'"},
                    {"OUT_FOR_DELIVERY", "'PICKED_UP', 'ON_THE_WAY', 'IN_TRANSIT', 'SHIPPED', 'OUT FOR DELIVERY'"},
                    {"DELIVERED", "'COMPLETED', 'DONE', 'FULFILLED'"},
                    {"CANCELLED", "'CANCELED', 'REJECTED', 'DECLINED'"}};
                for (String[] map : legacy) {
                    try (Statement st = con.createStatement()) {
                        st.executeUpdate("UPDATE APP.ORDERS SET ORDER_STATUS = '" + map[0]
                                + "' WHERE ORDER_STATUS IN (" + map[1] + ")");
                    }
                }
                StringBuilder list = new StringBuilder();
                for (String status : ORDER_STATUSES) {
                    list.append(list.length() == 0 ? "'" : ", '").append(status).append("'");
                }
                try (Statement st = con.createStatement()) {
                    st.executeUpdate("ALTER TABLE APP.ORDERS ADD CONSTRAINT CK_ORDERS_STATUS_V2 "
                            + "CHECK (ORDER_STATUS IN (" + list + "))");
                    LOG.info("Added order status constraint CK_ORDERS_STATUS_V2");
                } catch (SQLException e) {
                    // Rows with unknown status values: leave the column unconstrained; the app validates.
                    LOG.log(Level.WARNING, "Could not add the new order status constraint", e);
                }
            }
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Could not check the order status constraint", e);
        }
        statusesChecked = true;
    }

    /** Runs DDL and ignores "already exists" (Derby SQLState X0Y32 / 42Z93). */
    private static void run(Connection con, String sql) throws SQLException {
        try (Statement st = con.createStatement()) {
            st.executeUpdate(sql);
        } catch (SQLException e) {
            if (!"X0Y32".equals(e.getSQLState()) && !"42Z93".equals(e.getSQLState())) {
                throw e;
            }
        }
    }
}
