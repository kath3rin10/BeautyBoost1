package Conexion;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Conexion centralizada a la base de datos de Beauty Boost.
 * Usa variables de entorno de Railway si estan presentes; si no, usa configuracion local.
 */
public class Conexion {

    private static final String DRIVER = "com.mysql.cj.jdbc.Driver";

    private static final String HOST = System.getenv().getOrDefault("MYSQLHOST", "localhost");
    private static final String PORT = System.getenv().getOrDefault("MYSQLPORT", "3308");
    private static final String DATABASE = System.getenv().getOrDefault("MYSQLDATABASE", "script_beauty_boost");
    private static final String USER = System.getenv().getOrDefault("MYSQLUSER", "root");
    private static final String PASSWORD = System.getenv().getOrDefault("MYSQLPASSWORD", "");

    private Connection conn;

    public Conexion() {
        conn = abrirConexion();
    }

    private Connection abrirConexion() {
        try {
            Class.forName(DRIVER);
        } catch (ClassNotFoundException e) {
            System.err.println("No se encontro el driver MySQL: " + e.getMessage());
            return null;
        }

        String url = "jdbc:mysql://" + HOST + ":" + PORT + "/" + DATABASE
                + "?useSSL=false&allowPublicKeyRetrieval=true&useUnicode=true&characterEncoding=UTF-8&serverTimezone=America/Bogota";

        try {
            Connection c = DriverManager.getConnection(url, USER, PASSWORD);
            System.out.println("Conexion exitosa a " + DATABASE + " (" + HOST + ":" + PORT + ")");
            return c;
        } catch (SQLException e) {
            System.err.println("No se pudo conectar a " + url + ": " + e.getMessage());
            return null;
        }
    }

    /** Devuelve una conexion valida; si la anterior se cerro, intenta reconectar. */
    public Connection getConn() {
        try {
            if (conn == null || conn.isClosed()) {
                conn = abrirConexion();
            }
        } catch (SQLException e) {
            conn = abrirConexion();
        }
        return conn;
    }

    /** Alias de compatibilidad usado por algunas clases del proyecto. */
    public Connection getConnection() {
        return getConn();
    }
}