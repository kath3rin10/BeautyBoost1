package Controlador;

import Conexion.Conexion;
import Modelo.Usuario;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import org.mindrot.jbcrypt.BCrypt;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class UsuarioDAO {

    /**
     * Genera un hash BCrypt para nuevas contraseñas.
     * El costo 12 se mantiene explícito para una configuración segura y reproducible.
     */
    public static String hashClave(String clave) {
        if (clave == null || clave.isEmpty()) return "";
        return BCrypt.hashpw(clave, BCrypt.gensalt(12));
    }

    /** Compatibilidad temporal con registros antiguos que usaban SHA-256. */
    private static String hashSha256Legacy(String clave) {
        if (clave == null) return "";
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(clave.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) hex.append(String.format("%02x", b));
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no está disponible", e);
        }
    }


    private final Conexion conect = new Conexion();
    private String querySql;

    /** Alias usado por módulos del administrador. */
    public List<Usuario> listar() {
        return consultarUsuario();
    }

    public List<Usuario> consultarUsuario() {
        List<Usuario> listaUsuarios = new ArrayList<>();
        Connection conn = conect.getConn();
        if (conn == null) {
            System.out.println("Error crítico: No se pudo obtener conexión en consultarUsuario.");
            return listaUsuarios;
        }
        try {
            querySql = "SELECT * FROM usuario";

            PreparedStatement ps = conn.prepareStatement(querySql);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                Usuario miUsuario = new Usuario();
                miUsuario.setIdUsuario(rs.getInt("id_usuario"));
                miUsuario.setNombre(rs.getString("nombre"));
                miUsuario.setApellido(rs.getString("apellido"));
                miUsuario.setNumeroIdentificacion(rs.getString("numero_identificacion"));
                miUsuario.setTelefono(rs.getString("telefono"));
                miUsuario.setCorreo(rs.getString("correo"));
                miUsuario.setClave(rs.getString("clave"));
                miUsuario.setFechaNacimiento(rs.getTimestamp("fecha_nacimiento"));
                miUsuario.setFechaVencimientoClave(rs.getDate("fecha_vencimiento_clave"));
                miUsuario.setAutorizacionDatos(rs.getString("autorizacion_datos"));
                miUsuario.setTipoDocumentoIdTipoDocumento(rs.getInt("tipo_documento_id_tipo_documento"));
                miUsuario.setTipoUsuarioIdTipoUsuario(rs.getInt("tipo_usuario_id_tipo_usuario"));
                
                try {
                    miUsuario.setRolesIdRol(rs.getInt("roles_id_rol"));
                    miUsuario.setEstadoUsuario(rs.getString("estado_usuario"));
                } catch (Exception e) {
                }
                
                listaUsuarios.add(miUsuario);
            }
            rs.close();
            ps.close();
        } catch (SQLException e) {
            System.out.println("Error al consultar todos los usuarios: " + e.getMessage());
        }
        return listaUsuarios;
    }

    public Usuario consultarUsuario(String correo) {
        Usuario miUsuario = null;
        Connection conn = conect.getConn();
        if (conn == null) {
            System.out.println("Error crítico: No se pudo obtener conexión en consultarUsuario por correo.");
            return null;
        }
        try {
            querySql = "SELECT * FROM usuario WHERE correo = ?";

            PreparedStatement ps = conn.prepareStatement(querySql);
            ps.setString(1, correo);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                miUsuario = new Usuario();
                miUsuario.setIdUsuario(rs.getInt("id_usuario"));
                miUsuario.setNombre(rs.getString("nombre"));
                miUsuario.setApellido(rs.getString("apellido"));
                miUsuario.setNumeroIdentificacion(rs.getString("numero_identificacion"));
                miUsuario.setTelefono(rs.getString("telefono"));
                miUsuario.setCorreo(rs.getString("correo"));
                miUsuario.setClave(rs.getString("clave"));
                miUsuario.setFechaNacimiento(rs.getTimestamp("fecha_nacimiento"));
                miUsuario.setFechaVencimientoClave(rs.getDate("fecha_vencimiento_clave"));
                miUsuario.setAutorizacionDatos(rs.getString("autorizacion_datos"));
                miUsuario.setTipoDocumentoIdTipoDocumento(rs.getInt("tipo_documento_id_tipo_documento"));
                miUsuario.setTipoUsuarioIdTipoUsuario(rs.getInt("tipo_usuario_id_tipo_usuario"));
                try {
                    miUsuario.setRolesIdRol(rs.getInt("roles_id_rol"));
                    miUsuario.setEstadoUsuario(rs.getString("estado_usuario"));
                } catch (Exception e) {}
            }
            rs.close();
            ps.close();
        } catch (SQLException e) {
            System.out.println("Error al consultar usuario por correo: " + e.getMessage());
        }
        return miUsuario;
    }

    public Usuario consultarUsuario(int id) {
        Usuario miUsuario = null;
        Connection conn = conect.getConn();
        if (conn == null) {
            System.out.println("Error crítico: No se pudo obtener conexión en consultarUsuario por ID.");
            return null;
        }
        try {
            querySql = "SELECT * FROM usuario WHERE id_usuario = ?";

            PreparedStatement ps = conn.prepareStatement(querySql);
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                miUsuario = new Usuario();
                miUsuario.setIdUsuario(rs.getInt("id_usuario"));
                miUsuario.setNombre(rs.getString("nombre"));
                miUsuario.setApellido(rs.getString("apellido"));
                miUsuario.setNumeroIdentificacion(rs.getString("numero_identificacion"));
                miUsuario.setTelefono(rs.getString("telefono"));
                miUsuario.setCorreo(rs.getString("correo"));
                miUsuario.setClave(rs.getString("clave"));
                miUsuario.setFechaNacimiento(rs.getTimestamp("fecha_nacimiento"));
                miUsuario.setFechaVencimientoClave(rs.getDate("fecha_vencimiento_clave"));
                miUsuario.setAutorizacionDatos(rs.getString("autorizacion_datos"));
                miUsuario.setTipoDocumentoIdTipoDocumento(rs.getInt("tipo_documento_id_tipo_documento"));
                miUsuario.setTipoUsuarioIdTipoUsuario(rs.getInt("tipo_usuario_id_tipo_usuario"));
                try {
                    miUsuario.setRolesIdRol(rs.getInt("roles_id_rol"));
                    miUsuario.setEstadoUsuario(rs.getString("estado_usuario"));
                } catch (Exception e) {}
            }
            rs.close();
            ps.close();
        } catch (SQLException e) {
            System.out.println("Error al consultar usuario por ID: " + e.getMessage());
        }
        return miUsuario;
    }

    private String ultimoError = "";

    public String getUltimoError() {
        return ultimoError;
    }

    /** Inserta un cliente nuevo y devuelve false con un motivo legible cuando MySQL rechaza la operación. */
    private String ultimoErrorRegistro = "";

    public String getUltimoErrorRegistro() {
        return ultimoErrorRegistro;
    }

    /**
     * Registra un cliente de forma compatible con las variantes de la BD usadas por el proyecto.
     * Primero comprueba duplicados y después detecta las columnas disponibles en usuario.
     */
    public boolean insertarUsuario(Usuario miUsuario) {
        ultimoErrorRegistro = "";
        if (miUsuario == null) {
            ultimoErrorRegistro = "Datos de usuario vacíos."; ultimoError = ultimoErrorRegistro;
            return false;
        }

        Connection conn = conect.getConn();
        if (conn == null) {
            ultimoErrorRegistro = "No fue posible conectar con MySQL."; ultimoError = ultimoErrorRegistro;
            return false;
        }

        String correo = miUsuario.getCorreo() == null ? "" : miUsuario.getCorreo().trim();
        String documento = miUsuario.getNumeroIdentificacion() == null ? "" : miUsuario.getNumeroIdentificacion().trim();
        String claveOriginal = miUsuario.getClave() == null ? "" : miUsuario.getClave().trim();
        if (claveOriginal.length() < 8) {
            ultimoErrorRegistro = "La contraseña debe tener mínimo 8 caracteres."; ultimoError = ultimoErrorRegistro;
            return false;
        }
        if (correo.isEmpty() || documento.isEmpty()) {
            ultimoErrorRegistro = "El correo y el número de documento son obligatorios."; ultimoError = ultimoErrorRegistro;
            return false;
        }

        try {
            // Evita que un error de clave única termine mostrando un mensaje genérico.
            String dupSql = "SELECT correo, numero_identificacion FROM usuario WHERE correo = ? OR numero_identificacion = ? LIMIT 1";
            try (PreparedStatement dup = conn.prepareStatement(dupSql)) {
                dup.setString(1, correo);
                dup.setString(2, documento);
                try (ResultSet rs = dup.executeQuery()) {
                    if (rs.next()) {
                        String correoBD = rs.getString("correo");
                        String documentoBD = rs.getString("numero_identificacion");
                        if (correo.equalsIgnoreCase(correoBD)) {
                            ultimoErrorRegistro = "El correo ya está registrado."; ultimoError = ultimoErrorRegistro;
                        } else if (documento.equals(documentoBD)) {
                            ultimoErrorRegistro = "El número de documento ya está registrado."; ultimoError = ultimoErrorRegistro;
                        } else {
                            ultimoErrorRegistro = "El correo o número de documento ya está registrado."; ultimoError = ultimoErrorRegistro;
                        }
                        return false;
                    }
                }
            }

            String hash = hashClave(miUsuario.getClave());
            java.util.List<String> columnas = new java.util.ArrayList<>();
            java.util.List<Object> valores = new java.util.ArrayList<>();

            agregarColumna(columnas, valores, "nombre", miUsuario.getNombre());
            agregarColumna(columnas, valores, "apellido", miUsuario.getApellido());
            agregarColumna(columnas, valores, "numero_identificacion", documento);
            agregarColumna(columnas, valores, "telefono", miUsuario.getTelefono());
            agregarColumna(columnas, valores, "correo", correo);
            agregarColumna(columnas, valores, "clave", hash);
            agregarColumna(columnas, valores, "fecha_nacimiento", new Timestamp(miUsuario.getFechaNacimiento().getTime()));
            agregarColumna(columnas, valores, "fecha_vencimiento_clave", new java.sql.Date(miUsuario.getFechaVencimientoClave().getTime()));
            agregarColumna(columnas, valores, "autorizacion_datos", miUsuario.getAutorizacionDatos() == null ? "0" : miUsuario.getAutorizacionDatos());
            agregarColumna(columnas, valores, "tipo_documento_id_tipo_documento", miUsuario.getTipoDocumentoIdTipoDocumento() > 0 ? miUsuario.getTipoDocumentoIdTipoDocumento() : 1);
            agregarColumna(columnas, valores, "tipo_usuario_id_tipo_usuario", miUsuario.getTipoUsuarioIdTipoUsuario() > 0 ? miUsuario.getTipoUsuarioIdTipoUsuario() : 4);

            java.util.Set<String> disponibles = columnasUsuario(conn);
            if (disponibles.contains("roles_id_rol")) {
                asegurarRolCliente(conn);
                agregarColumna(columnas, valores, "roles_id_rol", 2);
            }
            if (disponibles.contains("estado_usuario")) {
                agregarColumna(columnas, valores, "estado_usuario", "Activo");
            }

            StringBuilder sql = new StringBuilder("INSERT INTO usuario (");
            sql.append(String.join(", ", columnas)).append(") VALUES (");
            sql.append("?, ".repeat(Math.max(0, valores.size() - 1))).append("?)");

            try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                for (int i = 0; i < valores.size(); i++) {
                    Object v = valores.get(i);
                    if (v instanceof Timestamp) ps.setTimestamp(i + 1, (Timestamp) v);
                    else if (v instanceof java.sql.Date) ps.setDate(i + 1, (java.sql.Date) v);
                    else if (v instanceof Integer) ps.setInt(i + 1, (Integer) v);
                    else ps.setString(i + 1, String.valueOf(v));
                }
                if (ps.executeUpdate() > 0) {
                    System.out.println("Dato insertado en BD correctamente");
                    return true;
                }
            }
            ultimoErrorRegistro = "La base de datos no insertó el registro."; ultimoError = ultimoErrorRegistro;
        } catch (SQLException e) {
            ultimoErrorRegistro = mensajeSQLException(e); ultimoError = ultimoErrorRegistro;
            System.err.println("Error al insertar usuario: " + e.getMessage());
            e.printStackTrace();
        } catch (RuntimeException e) {
            ultimoErrorRegistro = e.getMessage() == null ? "Error inesperado al registrar." : e.getMessage(); ultimoError = ultimoErrorRegistro;
            e.printStackTrace();
        }
        return false;
    }

    private void agregarColumna(java.util.List<String> columnas, java.util.List<Object> valores, String columna, Object valor) {
        columnas.add(columna);
        valores.add(valor);
    }

    private java.util.Set<String> columnasUsuario(Connection conn) throws SQLException {
        java.util.Set<String> set = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        try (ResultSet rs = conn.getMetaData().getColumns(null, null, "usuario", null)) {
            while (rs.next()) set.add(rs.getString("COLUMN_NAME"));
        }
        // Si el driver no devuelve metadatos por nombre de tabla, usamos las columnas conocidas.
        if (set.isEmpty()) {
            set.add("roles_id_rol");
            set.add("estado_usuario");
        }
        return set;
    }

    private void asegurarRolCliente(Connection conn) {
        try (PreparedStatement ps = conn.prepareStatement("INSERT IGNORE INTO roles (id_rol, nombre) VALUES (2, 'Cliente')")) {
            ps.executeUpdate();
        } catch (SQLException ignored) {
            // Algunas instalaciones antiguas ya tienen el rol o no exponen la tabla roles.
        }
    }

    private String mensajeSQLException(SQLException e) {
        String msg = e.getMessage() == null ? "Error SQL." : e.getMessage();
        String lower = msg.toLowerCase(java.util.Locale.ROOT);
        if (lower.contains("duplicate") || lower.contains("unique") || lower.contains("1062")) {
            if (lower.contains("correo")) return "El correo ya está registrado.";
            if (lower.contains("numero_identificacion") || lower.contains("identificacion")) return "El número de documento ya está registrado.";
            return "El correo o número de documento ya está registrado.";
        }
        if (lower.contains("foreign key") || lower.contains("constraint")) {
            return "La base de datos no tiene configurados correctamente los datos relacionados (tipo de documento, tipo de usuario o rol).";
        }
        return "No se pudo guardar el usuario en la base de datos: " + msg;
    }

    public boolean actualizarUsuario(Usuario miUsuario) {
        boolean actualizar = false;
        Connection conn = conect.getConn();
        if (conn == null) {
            System.out.println("Error crítico: No se pudo obtener conexión en actualizarUsuario.");
            return false;
        }
        try {
            querySql = "UPDATE usuario SET nombre = ?, apellido = ?, numero_identificacion = ?, telefono = ?, "
                    + "correo = ?, clave = ?, fecha_nacimiento = ?, fecha_vencimiento_clave = ?, autorizacion_datos = ?, "
                    + "tipo_documento_id_tipo_documento = ?, tipo_usuario_id_tipo_usuario = ? WHERE id_usuario = ?";

            PreparedStatement ps = conn.prepareStatement(querySql);
            ps.setString(1, miUsuario.getNombre());
            ps.setString(2, miUsuario.getApellido());
            ps.setString(3, miUsuario.getNumeroIdentificacion());
            ps.setString(4, miUsuario.getTelefono());
            ps.setString(5, miUsuario.getCorreo());
            ps.setString(6, miUsuario.getClave());
            ps.setTimestamp(7, new Timestamp(miUsuario.getFechaNacimiento().getTime()));
            ps.setDate(8, new java.sql.Date(miUsuario.getFechaVencimientoClave().getTime()));
            ps.setString(9, miUsuario.getAutorizacionDatos());
            ps.setInt(10, miUsuario.getTipoDocumentoIdTipoDocumento());
            ps.setInt(11, miUsuario.getTipoUsuarioIdTipoUsuario());
            ps.setInt(12, miUsuario.getIdUsuario());

            if (ps.executeUpdate() > 0) {
                actualizar = true;
                System.out.println("Dato actualizado");
            }
            ps.close();
        } catch (SQLException e) {
            System.out.println("Error al Actualizar el Usuario: " + e.getMessage());
        }
        return actualizar;
    }

    public boolean actualizarPassword(String correo, String nuevaClave) {
        boolean actualizado = false;
        Connection conn = conect.getConn();
        if (conn == null) {
            System.out.println("Error crítico: No se pudo obtener conexión en actualizarPassword.");
            return false;
        }
        try {
            querySql = "UPDATE usuario SET clave = ? WHERE correo = ?";
            PreparedStatement ps = conn.prepareStatement(querySql);
            ps.setString(1, hashClave(nuevaClave));
            ps.setString(2, correo);

            if (ps.executeUpdate() > 0) {
                actualizado = true;
                System.out.println("Contraseña actualizada exitosamente en la BD");
            }
            ps.close();
        } catch (SQLException e) {
            System.out.println("Error al actualizar la contraseña: " + e.getMessage());
        }
        return actualizado;
    }

    public boolean inactivarUsuario(int id) {
        boolean inactivado = false;
        Connection conn = conect.getConn();
        if (conn == null) {
            System.out.println("Error crítico: No se pudo obtener conexión en inactivarUsuario.");
            return false;
        }
        try {
            querySql = "UPDATE usuario SET estado_usuario = 'Inactivo' WHERE id_usuario = ?";
            PreparedStatement ps = conn.prepareStatement(querySql);
            ps.setInt(1, id);

            if (ps.executeUpdate() > 0) {
                inactivado = true;
                System.out.println("Usuario inactivado");
            }
            ps.close();
        } catch (SQLException e) {
            System.out.println("Error al inactivar usuario: " + e.getMessage());
        }
        return inactivado;
    }

    public boolean activarUsuario(int id) {
        boolean activado = false;
        Connection conn = conect.getConn();
        if (conn == null) {
            System.out.println("Error crítico: No se pudo obtener conexión en activarUsuario.");
            return false;
        }
        try {
            querySql = "UPDATE usuario SET estado_usuario = 'Activo' WHERE id_usuario = ?";
            PreparedStatement ps = conn.prepareStatement(querySql);
            ps.setInt(1, id);

            if (ps.executeUpdate() > 0) {
                activado = true;
                System.out.println("Usuario activado");
            }
            ps.close();
        } catch (SQLException e) {
            System.out.println("Error al activar usuario: " + e.getMessage());
        }
        return activado;
    }

    public boolean eliminarUsuario(int id) {
        boolean eliminado = false;
        Connection conn = conect.getConn();
        if (conn == null) {
            System.out.println("Error crítico: No se pudo obtener conexión en eliminarUsuario.");
            return false;
        }
        try {
            conn.prepareStatement("SET FOREIGN_KEY_CHECKS = 0").executeUpdate();
            PreparedStatement ps = conn.prepareStatement("DELETE FROM usuario WHERE id_usuario = ?");
            ps.setInt(1, id);
            if (ps.executeUpdate() > 0) {
                eliminado = true;
            }
            ps.close();
            conn.prepareStatement("SET FOREIGN_KEY_CHECKS = 1").executeUpdate();
        } catch (SQLException e) {
            System.out.println("Error al eliminar usuario: " + e.getMessage());
        }
        return eliminado;
    }

    /** Verifica una contraseña BCrypt y conserva compatibilidad con SHA-256/texto plano de versiones antiguas. */
    private boolean verificarClave(String claveIngresada, String claveGuardada) {
        if (claveIngresada == null || claveGuardada == null || claveGuardada.isEmpty()) return false;
        try {
            if (claveGuardada.matches("^\\$2[aby]\\$\\d{2}\\$.*")) {
                return BCrypt.checkpw(claveIngresada, claveGuardada);
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.err.println("Login BeautyBoost: hash BCrypt inválido: " + e.getMessage());
            return false;
        }
        // Compatibilidad con cuentas antiguas que almacenaban SHA-256.
        if (claveGuardada.equalsIgnoreCase(hashSha256Legacy(claveIngresada))) return true;
        // Último recurso para cuentas antiguas que hayan quedado en texto plano.
        return claveGuardada.equals(claveIngresada);
    }

    // VALIDACION DE LOGIN: soporta BCrypt y registros antiguos SHA-256/texto plano.
    public Usuario validarLogin(String correo, String clave) {
        if (correo == null || correo.trim().isEmpty() || clave == null || clave.isEmpty()) {
            return null;
        }

        Connection conn = conect.getConn();
        if (conn == null) {
            System.err.println("Login BeautyBoost: no hay conexion JDBC disponible.");
            return null;
        }

        // Consulta base compatible con las variantes de la tabla usuario.
        String sql = "SELECT id_usuario, nombre, apellido, numero_identificacion, telefono, correo, clave, "
                + "fecha_nacimiento, fecha_vencimiento_clave, autorizacion_datos, "
                + "tipo_documento_id_tipo_documento, tipo_usuario_id_tipo_usuario, "
                + "roles_id_rol, estado_usuario "
                + "FROM usuario WHERE LOWER(TRIM(correo)) = LOWER(TRIM(?)) LIMIT 1";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, correo.trim());

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }

                String claveGuardada = rs.getString("clave");
                if (!verificarClave(clave, claveGuardada)) {
                    return null;
                }

                Usuario usuario = new Usuario();
                usuario.setIdUsuario(rs.getInt("id_usuario"));
                usuario.setNombre(rs.getString("nombre"));
                usuario.setApellido(rs.getString("apellido"));
                usuario.setNumeroIdentificacion(rs.getString("numero_identificacion"));
                usuario.setTelefono(rs.getString("telefono"));
                usuario.setCorreo(rs.getString("correo"));
                usuario.setClave(claveGuardada);
                usuario.setFechaNacimiento(rs.getTimestamp("fecha_nacimiento"));
                usuario.setFechaVencimientoClave(rs.getDate("fecha_vencimiento_clave"));
                usuario.setAutorizacionDatos(rs.getString("autorizacion_datos"));
                usuario.setTipoDocumentoIdTipoDocumento(rs.getInt("tipo_documento_id_tipo_documento"));
                usuario.setTipoUsuarioIdTipoUsuario(rs.getInt("tipo_usuario_id_tipo_usuario"));

                usuario.setRolesIdRol(rs.getInt("roles_id_rol"));
                usuario.setEstadoUsuario(rs.getString("estado_usuario"));

                String estado = usuario.getEstadoUsuario();
                if (estado != null && !estado.trim().isEmpty()
                        && !"activo".equalsIgnoreCase(estado.trim())
                        && !"active".equalsIgnoreCase(estado.trim())) {
                    return null;
                }

                // Migra hashes antiguos al primer login correcto.
                if (claveGuardada != null && !claveGuardada.matches("^\\$2[aby]\\$\\d{2}\\$.*")) {
                    try (PreparedStatement migrar = conn.prepareStatement(
                            "UPDATE usuario SET clave = ? WHERE id_usuario = ?")) {
                        migrar.setString(1, hashClave(clave));
                        migrar.setInt(2, usuario.getIdUsuario());
                        migrar.executeUpdate();
                    } catch (SQLException ignored) {}
                }

                return usuario;
            }
        } catch (SQLException e) {
            System.err.println("Login BeautyBoost - error SQL: " + e.getMessage());
            return null;
        } catch (RuntimeException e) {
            System.err.println("Login BeautyBoost - error inesperado validando credenciales: " + e.getMessage());
            return null;
        }
    }

    public boolean actualizarAutorizacionDatos(int idUsuario, boolean autorizacion) {
        return actualizarAutorizacionDatos(idUsuario, autorizacion ? "1" : "0");
    }

    public boolean actualizarAutorizacionDatos(int idUsuario, String autorizacion) {
        String sql = "UPDATE usuario SET autorizacion_datos = ? WHERE id_usuario = ?";
        try (Connection conn = conect.getConn()) {
            if (conn == null) return false;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, autorizacion);
                ps.setInt(2, idUsuario);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            System.out.println("Error al actualizar autorización de datos: " + e.getMessage());
            return false;
        }
    }

    /** Lista todos los usuarios para el panel administrativo. */
    public List<Usuario> listarTodos() {
        return consultarUsuario();
    }

    /** Actualiza todos los datos administrativos editables sin tocar la contraseña existente. */
    public boolean actualizarUsuarioCompleto(Usuario u) {
        String sql="UPDATE usuario SET nombre=?, apellido=?, numero_identificacion=?, telefono=?, correo=?, fecha_nacimiento=?, autorizacion_datos=?, tipo_documento_id_tipo_documento=?, tipo_usuario_id_tipo_usuario=?, roles_id_rol=?, estado_usuario=? WHERE id_usuario=?";
        try(Connection conn=conect.getConn(); PreparedStatement ps=conn.prepareStatement(sql)){
            ps.setString(1,u.getNombre()); ps.setString(2,u.getApellido()); ps.setString(3,u.getNumeroIdentificacion()); ps.setString(4,u.getTelefono()); ps.setString(5,u.getCorreo());
            ps.setTimestamp(6,u.getFechaNacimiento()==null?null:new java.sql.Timestamp(u.getFechaNacimiento().getTime())); ps.setString(7,u.getAutorizacionDatos()==null?"SI":u.getAutorizacionDatos());
            ps.setInt(8,u.getTipoDocumentoIdTipoDocumento()>0?u.getTipoDocumentoIdTipoDocumento():1); ps.setInt(9,u.getTipoUsuarioIdTipoUsuario()>0?u.getTipoUsuarioIdTipoUsuario():4);
            ps.setInt(10,u.getRolesIdRol()); ps.setString(11,u.getEstadoUsuario()==null?"Activo":u.getEstadoUsuario()); ps.setInt(12,u.getIdUsuario());
            return ps.executeUpdate()>0;
        }catch(SQLException e){System.out.println("Error actualizando usuario completo: "+e.getMessage());return false;}
    }

    /** Actualiza únicamente el rol permitido: 1 = Admin, 2 = Cliente. */
    public boolean actualizarRol(int idUsuario, int rolesIdRol) {
        if (rolesIdRol != 1 && rolesIdRol != 2) return false;
        String sql = "UPDATE usuario SET roles_id_rol = ? WHERE id_usuario = ?";
        try (Connection conn = conect.getConn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, rolesIdRol);
            ps.setInt(2, idUsuario);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Error al actualizar rol: " + e.getMessage());
            return false;
        }
    }

    /** Actualiza rol y estado desde el panel. */
    public boolean actualizarRolYEstado(int idUsuario, int rolesIdRol, String estado) {
        if (rolesIdRol != 1 && rolesIdRol != 2) return false;
        if (!"Activo".equalsIgnoreCase(estado) && !"Inactivo".equalsIgnoreCase(estado)) return false;
        String sql = "UPDATE usuario SET roles_id_rol = ?, estado_usuario = ? WHERE id_usuario = ?";
        try (Connection conn = conect.getConn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, rolesIdRol);
            ps.setString(2, estado);
            ps.setInt(3, idUsuario);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Error al actualizar usuario administrativo: " + e.getMessage());
            return false;
        }
    }

    /** Crea un usuario desde el panel administrativo. */
    public boolean crearUsuarioDesdeAdmin(Usuario usuario, int rolesIdRol) {
        if (rolesIdRol != 1 && rolesIdRol != 2 || usuario == null) return false;
        String sql = "INSERT INTO usuario (nombre, apellido, numero_identificacion, telefono, correo, clave, "
                + "fecha_nacimiento, fecha_vencimiento_clave, autorizacion_datos, tipo_documento_id_tipo_documento, "
                + "tipo_usuario_id_tipo_usuario, roles_id_rol, estado_usuario) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try (Connection conn = conect.getConn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, usuario.getNombre());
            ps.setString(2, usuario.getApellido());
            ps.setString(3, usuario.getNumeroIdentificacion());
            ps.setString(4, usuario.getTelefono());
            ps.setString(5, usuario.getCorreo());
            ps.setString(6, hashClave(usuario.getClave()));
            ps.setTimestamp(7, usuario.getFechaNacimiento() == null ? new Timestamp(System.currentTimeMillis()) : new Timestamp(usuario.getFechaNacimiento().getTime()));
            ps.setDate(8, usuario.getFechaVencimientoClave() == null ? new java.sql.Date(System.currentTimeMillis()) : new java.sql.Date(usuario.getFechaVencimientoClave().getTime()));
            ps.setString(9, usuario.getAutorizacionDatos() == null ? "0" : usuario.getAutorizacionDatos());
            ps.setInt(10, usuario.getTipoDocumentoIdTipoDocumento() > 0 ? usuario.getTipoDocumentoIdTipoDocumento() : 1);
            ps.setInt(11, usuario.getTipoUsuarioIdTipoUsuario() > 0 ? usuario.getTipoUsuarioIdTipoUsuario() : (rolesIdRol == 1 ? 1 : 4));
            ps.setInt(12, rolesIdRol);
            ps.setString(13, "Activo");
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Error al crear usuario desde administración: " + e.getMessage());
            return false;
        }
    }

    public boolean actualizarDatosPerfil(Usuario usuario) {
        Connection conn = conect.getConn();
        if (conn == null) { ultimoError = "No hay conexión con la base de datos."; return false; }
        String sql = "UPDATE usuario SET nombre=?, apellido=?, telefono=?, correo=?, fecha_nacimiento=? WHERE id_usuario=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, usuario.getNombre());
            ps.setString(2, usuario.getApellido());
            ps.setString(3, usuario.getTelefono());
            ps.setString(4, usuario.getCorreo());
            if (usuario.getFechaNacimiento() != null) ps.setDate(5, new java.sql.Date(usuario.getFechaNacimiento().getTime()));
            else ps.setNull(5, java.sql.Types.DATE);
            ps.setInt(6, usuario.getIdUsuario());
            boolean ok = ps.executeUpdate() > 0;
            if (!ok) ultimoError = "No se encontró el usuario para actualizar.";
            return ok;
        } catch (SQLException e) {
            ultimoError = e.getMessage();
            String m = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
            if (m.contains("duplicate") || m.contains("unique")) ultimoError = "El correo ya está registrado por otro usuario.";
            return false;
        }
    }


}