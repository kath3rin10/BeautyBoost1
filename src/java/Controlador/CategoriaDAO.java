package Controlador;

import Conexion.Conexion;
import Modelo.Categoria;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CategoriaDAO {

    private final Conexion conect = new Conexion();

    public List<Categoria> consultarCategorias() {
        List<Categoria> lista = new ArrayList<>();
        Connection conn = conect.getConn();
        if (conn == null) {
            System.out.println("Error crítico: No se pudo obtener conexión en consultarCategorias.");
            return lista;
        }
        try {
            PreparedStatement ps = conn.prepareStatement("SELECT id_categoria, nombre_categoria FROM categoria");
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Categoria cat = new Categoria();
                cat.setIdCategoria(rs.getInt("id_categoria"));
                cat.setNombreCategoria(rs.getString("nombre_categoria"));
                lista.add(cat);
            }
            rs.close();
            ps.close();
        } catch (SQLException e) {
            System.out.println("Error al listar categorías: " + e.getMessage());
        }
        return lista;
    }

    public Categoria consultarCategoria(int id) {
        Categoria cat = null;
        Connection conn = conect.getConn();
        try {
            PreparedStatement ps = conn.prepareStatement("SELECT * FROM categoria WHERE id_categoria = ?");
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                cat = new Categoria();
                cat.setIdCategoria(rs.getInt("id_categoria"));
                cat.setNombreCategoria(rs.getString("nombre_categoria"));
            }
            rs.close();
            ps.close();
        } catch (SQLException e) {
            System.out.println("Error al consultar categoría: " + e.getMessage());
        }
        return cat;
    }

    public boolean insertarCategoria(Categoria cat) {
        if (cat == null || cat.getNombreCategoria() == null || cat.getNombreCategoria().trim().isEmpty()) return false;
        Connection conn = conect.getConn();
        if (conn == null) return false;
        String sql = "INSERT INTO categoria (nombre_categoria) VALUES (?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, cat.getNombreCategoria().trim());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Error al insertar categoría: " + e.getMessage());
            return false;
        }
    }

    public boolean actualizarCategoria(Categoria cat) {
        if (cat == null || cat.getIdCategoria() <= 0 || cat.getNombreCategoria() == null || cat.getNombreCategoria().trim().isEmpty()) return false;
        Connection conn = conect.getConn();
        if (conn == null) return false;
        String sql = "UPDATE categoria SET nombre_categoria = ? WHERE id_categoria = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, cat.getNombreCategoria().trim());
            ps.setInt(2, cat.getIdCategoria());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Error al actualizar categoría: " + e.getMessage());
            return false;
        }
    }

    public boolean eliminarCategoria(int id) {
        if (id <= 0) return false;
        Connection conn = conect.getConn();
        if (conn == null) return false;
        String sql = "DELETE FROM categoria WHERE id_categoria = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("No se pudo eliminar categoría " + id + ": " + e.getMessage());
            return false;
        }
    }

    public boolean inactivarCategoria(int id) {
        boolean inactivado = false;
        Connection conn = conect.getConn();
        try {
            PreparedStatement ps = conn.prepareStatement("UPDATE categoria SET estado = 'INACTIVO' WHERE id_categoria = ?");
            ps.setInt(1, id);

            if (ps.executeUpdate() > 0) {
                inactivado = true;
                System.out.println("Categoría inactivada exitosamente");
            }
            ps.close();
        } catch (SQLException e) {
            System.out.println("Error al inactivar categoría: " + e.getMessage());
        }
        return inactivado;
    }

    public boolean activarCategoria(int id) {
        boolean activado = false;
        Connection conn = conect.getConn();
        try {
            PreparedStatement ps = conn.prepareStatement("UPDATE categoria SET estado = 'ACTIVO' WHERE id_categoria = ?");
            ps.setInt(1, id);

            if (ps.executeUpdate() > 0) {
                activado = true;
                System.out.println("Categoría activada exitosamente");
            }
            ps.close();
        } catch (SQLException e) {
            System.out.println("Error al activar categoría: " + e.getMessage());
        }
        return activado;
    }

}