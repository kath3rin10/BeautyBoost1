package Conexion;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Conexion centralizada a la base de datos de Beauty Boost.
 * Prueba el puerto 3307 (configuracion habitual del proyecto) y luego 3306.
 */
public class Conexion {

    private static final String DRIVER = "com.mysql.cj.jdbc.Driver";
    private static final String USER = "root";
    private static final String PASSWORD = "";
    private static final String DATABASE = "script_beauty_boost";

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

        String[] urls = {
            "jdbc:mysql://localhost:3308/" + DATABASE + "?useSSL=false&allowPublicKeyRetrieval=true&useUnicode=true&characterEncoding=UTF-8&serverTimezone=America/Bogota",
        };

        for (String url : urls) {
            try {
                Connection c = DriverManager.getConnection(url, USER, PASSWORD);
                System.out.println("Conexion exitosa a " + DATABASE + " usando " + url);
                return c;
            } catch (SQLException e) {
                System.err.println("No se pudo conectar a " + url + ": " + e.getMessage());
            }
        }

        System.err.println("ERROR: No fue posible conectar con MySQL en los puertos 3307 ni 3306.");
        return null;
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
