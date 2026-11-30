package Servlet;

import Conexion.Conexion;
import Modelo.Usuario;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

@WebServlet(name = "PedidoEstadoServlet", urlPatterns = {"/PedidoEstadoServlet"})
public class PedidoEstadoServlet extends HttpServlet {
    private final Conexion conexion = new Conexion();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession(false);
        Usuario usuario = session == null ? null : (Usuario) session.getAttribute("usuarioLogueado");
        if (usuario == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("{\"status\":\"error\",\"message\":\"Sesión no válida.\"}");
            return;
        }
        StringBuilder json = new StringBuilder("{\"status\":\"success\",\"pedidos\":[");
        String sql = "SELECT id_pedido, numero_pedido, estado_pedido, estado_pedido_id_estado_pedido FROM pedido WHERE usuario_id_usuario=? ORDER BY id_pedido DESC";
        try (Connection conn = conexion.getConn(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, usuario.getIdUsuario());
            try (ResultSet rs = ps.executeQuery()) {
                boolean first = true;
                while (rs.next()) {
                    if (!first) json.append(',');
                    first = false;
                    String estado = rs.getString("estado_pedido");
                    if (estado == null || estado.trim().isEmpty()) {
                        int id = rs.getInt("estado_pedido_id_estado_pedido");
                        estado = id == 3 ? "Entregado" : (id == 2 ? "En camino" : "Pendiente");
                    }
                    json.append("{\"idPedido\":").append(rs.getInt("id_pedido"))
                        .append(",\"estadoId\":").append(rs.getInt("estado_pedido_id_estado_pedido"))
                        .append(",\"estado\":\"").append(escape(estado)).append("\"}");
                }
            }
        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("{\"status\":\"error\",\"message\":\"No fue posible consultar los pedidos.\"}");
            return;
        }
        json.append("]}");
        response.getWriter().write(json.toString());
    }

    private String escape(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\r", " ").replace("\n", " ");
    }
}
