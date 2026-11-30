package Servlet;

import Conexion.Conexion;
import Modelo.Usuario;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@WebServlet(name = "AdminResenasServlet", urlPatterns = {"/AdminResenasServlet"})
public class AdminResenasServlet extends HttpServlet {
    private final Conexion conexion = new Conexion();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        Usuario admin = session == null ? null : (Usuario) session.getAttribute("usuarioLogueado");
        if (admin == null || admin.getRolesIdRol() != 1) {
            response.sendRedirect(request.getContextPath() + "/Vista/Login.jsp");
            return;
        }
        List<Map<String,Object>> resenas = new ArrayList<>();
        String sql = "SELECT r.id_resena, r.observacion, r.calificacion, r.fecha, "
                + "u.nombre, u.apellido, u.correo, r.producto_id_producto, p.nombre_prod AS producto "
                + "FROM resena_usuario r INNER JOIN usuario u ON r.usuario_id_usuario=u.id_usuario "
                + "LEFT JOIN producto p ON r.producto_id_producto=p.id_producto "
                + "ORDER BY r.fecha DESC";
        try (Connection c = conexion.getConn(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String,Object> m = new HashMap<>();
                m.put("id", rs.getInt("id_resena"));
                m.put("observacion", rs.getString("observacion"));
                m.put("calificacion", rs.getInt("calificacion"));
                m.put("fecha", rs.getTimestamp("fecha"));
                m.put("usuario", rs.getString("nombre") + " " + rs.getString("apellido"));
                m.put("correo", rs.getString("correo"));
                m.put("productoId", rs.getInt("producto_id_producto"));
                m.put("producto", rs.getString("producto"));
                resenas.add(m);
            }
        } catch (Exception e) {
            request.setAttribute("errorResenas", "No fue posible cargar las reseñas: " + e.getMessage());
        }
        request.setAttribute("resenasAdmin", resenas);
        request.setAttribute("tituloAdmin", "RESEÑAS DE CLIENTES");
        request.getRequestDispatcher("/Vista/adminResenas.jsp").forward(request, response);
    }
}
