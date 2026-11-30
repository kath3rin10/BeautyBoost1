package Servlet;

import Controlador.CategoriaDAO;
import Modelo.Categoria;
import Modelo.Usuario;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet(name = "CategoriaServlet", urlPatterns = {"/CategoriaServlet"})
public class CategoriaServlet extends HttpServlet {
    private final CategoriaDAO categoriaDAO = new CategoriaDAO();

    private boolean esAdministrador(HttpSession session) {
        Usuario u = session == null ? null : (Usuario) session.getAttribute("usuarioLogueado");
        return u != null && u.getRolesIdRol() == 1;
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession(false);
        if (!esAdministrador(session)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Acceso administrativo requerido.");
            return;
        }
        String action = request.getParameter("action");
        boolean ok = false;
        String mensaje = "Operación no reconocida.";
        try {
            if ("crear".equals(action)) {
                String nombre = limpiar(request.getParameter("nombreCategoria"));
                if (nombre.isEmpty()) throw new IllegalArgumentException("El nombre de la categoría es obligatorio.");
                Categoria c = new Categoria(); c.setNombreCategoria(nombre);
                ok = categoriaDAO.insertarCategoria(c);
                mensaje = ok ? "Categoría creada correctamente." : "No se pudo crear la categoría. Verifica que no exista una igual.";
            } else if ("editar".equals(action)) {
                int id = Integer.parseInt(request.getParameter("idCategoria"));
                String nombre = limpiar(request.getParameter("nombreCategoria"));
                if (nombre.isEmpty()) throw new IllegalArgumentException("El nombre de la categoría es obligatorio.");
                Categoria c = new Categoria(); c.setIdCategoria(id); c.setNombreCategoria(nombre);
                ok = categoriaDAO.actualizarCategoria(c);
                mensaje = ok ? "Categoría actualizada correctamente." : "No se pudo actualizar la categoría.";
            } else if ("eliminar".equals(action)) {
                int id = Integer.parseInt(request.getParameter("idCategoria"));
                ok = categoriaDAO.eliminarCategoria(id);
                mensaje = ok ? "Categoría eliminada correctamente." : "No se puede eliminar la categoría porque tiene productos o subcategorías relacionadas.";
            }
        } catch (Exception e) {
            mensaje = "No se pudo completar la operación: " + e.getMessage();
        }
        if (session != null) session.setAttribute(ok ? "mensajeExito" : "mensajeError", mensaje);
        response.sendRedirect(request.getContextPath() + "/AdminProductoServlet#categorias");
    }

    private String limpiar(String s) { return s == null ? "" : s.trim().replaceAll("\\s+", " "); }
}
