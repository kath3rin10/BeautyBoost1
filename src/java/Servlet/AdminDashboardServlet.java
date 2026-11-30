package Servlet;

import Conexion.Conexion;
import Modelo.Usuario;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet(name = "AdminDashboardServlet", urlPatterns = {"/AdminDashboardServlet"})
public class AdminDashboardServlet extends HttpServlet {

    private final Conexion conexion = new Conexion();

    private boolean esAdministrador(HttpSession session) {
        Usuario admin = session == null ? null : (Usuario) session.getAttribute("usuarioLogueado");
        return admin != null && admin.getRolesIdRol() == 1;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession(false);
        if (!esAdministrador(session)) {
            response.sendRedirect(request.getContextPath() + "/Vista/Login.jsp");
            return;
        }

        double ventasTotales = 0D;
        int pedidosPendientes = 0;
        int stockBajo = 0;
        int productosRegistrados = 0;
        int clientesRegistrados = 0;
        int stockActivo = 0;
        int stockBajoCount = 0;
        int stockAgotado = 0;
        List<Number> ventasMensuales = new ArrayList<>();
        List<Number> pedidosMensuales = new ArrayList<>();
        List<Map<String,Object>> inventarioDashboard = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            ventasMensuales.add(0D);
            pedidosMensuales.add(0);
        }

        try (Connection conn = conexion.getConn()) {
            if (conn != null) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT COALESCE(SUM(total),0) FROM pedido")) {
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) ventasTotales = rs.getDouble(1);
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT COUNT(*) FROM pedido WHERE estado_pedido_id_estado_pedido = 1 OR LOWER(TRIM(estado_pedido)) = 'pendiente'")) {
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) pedidosPendientes = rs.getInt(1);
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT COUNT(*) FROM producto WHERE stock BETWEEN 1 AND 10")) {
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) stockBajo = rs.getInt(1);
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM producto")) {
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) productosRegistrados = rs.getInt(1);
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT p.id_producto, p.nombre_prod, p.stock, p.estado_producto, c.nombre_categoria "
                      + "FROM producto p LEFT JOIN categoria c ON p.categoria_id_categoria = c.id_categoria "
                      + "ORDER BY p.stock ASC, p.id_producto DESC LIMIT 8")) {
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            Map<String,Object> item = new HashMap<>();
                            item.put("id", rs.getInt("id_producto"));
                            item.put("nombre", rs.getString("nombre_prod"));
                            item.put("stock", rs.getInt("stock"));
                            item.put("estado", rs.getString("estado_producto"));
                            item.put("categoria", rs.getString("nombre_categoria"));
                            inventarioDashboard.add(item);
                        }
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT COUNT(*) FROM usuario")) {
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) clientesRegistrados = rs.getInt(1);
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT MONTH(fecha_pedido) AS mes, COALESCE(SUM(total),0) AS ventas, COUNT(*) AS pedidos "
                      + "FROM pedido WHERE YEAR(fecha_pedido) = YEAR(CURDATE()) "
                      + "GROUP BY MONTH(fecha_pedido) ORDER BY MONTH(fecha_pedido)")) {
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            int mes = rs.getInt("mes");
                            if (mes >= 1 && mes <= 12) {
                                ventasMensuales.set(mes - 1, rs.getDouble("ventas"));
                                pedidosMensuales.set(mes - 1, rs.getInt("pedidos"));
                            }
                        }
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT "
                      + "SUM(CASE WHEN stock > 10 THEN 1 ELSE 0 END), "
                      + "SUM(CASE WHEN stock BETWEEN 1 AND 10 THEN 1 ELSE 0 END), "
                      + "SUM(CASE WHEN stock <= 0 THEN 1 ELSE 0 END) "
                      + "FROM producto")) {
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            stockActivo = rs.getInt(1);
                            stockBajoCount = rs.getInt(2);
                            stockAgotado = rs.getInt(3);
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Dashboard Beauty Boost: no se pudieron cargar todas las métricas: " + e.getMessage());
        }

        request.setAttribute("ventasTotales", ventasTotales);
        request.setAttribute("pedidosPendientes", pedidosPendientes);
        request.setAttribute("stockBajo", stockBajo);
        request.setAttribute("clientesRegistrados", clientesRegistrados);
        request.setAttribute("productosRegistrados", productosRegistrados);
        request.setAttribute("ventasMensuales", ventasMensuales);
        request.setAttribute("pedidosMensuales", pedidosMensuales);
        request.setAttribute("stockActivo", stockActivo);
        request.setAttribute("stockBajoCount", stockBajoCount);
        request.setAttribute("stockAgotado", stockAgotado);
        request.setAttribute("inventarioDashboard", inventarioDashboard);
        request.getRequestDispatcher("/Vista/adminDashboard.jsp").forward(request, response);
    }
}
