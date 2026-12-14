package com.aracservis.pattern.singleton;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Desen 1 (Singleton): DatabaseManager
 * SQLite veritabanı bağlantısını tek örnek (Singleton) üzerinden yönetir,
 * servis.db dosyasını proje klasöründe oluşturur ve gerekli tabloları otomatik yaratır.
 */
public final class DatabaseManager {

    private static final String DEFAULT_DB_URL = "jdbc:sqlite:servis.db";
    private static volatile DatabaseManager instance;

    private final String dbUrl;
    private final Object dbLock = new Object();
    private Connection connection;

    private DatabaseManager(String dbUrl) {
        this.dbUrl = dbUrl;
        initializeConnectionAndSchema();
    }

    public static DatabaseManager getInstance() {
        if (instance == null) {
            synchronized (DatabaseManager.class) {
                if (instance == null) {
                    instance = new DatabaseManager(DEFAULT_DB_URL);
                }
            }
        }
        return instance;
    }

    @FunctionalInterface
    public interface SqlTask<T> {
        T execute(Connection conn) throws SQLException;
    }

    @FunctionalInterface
    public interface SqlVoidTask {
        void execute(Connection conn) throws SQLException;
    }

    public <T> T execute(SqlTask<T> task) {
        synchronized (dbLock) {
            try {
                Connection conn = getOrReconnect();
                return task.execute(conn);
            } catch (SQLException e) {
                throw new RuntimeException("Veritabanı işlemi başarısız: " + e.getMessage(), e);
            }
        }
    }

    public void executeVoid(SqlVoidTask task) {
        synchronized (dbLock) {
            try {
                Connection conn = getOrReconnect();
                task.execute(conn);
            } catch (SQLException e) {
                throw new RuntimeException("Veritabanı işlemi başarısız: " + e.getMessage(), e);
            }
        }
    }

    public Connection getConnection() {
        synchronized (dbLock) {
            try {
                return getOrReconnect();
            } catch (SQLException e) {
                throw new RuntimeException("SQLite bağlantısı kurulamadı: " + e.getMessage(), e);
            }
        }
    }

    private Connection getOrReconnect() throws SQLException {
        if (connection == null || connection.isClosed()) {
            connection = DriverManager.getConnection(dbUrl);
            try (Statement stmt = connection.createStatement()) {
                stmt.execute("PRAGMA foreign_keys = ON;");
                stmt.execute("PRAGMA busy_timeout = 5000;");
            }
        }
        return connection;
    }

    private void initializeConnectionAndSchema() {
        executeVoid(conn -> {
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("""
                        CREATE TABLE IF NOT EXISTS users (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            full_name TEXT NOT NULL,
                            email TEXT NOT NULL UNIQUE,
                            password_hash TEXT NOT NULL,
                            phone TEXT NOT NULL,
                            role TEXT NOT NULL,
                            address TEXT,
                            specialization TEXT,
                            employee_code TEXT,
                            department TEXT,
                            active INTEGER NOT NULL DEFAULT 1,
                            created_at TEXT NOT NULL
                        );
                        """);

                stmt.execute("""
                        CREATE TABLE IF NOT EXISTS vehicles (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            customer_id INTEGER NOT NULL,
                            plate TEXT NOT NULL UNIQUE,
                            brand TEXT NOT NULL,
                            model TEXT NOT NULL,
                            year INTEGER NOT NULL,
                            mileage INTEGER NOT NULL DEFAULT 0,
                            created_at TEXT NOT NULL,
                            FOREIGN KEY (customer_id) REFERENCES users(id) ON DELETE CASCADE
                        );
                        """);

                stmt.execute("""
                        CREATE TABLE IF NOT EXISTS service_types (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            name TEXT NOT NULL UNIQUE,
                            description TEXT,
                            base_price REAL NOT NULL,
                            estimated_duration_minutes INTEGER NOT NULL DEFAULT 60,
                            active INTEGER NOT NULL DEFAULT 1,
                            created_at TEXT NOT NULL
                        );
                        """);

                stmt.execute("""
                        CREATE TABLE IF NOT EXISTS appointments (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            customer_id INTEGER NOT NULL,
                            vehicle_id INTEGER NOT NULL,
                            service_type_id INTEGER NOT NULL,
                            appointment_date TEXT NOT NULL,
                            description TEXT,
                            status TEXT NOT NULL DEFAULT 'BEKLIYOR',
                            created_at TEXT NOT NULL,
                            FOREIGN KEY (customer_id) REFERENCES users(id) ON DELETE CASCADE,
                            FOREIGN KEY (vehicle_id) REFERENCES vehicles(id) ON DELETE CASCADE,
                            FOREIGN KEY (service_type_id) REFERENCES service_types(id)
                        );
                        """);

                stmt.execute("""
                        CREATE TABLE IF NOT EXISTS work_orders (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            appointment_id INTEGER,
                            vehicle_id INTEGER NOT NULL,
                            customer_id INTEGER NOT NULL,
                            staff_id INTEGER,
                            service_type_id INTEGER NOT NULL,
                            status TEXT NOT NULL DEFAULT 'BEKLIYOR',
                            pricing_type TEXT NOT NULL DEFAULT 'STANDARD',
                            base_price REAL NOT NULL DEFAULT 0,
                            extra_parts_cost REAL NOT NULL DEFAULT 0,
                            total_price REAL NOT NULL DEFAULT 0,
                            technician_notes TEXT,
                            completed_at TEXT,
                            delivered_at TEXT,
                            created_at TEXT NOT NULL,
                            FOREIGN KEY (appointment_id) REFERENCES appointments(id),
                            FOREIGN KEY (vehicle_id) REFERENCES vehicles(id) ON DELETE CASCADE,
                            FOREIGN KEY (customer_id) REFERENCES users(id) ON DELETE CASCADE,
                            FOREIGN KEY (staff_id) REFERENCES users(id),
                            FOREIGN KEY (service_type_id) REFERENCES service_types(id)
                        );
                        """);

                stmt.execute("""
                        CREATE TABLE IF NOT EXISTS notifications (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            user_id INTEGER NOT NULL,
                            work_order_id INTEGER,
                            title TEXT NOT NULL,
                            message TEXT NOT NULL,
                            is_read INTEGER NOT NULL DEFAULT 0,
                            created_at TEXT NOT NULL,
                            FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
                            FOREIGN KEY (work_order_id) REFERENCES work_orders(id) ON DELETE SET NULL
                        );
                        """);

                stmt.execute("""
                        CREATE TABLE IF NOT EXISTS maintenance_history (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            vehicle_id INTEGER NOT NULL,
                            work_order_id INTEGER UNIQUE,
                            service_type_name TEXT NOT NULL,
                            performed_by_name TEXT,
                            mileage_at_service INTEGER NOT NULL DEFAULT 0,
                            notes TEXT,
                            total_cost REAL NOT NULL DEFAULT 0,
                            status TEXT NOT NULL,
                            service_date TEXT NOT NULL,
                            created_at TEXT NOT NULL,
                            FOREIGN KEY (vehicle_id) REFERENCES vehicles(id) ON DELETE CASCADE,
                            FOREIGN KEY (work_order_id) REFERENCES work_orders(id) ON DELETE SET NULL
                        );
                        """);

                stmt.execute("""
                        CREATE TABLE IF NOT EXISTS sessions (
                            token TEXT PRIMARY KEY,
                            user_id INTEGER NOT NULL,
                            role TEXT NOT NULL,
                            created_at TEXT NOT NULL,
                            FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                        );
                        """);
            }
        });
    }
}
