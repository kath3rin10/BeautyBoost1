package Servlet;

import Conexion.Conexion;
import Controlador.CiudadesDAO;
import Controlador.DireccionEnvioDAO;
import Controlador.PedidoDAO;
import Controlador.ProductoDAO;
import Controlador.FavoritosDAO;
import Modelo.DireccionEnvio;
import Modelo.Pedido;
import Modelo.Producto;
import Modelo.Usuario;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashSet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet(name = "PerfilServlet", urlPatterns = {"/PerfilServlet"})
public class PerfilServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession();
        Usuario usuarioLogueado = (Usuario) session.getAttribute("usuarioLogueado");

        if (usuarioLogueado == null) {
            response.sendRedirect(request.getContextPath() + "/Vista/Login.jsp");
            return;
        }

        cargarDatosPerfil(request, usuarioLogueado);

        // Redirigir a la vista del perfil
        request.getRequestDispatcher("/Vista/perfil.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession();
        Usuario usuarioLogueado = (Usuario) session.getAttribute("usuarioLogueado");

        if (usuarioLogueado == null) {
            response.sendRedirect(request.getContextPath() + "/Vista/Login.jsp");
            return;
        }

        String action = request.getParameter("action");

        if ("toggleFavorito".equals(action)) {
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            try {
                int productoId = Integer.parseInt(request.getParameter("productoId"));
                FavoritosDAO favoritosDAO = new FavoritosDAO();
                boolean favorito;
                if (favoritosDAO.existe(usuarioLogueado.getIdUsuario(), productoId)) {
                    favorito = false;
                    if (!favoritosDAO.eliminar(usuarioLogueado.getIdUsuario(), productoId)) {
                        throw new IllegalStateException("No se pudo eliminar el favorito");
                    }
                } else {
                    favorito = true;
                    if (!favoritosDAO.agregar(usuarioLogueado.getIdUsuario(), productoId)) {
                        throw new IllegalStateException("No se pudo guardar el favorito");
                    }
                }
                ArrayList<Producto> lista = favoritosDAO.obtenerPorUsuario(usuarioLogueado.getIdUsuario());
                Set<Integer> ids = new LinkedHashSet<>();
                for (Producto producto : lista) ids.add(producto.getIdProducto());
                session.setAttribute("favoritos", ids);
                response.getWriter().write("{\"ok\":true,\"favorito\":" + favorito + ",\"total\":" + lista.size() + "}");
            } catch (Exception e) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.getWriter().write("{\"ok\":false,\"message\":\"No fue posible actualizar el favorito\"}");
            }
            return;
        }

        if ("actualizarDatos".equals(action)) {
            try {
                String nombre = request.getParameter("nombre");
                String apellido = request.getParameter("apellido");
                String telefono = request.getParameter("telefono");
                String correo = request.getParameter("correo");
                if (nombre == null || nombre.trim().isEmpty() || apellido == null || apellido.trim().isEmpty()
                        || telefono == null || telefono.trim().isEmpty() || correo == null || correo.trim().isEmpty()) {
                    session.setAttribute("mensajeError", "Completa nombres, apellidos, teléfono y correo.");
                } else {
                    Controlador.UsuarioDAO dao = new Controlador.UsuarioDAO();
                    Usuario actualizado = dao.consultarUsuario(usuarioLogueado.getIdUsuario());
                    if (actualizado == null) throw new IllegalStateException("No se encontró el usuario.");
                    actualizado.setNombre(nombre.trim());
                    actualizado.setApellido(apellido.trim());
                    actualizado.setTelefono(telefono.trim());
                    actualizado.setCorreo(correo.trim());
                    String fechaNacimiento = request.getParameter("fechaNacimiento");
                    if (fechaNacimiento != null && !fechaNacimiento.trim().isEmpty()) {
                        try {
                            java.sql.Date fecha = java.sql.Date.valueOf(fechaNacimiento.trim());
                            if (fecha.after(new java.sql.Date(System.currentTimeMillis()))) {
                                throw new IllegalArgumentException("La fecha de nacimiento no puede ser futura.");
                            }
                            actualizado.setFechaNacimiento(fecha);
                        } catch (IllegalArgumentException ex) {
                            throw new IllegalArgumentException("La fecha de nacimiento no es válida.");
                        }
                    }
                    if (dao.actualizarDatosPerfil(actualizado)) {
                        actualizado.setClave(usuarioLogueado.getClave());
                        session.setAttribute("usuarioLogueado", actualizado);
                        session.setAttribute("mensajeExito", "Tus datos personales fueron actualizados correctamente.");
                    } else {
                        session.setAttribute("mensajeError", dao.getUltimoError());
                    }
                }
            } catch (Exception e) {
                session.setAttribute("mensajeError", "No fue posible actualizar tus datos: " + e.getMessage());
            }
            response.sendRedirect(request.getContextPath() + "/PerfilServlet");
            return;
        }

        if ("actualizarAutorizacion".equals(action)) {
            boolean autorizacionMarcada = "true".equalsIgnoreCase(request.getParameter("autorizacionDatos")) || "on".equalsIgnoreCase(request.getParameter("autorizacionDatos")) || "SI".equalsIgnoreCase(request.getParameter("autorizacionDatos"));
            String autorizacion = autorizacionMarcada ? "1" : "0";
            try {
                Controlador.UsuarioDAO usuarioDAO = new Controlador.UsuarioDAO();
                if (usuarioDAO.actualizarAutorizacionDatos(usuarioLogueado.getIdUsuario(), autorizacion)) {
                    usuarioLogueado.setAutorizacionDatos(autorizacion);
                    session.setAttribute("usuarioLogueado", usuarioLogueado);
                    session.setAttribute("mensajeExito", "Autorización de datos actualizada correctamente.");
                } else {
                    session.setAttribute("mensajeError", "No fue posible actualizar la autorización de datos.");
                }
            } catch (Exception e) {
                session.setAttribute("mensajeError", "No fue posible actualizar la autorización de datos.");
            }
            response.sendRedirect(request.getContextPath() + "/PerfilServlet");
            return;
        }


        if ("publicarResena".equals(action)) {
            String pedidoIdStr = request.getParameter("pedidoId");
            String productoIdStr = request.getParameter("productoId");
            String calificacionStr = request.getParameter("calificacion");
            String observacion = request.getParameter("observacion");

            try {
                int pedidoId = (pedidoIdStr == null || pedidoIdStr.trim().isEmpty()) ? 0 : Integer.parseInt(pedidoIdStr);
                int productoId = Integer.parseInt(productoIdStr);
                int calificacion = Integer.parseInt(calificacionStr);

                if (calificacion < 1 || calificacion > 5) {
                    session.setAttribute("mensajeError", "Selecciona una calificación entre 1 y 5 estrellas.");
                } else if (observacion == null || observacion.trim().length() < 3) {
                    session.setAttribute("mensajeError", "Escribe una opinión de al menos 3 caracteres.");
                } else if (observacion.trim().length() > 255) {
                    session.setAttribute("mensajeError", "La opinión no puede superar los 255 caracteres.");
                } else {
                    Conexion conexion = new Conexion();
                    try (Connection conn = conexion.getConn()) {
                        if (conn == null) {
                            throw new SQLException("No hay conexión con la base de datos.");
                        }

                        boolean puedeResenar = false;
                        if (pedidoId > 0) {
                            String validarCompra =
                                    "SELECT p.id_pedido FROM pedido p " +
                                    "INNER JOIN detalle_pedido dp ON dp.pedido_id_pedido = p.id_pedido " +
                                    "WHERE p.id_pedido = ? AND p.usuario_id_usuario = ? " +
                                    "AND dp.producto_id_producto = ? LIMIT 1";
                            try (PreparedStatement ps = conn.prepareStatement(validarCompra)) {
                                ps.setInt(1, pedidoId); ps.setInt(2, usuarioLogueado.getIdUsuario()); ps.setInt(3, productoId);
                                try (ResultSet rs = ps.executeQuery()) { puedeResenar = rs.next(); }
                            }
                        } else {
                            puedeResenar = usuarioLogueado.getIdUsuario() > 0;
                        }

                        if (!puedeResenar) {
                            session.setAttribute("mensajeError", "No fue posible validar el producto para la reseña.");
                        } else {
                            String revisarDuplicado =
                                    "SELECT id_resena FROM resena_usuario " +
                                    "WHERE usuario_id_usuario = ? AND producto_id_producto = ? LIMIT 1";
                            boolean yaExiste = false;
                            try (PreparedStatement ps = conn.prepareStatement(revisarDuplicado)) {
                                ps.setInt(1, usuarioLogueado.getIdUsuario());
                                ps.setInt(2, productoId);
                                try (ResultSet rs = ps.executeQuery()) {
                                    yaExiste = rs.next();
                                }
                            }

                            if (yaExiste) {
                                session.setAttribute("mensajeError",
                                        "Ya publicaste una reseña para este producto.");
                            } else {
                                String insertar =
                                        "INSERT INTO resena_usuario " +
                                        "(observacion, calificacion, fecha, usuario_id_usuario, producto_id_producto) " +
                                        "VALUES (?, ?, NOW(), ?, ?)";
                                try (PreparedStatement ps = conn.prepareStatement(insertar)) {
                                    ps.setString(1, observacion.trim());
                                    ps.setInt(2, calificacion);
                                    ps.setInt(3, usuarioLogueado.getIdUsuario());
                                    ps.setInt(4, productoId);
                                    ps.executeUpdate();
                                }
                                session.setAttribute("mensajeExito",
                                        "¡Reseña publicada! Gracias por compartir tu experiencia.");
                            }
                        }
                    }
                }
            } catch (NumberFormatException e) {
                session.setAttribute("mensajeError", "Los datos de la reseña no son válidos.");
            } catch (Exception e) {
                session.setAttribute("mensajeError", "No fue posible publicar la reseña. Inténtalo nuevamente.");
                System.out.println("Error al publicar reseña: " + e.getMessage());
            }

            boolean ajax = "true".equalsIgnoreCase(request.getParameter("ajax"))
                    || "XMLHttpRequest".equalsIgnoreCase(request.getHeader("X-Requested-With"));
            if (ajax) {
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");
                String okMsg = String.valueOf(session.getAttribute("mensajeExito"));
                String errMsg = String.valueOf(session.getAttribute("mensajeError"));
                boolean ok = session.getAttribute("mensajeExito") != null;
                session.removeAttribute("mensajeExito");
                session.removeAttribute("mensajeError");
                String msg = ok ? okMsg : errMsg;
                if (msg == null || "null".equals(msg)) msg = ok ? "Reseña publicada correctamente." : "No fue posible publicar la reseña.";
                msg = msg.replace("\\", "\\\\").replace("\"", "\\\"").replace("\r", " ").replace("\n", " ");
                response.getWriter().write("{\"status\":\"" + (ok ? "success" : "error") + "\",\"message\":\"" + msg + "\"}");
            } else {
                response.sendRedirect(request.getContextPath() + "/PerfilServlet");
            }
            return;
        }

        if ("eliminarDireccion".equals(action)) {
            try {
                int idDireccion = Integer.parseInt(request.getParameter("idDireccion"));
                DireccionEnvioDAO direccionDAO = new DireccionEnvioDAO();
                if (direccionDAO.eliminarDireccionUsuario(idDireccion, usuarioLogueado.getIdUsuario())) {
                    session.setAttribute("mensajeExito", "Dirección eliminada correctamente.");
                } else {
                    session.setAttribute("mensajeError", "No se pudo eliminar la dirección o no pertenece a tu cuenta.");
                }
            } catch (Exception e) {
                session.setAttribute("mensajeError", "No fue posible eliminar la dirección.");
            }
            response.sendRedirect(request.getContextPath() + "/PerfilServlet");
            return;
        }

        if ("agregarDireccion".equals(action)) {
            String direccionEnvioTexto = request.getParameter("direccion_envio");
            String idCiudadStr = request.getParameter("id_ciudad");

            if (direccionEnvioTexto != null && !direccionEnvioTexto.trim().isEmpty() && idCiudadStr != null) {
                try {
                    int idCiudad = Integer.parseInt(idCiudadStr);
                    
                    DireccionEnvio nuevaDir = new DireccionEnvio();
                    nuevaDir.setDireccionEnvio(direccionEnvioTexto);
                    nuevaDir.setUsuarioIdUsuario(usuarioLogueado.getIdUsuario());
                    nuevaDir.setCiudadesIdCiudades(idCiudad);

                    DireccionEnvioDAO direccionDAO = new DireccionEnvioDAO();
                    boolean guardado = direccionDAO.insertarDireccion(nuevaDir);
                    
                    if (guardado) {
                        session.setAttribute("mensajeExito", "¡Dirección guardada exitosamente!");
                    } else {
                        session.setAttribute("mensajeError", "No se pudo guardar la dirección en la base de datos.");
                    }
                } catch (NumberFormatException e) {
                    session.setAttribute("mensajeError", "Ciudad seleccionada inválida.");
                }
            } else {
                session.setAttribute("mensajeError", "Por favor completa todos los campos de la dirección.");
            }
            response.sendRedirect(request.getContextPath() + "/PerfilServlet");
            return;
        } 
        else if ("solicitarDatosSensibles".equals(action)) {
            String motivo = request.getParameter("motivo");

            if (motivo != null && !motivo.trim().isEmpty()) {
                // Capturar fecha y hora exacta del sistema
                String fechaHora = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());

                String destinatario = "store.beautyboost@gmail.com";
                String asunto = "Nueva Solicitud de Datos Sensibles - " + usuarioLogueado.getNombre() + " " + usuarioLogueado.getApellido();

                String contenidoMensaje = "Se ha recibido una solicitud formal de modificación de datos sensibles:\n\n" +
                                         "• Nombre del usuario: " + usuarioLogueado.getNombre() + " " + usuarioLogueado.getApellido() + "\n" +
                                         "• Correo electrónico: " + usuarioLogueado.getCorreo() + "\n" +
                                         "• Número de Identificación: " + usuarioLogueado.getNumeroIdentificacion() + "\n" +
                                         "• Teléfono móvil: " + usuarioLogueado.getTelefono() + "\n" +
                                         "• Fecha y Hora de la solicitud: " + fechaHora + "\n\n" +
                                         "Motivo indicado por el usuario:\n" + motivo;

                // CONFIGURACIÓN DE ENVÍO REAL POR GMAIL (Puerto 587 con STARTTLS optimizado)
                final String remitente = "store.beautyboost@gmail.com";
                final String password = "lcqmibyszecmhlsn"; 

                java.util.Properties props = new java.util.Properties();
                props.put("mail.smtp.auth", "true");
                props.put("mail.smtp.host", "smtp.gmail.com");
                props.put("mail.smtp.port", "587");
                props.put("mail.smtp.starttls.enable", "true");
                props.put("mail.smtp.starttls.required", "true");
                props.put("mail.smtp.ssl.trust", "smtp.gmail.com");

                jakarta.mail.Session mailSession = jakarta.mail.Session.getInstance(props, new jakarta.mail.Authenticator() {
                    @Override
                    protected jakarta.mail.PasswordAuthentication getPasswordAuthentication() {
                        return new jakarta.mail.PasswordAuthentication(remitente, password);
                    }
                });

                try {
                    // 1. Enviar correo al Administrador (Beauty Boost)
                    jakarta.mail.Message message = new jakarta.mail.internet.MimeMessage(mailSession);
                    message.setFrom(new jakarta.mail.internet.InternetAddress(remitente));
                    message.setRecipients(jakarta.mail.Message.RecipientType.TO, jakarta.mail.internet.InternetAddress.parse(destinatario));
                    message.setSubject(asunto);
                    message.setText(contenidoMensaje);

                    jakarta.mail.Transport.send(message);

                    // 2. Enviar correo automático con diseño lindo al Usuario indicando los datos a modificar
                    try {
                        String correoUsuario = usuarioLogueado.getCorreo() != null ? usuarioLogueado.getCorreo().trim() : "";
                        if (!correoUsuario.isEmpty()) {
                            jakarta.mail.Message messageUsuario = new jakarta.mail.internet.MimeMessage(mailSession);
                            messageUsuario.setFrom(new jakarta.mail.internet.InternetAddress(remitente));
                            messageUsuario.setRecipients(jakarta.mail.Message.RecipientType.TO, jakarta.mail.internet.InternetAddress.parse(correoUsuario));
                            messageUsuario.setSubject("Solicitud de Modificación de Datos Sensibles - Beauty Boost");

                            String contenidoHtmlUsuario = 
                                "<div style='font-family: Arial, sans-serif; background-color: #faf5f3; padding: 30px; color: #333;'>" +
                                    "<div style='max-width: 600px; margin: 0 auto; background: #ffffff; border-radius: 15px; padding: 30px; box-shadow: 0 4px 15px rgba(0,0,0,0.05);'>" +
                                        "<h1 style='color: #2b2b2b; text-align: center; font-family: serif; letter-spacing: 2px;'>BEAUTY BOOST</h1>" +
                                        "<h2 style='color: #444;'>¡Hola, " + usuarioLogueado.getNombre() + "!</h2>" +
                                        "<p style='font-size: 14px; color: #666;'>Hemos recibido tu solicitud formal para la modificación de tus datos sensibles.</p>" +
                                        "<hr style='border: none; border-top: 1px solid #eaeaea; margin: 20px 0;'>" +
                                        "<div style='background-color: #fdf8f6; padding: 20px; border-radius: 10px; border: 1px solid #e8d5d0;'>" +
                                            "<h3 style='color: #5a3e36; margin-top: 0; font-family: serif;'>📋 Opciones de Modificación</h3>" +
                                            "<p style='font-size: 14px; line-height: 1.6; color: #555;'>" +
                                                "Recuerda que los datos que puedes solicitar cambiar son:<br>" +
                                                "• <b>Tipo de Documento</b><br>" +
                                                "• <b>Número de Documento</b><br>" +
                                                "• <b>Fecha de Nacimiento</b><br><br>" +
                                                "Puedes responder directamente a este correo indicando cuál de estos datos deseas modificar y el valor nuevo. " +
                                                "<b>Próximamente nos pondremos en contacto contigo</b> para confirmarte el proceso y realizar el cambio.<br><br>" +
                                                "Con mucho cariño,<br>" +
                                                "<b>El equipo de Beauty Boost</b>" +
                                            "</p>" +
                                        "</div>" +
                                    "</div>" +
                                "</div>";

                            messageUsuario.setContent(contenidoHtmlUsuario, "text/html; charset=utf-8");
                            jakarta.mail.Transport.send(messageUsuario);
                        }
                    } catch (Exception userMailEx) {
                        System.out.println("❌ ERROR al enviar correo al usuario:");
                        userMailEx.printStackTrace();
                    }

                    session.setAttribute("mensajeExito", "¡Tu solicitud ha sido enviada con éxito y te hemos enviado un correo de confirmación!");
                } catch (jakarta.mail.MessagingException e) {
                    e.printStackTrace();
                    session.setAttribute("mensajeError", "Error al enviar el correo: " + e.getMessage());
                }

            } else {
                session.setAttribute("mensajeError", "El motivo no puede estar vacío.");
            }
            response.sendRedirect(request.getContextPath() + "/PerfilServlet");
            return;
        }

        doGet(request, response);
    }

    private void cargarDatosPerfil(HttpServletRequest request, Usuario usuario) {
        PedidoDAO pedidoDAO = new PedidoDAO();
        CiudadesDAO ciudadesDAO = new CiudadesDAO();
        DireccionEnvioDAO direccionDAO = new DireccionEnvioDAO();

        // 1. Cargar Pedidos (en formato Mapa para el JSP), Ciudades y Direcciones
        List<Map<String, Object>> listaPedidosObj = pedidoDAO.listarPedidosMapaPorUsuario(usuario.getIdUsuario());
        List<Map<String, Object>> listaCiudades = ciudadesDAO.listarCiudades();
        List<Map<String, Object>> listaDirecciones = direccionDAO.listarDireccionesPorUsuario(usuario.getIdUsuario());

        request.setAttribute("listaPedidos", listaPedidosObj);
        request.setAttribute("listaCiudades", listaCiudades);
        request.setAttribute("listaDirecciones", listaDirecciones);
        request.setAttribute("totalPedidos", listaPedidosObj.size());

        // Reseñas reales del usuario.
        List<Map<String, Object>> listaResenas = new ArrayList<>();
        try (Connection conn = new Conexion().getConn()) {
            if (conn != null) {
                String sqlResenas = "SELECT r.id_resena, r.observacion, r.calificacion, r.fecha, "
                        + "r.producto_id_producto, p.nombre_prod, p.imagen_url "
                        + "FROM resena_usuario r "
                        + "LEFT JOIN producto p ON p.id_producto = r.producto_id_producto "
                        + "WHERE r.usuario_id_usuario = ? ORDER BY r.fecha DESC";
                try (PreparedStatement ps = conn.prepareStatement(sqlResenas)) {
                    ps.setInt(1, usuario.getIdUsuario());
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            Map<String, Object> r = new HashMap<>();
                            r.put("id", rs.getInt("id_resena"));
                            r.put("observacion", rs.getString("observacion"));
                            r.put("calificacion", rs.getInt("calificacion"));
                            r.put("fecha", rs.getTimestamp("fecha"));
                            r.put("productoId", rs.getInt("producto_id_producto"));
                            r.put("productoNombre", rs.getString("nombre_prod"));
                            r.put("productoImagen", rs.getString("imagen_url"));
                            listaResenas.add(r);
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("No se pudieron cargar las reseñas: " + e.getMessage());
        }
        request.setAttribute("listaResenas", listaResenas);
        request.setAttribute("totalResenas", listaResenas.size());

        FavoritosDAO favoritosDAO = new FavoritosDAO();
        ArrayList<Producto> listaFavoritos = favoritosDAO.obtenerPorUsuario(usuario.getIdUsuario());
        Set<Integer> favoritosIds = new LinkedHashSet<>();
        for (Producto producto : listaFavoritos) {
            favoritosIds.add(producto.getIdProducto());
            String imagen = producto.getImagenUrl();
            if (imagen == null || imagen.trim().isEmpty()) {
                producto.setImagen(resolverImagenFavorito(producto.getNombreProd()));
            }
        }
        request.getSession().setAttribute("favoritos", favoritosIds);
        request.setAttribute("totalFavoritos", listaFavoritos.size());
        request.setAttribute("favoritosIds", favoritosIds);
        request.setAttribute("listaFavoritos", listaFavoritos);
        request.setAttribute("favoritesList", listaFavoritos);

        // --- 2. CARGAR DATOS DE INFORMACIÓN PERSONAL (Fecha, Tipo Doc, Rol) ---
        
        // Formatear Fecha de Nacimiento
        if (usuario.getFechaNacimiento() != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
            request.setAttribute("fechaNacimiento", sdf.format(usuario.getFechaNacimiento()));
        }

        List<Map<String, Object>> listaTiposDoc = new ArrayList<>();
        String tipoDocNombre = "Desconocido";
        String tipoUsuarioNombre = "CLIENTE";
        
        Conexion conect = new Conexion();
        try (Connection conn = conect.getConn()) {
            if (conn != null) {
                // Consultar todos los Tipos de Documento para llenar el select
                try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM tipo_documento");
                     ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Map<String, Object> td = new HashMap<>();
                        int id = rs.getInt(1); 
                        String desc = rs.getString(2); 
                        td.put("id", id);
                        td.put("descripcion", desc);
                        listaTiposDoc.add(td);
                        
                        // Validar si es el documento actual del usuario
                        if (usuario.getTipoDocumentoIdTipoDocumento() == id) {
                            tipoDocNombre = desc;
                        }
                    }
                } catch(Exception e) { System.out.println("Error consultando tipos de documento: " + e.getMessage()); }

                // Consultar el Tipo de Usuario (Rol)
                try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM tipo_usuario WHERE id_tipo_usuario = ?")) {
                    ps.setInt(1, usuario.getTipoUsuarioIdTipoUsuario());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            tipoUsuarioNombre = rs.getString(2); 
                        }
                    }
                } catch(Exception e) { System.out.println("Error consultando tipo de usuario: " + e.getMessage()); }
            }
        } catch (Exception e) {
            System.out.println("Error de conexión al cargar datos adicionales: " + e.getMessage());
        }

        // Datos por defecto por si las consultas fallan o las tablas están vacías
        if (listaTiposDoc.isEmpty()) {
            Map<String, Object> cc = new HashMap<>(); cc.put("id", 1); cc.put("descripcion", "Cédula de Ciudadanía");
            Map<String, Object> ti = new HashMap<>(); ti.put("id", 2); ti.put("descripcion", "Tarjeta de Identidad");
            Map<String, Object> ce = new HashMap<>(); ce.put("id", 3); ce.put("descripcion", "Cédula de Extranjería");
            listaTiposDoc.add(cc); listaTiposDoc.add(ti); listaTiposDoc.add(ce);
            
            if (usuario.getTipoDocumentoIdTipoDocumento() == 1) tipoDocNombre = "Cédula de Ciudadanía";
            else if (usuario.getTipoDocumentoIdTipoDocumento() == 2) tipoDocNombre = "Tarjeta de Identidad";
            else if (usuario.getTipoDocumentoIdTipoDocumento() == 3) tipoDocNombre = "Cédula de Extranjería";
        }

        request.setAttribute("listaTiposDoc", listaTiposDoc);
        request.setAttribute("tipoDocNombre", tipoDocNombre);
        request.setAttribute("tipoUsuarioNombre", tipoUsuarioNombre.toUpperCase());
        String autorizacionDatos = usuario.getAutorizacionDatos();
        if (autorizacionDatos == null || autorizacionDatos.trim().isEmpty()) autorizacionDatos = "0";
        request.setAttribute("autorizacionDatos", autorizacionDatos);
    }

    private String resolverImagenFavorito(String nombre) {
        if (nombre == null) return "product-placeholder.svg";
        String n = nombre.trim();
        String[][] mapa = {
            {"Base Matte Pro", "BaseMattePro.png"},
            {"Base Fluida HD", "Base_Fluida_HD.png"},
            {"Labial Matte Chic", "Labial Matte Chic.png"},
            {"Labial Nude Soft", "Labial Nude Soft.png"},
            {"Lip Gloss Crystal", "Lip Gloss Crystal.png"},
            {"Máscara Mega Volume", "Mascara Mega Volume.png"},
            {"Mascara Mega Volume", "Mascara Mega Volume.png"},
            {"Máscara Waterproof Pro", "Mascara Waterproof Pro.png"},
            {"Mascara Waterproof Pro", "Mascara Waterproof Pro.png"},
            {"Paleta de Sombras Nude", "paleta de sombras Nude.png"},
            {"Iluminador Golden Glow", "iluminador golden glow.png"},
            {"Polvo Compacto Matte", "polvo compacto matte.png"},
            {"Spray Fijador Pro", "Spray Fijador Pro.png"},
            {"Lápiz para Cejas Brow Define", "Lapiz para Cejas Brow Define.png"},
            {"Brow Pencil Define", "Brow Pencil Define.png"},
            {"base hidratante", "base hidratante.png"},
            {"base natural", "base natural.png"},
            {"bronzer bronze sun", "bronzer bronze sun.png"},
            {"bronzer sun kiss", "bronzer sun kiss.png"},
            {"contorno stick pro", "contorno stick pro.png"},
            {"corrector bright touch", "corrector bright touch.png"},
            {"corrector full cover", "corrector full cover.png"},
            {"corrector perfect skin", "corrector perfect skin.png"},
            {"gel fijador de cejas", "gel fijador de cejas.png"},
            {"iluminador rose light", "iluminador rose light.png"},
            {"iluminador shine gold", "iluminador shine gold.png"},
            {"Labial Red Passion", "Labial Red Passion.png"},
            {"Labial Velvet", "Labial Velvet.png"},
            {"Labial Nude", "Labial_Nude.png"},
            {"Lip Gloss Shine", "Lip Gloss Shine.png"},
            {"Lip Tint Natural", "Lip Tint Natural.png"},
            {"Mascara Volume Max", "Mascara_Volumen_Max.png"},
            {"Máscara Volume Max", "Mascara_Volumen_Max.png"},
            {"Paleta de Sombras Escarchada", "paleta de sombras escarchada.png"},
            {"Pestañas Postizas Glam", "Pestanas Postizas Glam.png"},
            {"Polvo Suelto Soft Matte", "polvo suelto soft matte.png"},
            {"Primer", "primer.png"},
            {"Primer Hidratante", "primerhidratante.png"},
            {"Primer Matte", "primermatte.png"},
            {"Rubor", "rubor.png"},
            {"Rubor Coral", "ruborcoral.png"},
            {"Rubor Rosa", "ruborrosa.png"},
            {"Sombras Color", "sombras color.png"},
            {"Sombras Nude", "sombras nude.png"},
            {"Sombras", "sombras.png"},
            {"Spray Fix Makeup", "Spray Fix Makeup.png"}
        };
        for (String[] par : mapa) {
            if (par[0].equalsIgnoreCase(n)) return par[1];
        }
        return "product-placeholder.svg";
    }
}