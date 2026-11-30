package Servlet;

import Controlador.FavoritosDAO;
import Controlador.UsuarioDAO;
import Modelo.Producto;
import Modelo.Usuario;
import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.Set;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet(name = "LoginServlet", urlPatterns = {"/LoginServlet"})
public class LoginServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        String action = request.getParameter("action");

        if ("logout".equalsIgnoreCase(action)) {
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            response.sendRedirect(request.getContextPath() + "/LoginServlet");
            return;
        }

        request.getRequestDispatcher("/Vista/Login.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");

        String correo = request.getParameter("txtCorreo");
        String password = request.getParameter("txtPassword");

        if (correo == null || correo.trim().isEmpty() || password == null || password.isEmpty()) {
            mostrarError(request, response, "Por favor complete todos los campos de acceso.");
            return;
        }

        try {
            Usuario usuarioValido = new UsuarioDAO().validarLogin(correo.trim(), password);

            if (usuarioValido == null) {
                mostrarError(request, response, "Correo o contraseña incorrectos, o la cuenta está inactiva.");
                return;
            }

            HttpSession session = request.getSession(true);
            session.setAttribute("usuarioLogueado", usuarioValido);
            session.setAttribute("usuario", usuarioValido.getNombre());

            try {
                Set<Integer> favoritosIds = new LinkedHashSet<>();
                for (Producto producto : new FavoritosDAO().obtenerPorUsuario(usuarioValido.getIdUsuario())) {
                    favoritosIds.add(producto.getIdProducto());
                }
                session.setAttribute("favoritos", favoritosIds);
            } catch (RuntimeException e) {
                // Los favoritos no deben impedir un login correcto.
                session.setAttribute("favoritos", new LinkedHashSet<Integer>());
                System.err.println("Login BeautyBoost: no se pudieron cargar favoritos: " + e.getMessage());
            }

            boolean esAdmin = "admin.beautyboost@mail.com".equalsIgnoreCase(usuarioValido.getCorreo())
                    || usuarioValido.getRolesIdRol() == 1
                    || usuarioValido.getTipoUsuarioIdTipoUsuario() == 1;

            if (esAdmin) {
                response.sendRedirect(request.getContextPath() + "/AdminDashboardServlet");
            } else {
                response.sendRedirect(request.getContextPath() + "/ProductoServlet");
            }
        } catch (RuntimeException e) {
            System.err.println("LoginServlet: error no controlado: " + e.getMessage());
            mostrarError(request, response,
                    "No fue posible procesar el inicio de sesión. Verifique que MySQL esté encendido y vuelva a intentarlo.");
        }
    }

    private void mostrarError(HttpServletRequest request, HttpServletResponse response, String mensaje)
            throws ServletException, IOException {
        request.setAttribute("error", mensaje);
        request.getRequestDispatcher("/Vista/Login.jsp").forward(request, response);
    }
}
