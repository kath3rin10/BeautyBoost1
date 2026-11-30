package Servlet;

import Conexion.Conexion;
import Controlador.UsuarioDAO;
import Modelo.Usuario;
import java.io.IOException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet(name = "AdminUsuariosServlet", urlPatterns = {"/AdminUsuariosServlet", "/AdminUsuarioServlet"})
public class AdminUsuariosServlet extends HttpServlet {

    private boolean esAdministrador(HttpSession session) {
        Usuario usuario = (Usuario) session.getAttribute("usuarioLogueado");
        return usuario != null && usuario.getRolesIdRol() == 1;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession(false);
        if (session == null || !esAdministrador(session)) {
            response.sendRedirect(request.getContextPath() + "/Vista/Login.jsp");
            return;
        }

        UsuarioDAO dao = new UsuarioDAO();
        if ("ver".equals(request.getParameter("action"))) {
            try { int id=Integer.parseInt(request.getParameter("idUsuario")); Usuario detalle=dao.consultarUsuario(id); if(detalle==null){response.sendError(404,"Usuario no encontrado");return;} request.setAttribute("usuarioDetalle",detalle); request.getRequestDispatcher("/Vista/admin_usuario_perfil.jsp").forward(request,response); return; } catch(NumberFormatException e){response.sendError(400,"ID inválido");return;}
        }
        List<Usuario> usuarios = dao.listarTodos();
        request.setAttribute("listaUsuarios", usuarios);
        request.getRequestDispatcher("/Vista/adminUsuarios.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession(false);
        if (session == null || !esAdministrador(session)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Acceso administrativo requerido.");
            return;
        }

        String action = request.getParameter("action");
        UsuarioDAO dao = new UsuarioDAO();
        boolean ok = false;
        String mensaje;

        try {
            if ("actualizarUsuarioCompleto".equals(action)) {
                int id=Integer.parseInt(request.getParameter("idUsuario")); int rol=Integer.parseInt(request.getParameter("rolesIdRol"));
                if(rol!=1&&rol!=2) throw new IllegalArgumentException("Rol no válido.");
                Usuario u=dao.consultarUsuario(id); if(u==null) throw new IllegalArgumentException("Usuario no encontrado.");
                u.setNombre(limpiar(request.getParameter("nombre"))); u.setApellido(limpiar(request.getParameter("apellido"))); u.setNumeroIdentificacion(limpiar(request.getParameter("numeroIdentificacion"))); u.setTelefono(limpiar(request.getParameter("telefono"))); u.setCorreo(limpiar(request.getParameter("correo")));
                String fecha=request.getParameter("fechaNacimiento"); if(fecha!=null&&!fecha.isBlank()) u.setFechaNacimiento(java.sql.Timestamp.valueOf(fecha+" 00:00:00"));
                u.setTipoDocumentoIdTipoDocumento(Integer.parseInt(request.getParameter("tipoDocumento"))); u.setTipoUsuarioIdTipoUsuario(Integer.parseInt(request.getParameter("tipoUsuario"))); u.setRolesIdRol(rol); u.setEstadoUsuario("Inactivo".equalsIgnoreCase(request.getParameter("estadoUsuario"))?"Inactivo":"Activo");
                u.setAutorizacionDatos("SI".equalsIgnoreCase(request.getParameter("autorizacionDatos")) || "true".equalsIgnoreCase(request.getParameter("autorizacionDatos")) ? "1" : "0");
                ok=dao.actualizarUsuarioCompleto(u); mensaje=ok?"Datos del usuario actualizados correctamente.":"No se pudo actualizar el usuario.";
            } else if ("actualizarRol".equals(action)) {
                int id = Integer.parseInt(request.getParameter("idUsuario"));
                int rol = Integer.parseInt(request.getParameter("rolesIdRol"));
                if (rol != 1 && rol != 2) throw new IllegalArgumentException("Rol no válido.");
                ok = dao.actualizarRol(id, rol);
                mensaje = ok ? "Rol actualizado correctamente." : "No se pudo actualizar el rol.";

            } else if ("actualizarUsuario".equals(action)) {
                int id = Integer.parseInt(request.getParameter("idUsuario"));
                int rol = Integer.parseInt(request.getParameter("rolesIdRol"));
                String estado = request.getParameter("estadoUsuario");
                ok = dao.actualizarRolYEstado(id, rol, estado);
                mensaje = ok ? "Usuario actualizado correctamente." : "No se pudo actualizar el usuario.";

            } else if ("eliminar".equals(action)) {
                int id = Integer.parseInt(request.getParameter("idUsuario"));
                Usuario actual = (Usuario) session.getAttribute("usuarioLogueado");
                if (actual.getIdUsuario() == id) {
                    ok = false;
                    mensaje = "No puedes eliminar la cuenta administrativa con la que estás conectado.";
                } else {
                    ok = dao.eliminarUsuario(id);
                    mensaje = ok ? "Usuario eliminado correctamente." : "No se pudo eliminar el usuario.";
                }

            } else if ("crear".equals(action)) {
                String nombre = limpiar(request.getParameter("nombre"));
                String apellido = limpiar(request.getParameter("apellido"));
                String correo = limpiar(request.getParameter("correo"));
                String telefono = limpiar(request.getParameter("telefono"));
                String identificacion = limpiar(request.getParameter("identificacion"));
                String clave = request.getParameter("clave");
                String fechaNacimientoStr = limpiar(request.getParameter("fechaNacimiento"));
                int rol = Integer.parseInt(request.getParameter("rolesIdRol"));
                if (rol != 1 && rol != 2) throw new IllegalArgumentException("Rol no válido.");
                if (nombre.isEmpty() || apellido.isEmpty() || correo.isEmpty() || clave == null || clave.trim().isEmpty() || fechaNacimientoStr.isEmpty()) {
                    throw new IllegalArgumentException("Nombre, apellido, correo, fecha de nacimiento y contraseña son obligatorios.");
                }

                // Colombia: el celular nacional se maneja con 10 dígitos y los móviles
                // comienzan por 3. El formulario administrativo usa teléfono celular.
                if (!telefono.matches("3\\d{9}")) {
                    throw new IllegalArgumentException("El teléfono celular debe tener exactamente 10 dígitos y comenzar por 3.");
                }
                // Para cédula/NUIP aceptamos los números históricos de hasta 8 dígitos
                // y los NUIP actuales de 10 dígitos; siempre únicamente números.
                if (!identificacion.matches("\\d{6,10}")) {
                    throw new IllegalArgumentException("El documento debe contener entre 6 y 10 dígitos numéricos.");
                }

                java.time.LocalDate fechaNacimiento = java.time.LocalDate.parse(fechaNacimientoStr);
                if (fechaNacimiento.isAfter(java.time.LocalDate.now())) {
                    throw new IllegalArgumentException("La fecha de nacimiento no puede ser futura.");
                }

                Usuario nuevo = new Usuario();
                nuevo.setNombre(nombre);
                nuevo.setApellido(apellido);
                nuevo.setCorreo(correo);
                nuevo.setTelefono(telefono);
                nuevo.setNumeroIdentificacion(identificacion.isEmpty() ? correo : identificacion);
                nuevo.setClave(clave.trim());
                nuevo.setAutorizacionDatos("1");
                nuevo.setTipoDocumentoIdTipoDocumento(1);
                nuevo.setTipoUsuarioIdTipoUsuario(rol == 1 ? 1 : 4);
                nuevo.setFechaNacimiento(Timestamp.valueOf(fechaNacimiento.atStartOfDay()));
                Date vencimiento = Date.from(LocalDate.now().plusYears(2).atStartOfDay(ZoneId.systemDefault()).toInstant());
                nuevo.setFechaVencimientoClave(vencimiento);
                ok = dao.crearUsuarioDesdeAdmin(nuevo, rol);
                mensaje = ok ? "Usuario creado correctamente." : "No se pudo crear el usuario. Verifica que el correo o identificación no estén repetidos.";
            } else {
                mensaje = "Acción no reconocida.";
            }
        } catch (Exception e) {
            mensaje = "No se pudo completar la operación: " + e.getMessage();
        }

        session.setAttribute(ok ? "mensajeExito" : "mensajeError", mensaje);
        response.sendRedirect(request.getContextPath() + "/AdminUsuariosServlet");
    }

    private String limpiar(String valor) { return valor == null ? "" : valor.trim(); }
}
