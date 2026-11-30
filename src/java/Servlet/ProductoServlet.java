package Servlet;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.SQLException;
import Configuracion.CloudinaryConfig;
import Controlador.ProductoDAO;
import Controlador.DireccionEnvioDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import Modelo.Usuario;

@WebServlet(name = "ProductoServlet", urlPatterns = {"/ProductoServlet"})
public class ProductoServlet extends HttpServlet {

    private final String jdbcURL = "jdbc:mysql://localhost:3308/script_beauty_boost?useSSL=false&allowPublicKeyRetrieval=true&useUnicode=true&characterEncoding=UTF-8&serverTimezone=America/Bogota";
    private final String jdbcUsername = "root";
    private final String jdbcPassword = ""; // Coloca aquí la contraseña de MySQL si usas una

    private Connection getConnection() throws Exception {
        Class.forName("com.mysql.cj.jdbc.Driver");
        SQLException ultimo = null;
        String[] urls = new String[]{
            jdbcURL,
            "jdbc:mysql://localhost:3306/script_beauty_boost?useSSL=false&allowPublicKeyRetrieval=true&useUnicode=true&characterEncoding=UTF-8&serverTimezone=America/Bogota"
        };
        for (String url : urls) {
            try {
                return DriverManager.getConnection(url, jdbcUsername, jdbcPassword);
            } catch (SQLException e) {
                ultimo = e;
            }
        }
        throw ultimo == null ? new SQLException("No fue posible conectar con MySQL.") : ultimo;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        request.setCharacterEncoding("UTF-8");
        String action = request.getParameter("action");
        
        if ("resenasProducto".equals(action)) {
            cargarResenasProducto(request, response);
            return;
        }

        if ("productoInfo".equals(action)) {
            cargarInfoProducto(request, response);
            return;
        }

        if ("validarStock".equals(action)) {
            validarStock(request, response);
            return;
        }

        if ("carrito".equals(action)) {
            request.getRequestDispatcher("/Vista/pantalla_Producto_Carrito.jsp").forward(request, response);
        } else if ("checkout".equals(action)) {
            HttpSession session = request.getSession(false);
            boolean usuarioLogueado = (session != null && session.getAttribute("usuarioLogueado") != null);

            if (!usuarioLogueado) {
                response.sendRedirect(request.getContextPath() + "/LoginServlet");
                return;
            }

            // Cargar ÚNICAMENTE las direcciones que pertenecen al usuario autenticado.
            // Nunca se debe mostrar una dirección fija o de otro cliente.
            java.util.List<java.util.Map<String, Object>> direccionesCheckout =
                    new DireccionEnvioDAO().listarDireccionesPorUsuario(((Usuario) session.getAttribute("usuarioLogueado")).getIdUsuario());
            request.setAttribute("direccionesCheckout", direccionesCheckout);

            // El navegador guarda el carrito en localStorage, por lo que el servlet
            // no puede leerlo directamente. Cuando el cliente intenta continuar
            // sin productos, el JS vuelve aquí con carritoVacio=true y el mensaje
            // se renderiza desde el servidor, no mediante un alert del navegador.
            if ("true".equalsIgnoreCase(request.getParameter("carritoVacio"))) {
                request.setAttribute("mensajeCarritoServidor", "Tu carrito está vacío.");
                request.setAttribute("detalleCarritoServidor", "Agrega al menos un producto antes de continuar al pago.");
            }

            request.getRequestDispatcher("/Vista/pantalla_Checkout.jsp").forward(request, response);
        } else {
            Integer categoria = parseCategoria(request.getParameter("categoria"));
            if (categoria == null) categoria = parseCategoria(request.getParameter("id_categoria"));

            String busqueda = firstNonBlank(
                    request.getParameter("busqueda"),
                    request.getParameter("buscar"),
                    request.getParameter("q")
            );

            // IMPORTANTE: siempre cargamos el catálogo COMPLETO desde MySQL.
            // Los filtros de la interfaz se aplican sobre esta lista y nunca se
            // guarda un subconjunto en sesión. Así, "Todo" puede restaurar todos
            // los productos sin perder los que se mostraron inicialmente.
            ProductoDAO dao = new ProductoDAO();
            java.util.List<Modelo.Producto> productos = dao.listarProductosActivos();

            request.setAttribute("productosCatalogo", productos);
            request.setAttribute("categoriaSeleccionada", categoria == null ? "todo" : categoria.toString());
            request.setAttribute("busquedaInicial", busqueda == null ? "" : busqueda);
            request.getRequestDispatcher("/Vista/Producto.jsp").forward(request, response);
        }
    }

    private void cargarResenasProducto(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        try {
            int productoId = Integer.parseInt(request.getParameter("productoId"));
            String sql = "SELECT r.calificacion, r.observacion, r.fecha, u.nombre, u.apellido " +
                         "FROM resena_usuario r INNER JOIN usuario u ON u.id_usuario=r.usuario_id_usuario " +
                         "WHERE r.producto_id_producto=? AND UPPER(COALESCE(r.estado,'ACTIVO'))='ACTIVO' ORDER BY r.fecha DESC";
            String avgSql = "SELECT COALESCE(AVG(calificacion),0), COUNT(*) FROM resena_usuario WHERE producto_id_producto=? AND UPPER(COALESCE(estado,'ACTIVO'))='ACTIVO'";
            StringBuilder json = new StringBuilder("{\"status\":\"success\",\"average\":0,\"count\":0,\"reviews\":[");
            try (Connection conn=getConnection(); PreparedStatement avg=conn.prepareStatement(avgSql); PreparedStatement ps=conn.prepareStatement(sql)) {
                avg.setInt(1, productoId);
                try(ResultSet ar=avg.executeQuery()){ if(ar.next()){ json=new StringBuilder("{\"status\":\"success\",\"average\":"+String.format(java.util.Locale.US,"%.2f",ar.getDouble(1))+",\"count\":"+ar.getInt(2)+",\"reviews\":["); }}
                ps.setInt(1, productoId);
                try(ResultSet rs=ps.executeQuery()){ boolean first=true; while(rs.next()){ if(!first) json.append(','); first=false;
                    json.append("{\"rating\":").append(rs.getInt(1)).append(",\"comment\":\"").append(escapeJson(rs.getString(2))).append("\",\"date\":\"").append(escapeJson(String.valueOf(rs.getTimestamp(3)))).append("\",\"user\":\"").append(escapeJson((rs.getString(4)+" "+(rs.getString(5)==null?"":rs.getString(5))).trim())).append("\"}"); } }
            }
            json.append("]}");
            response.getWriter().write(json.toString());
        } catch(Exception e){
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write("{\"status\":\"error\",\"message\":\"No fue posible cargar las reseñas.\"}");
        }
    }

    private boolean direccionPerteneceAUsuario(int idDireccion, int idUsuario) {
        String sql = "SELECT 1 FROM direccion_envio WHERE id_direccion = ? AND usuario_id_usuario = ? LIMIT 1";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idDireccion);
            ps.setInt(2, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (Exception e) {
            System.out.println("Error al validar dirección de checkout: " + e.getMessage());
            return false;
        }
    }

    private Integer parseCategoria(String value) {
        if (value == null) return null;
        String v = value.trim();
        if (v.isEmpty() || v.equalsIgnoreCase("todo") || v.equalsIgnoreCase("todas") || v.equals("0")) return null;
        try {
            int id = Integer.parseInt(v);
            return id > 0 ? id : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) return value.trim();
        }
        return "";
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        request.setCharacterEncoding("UTF-8");
        String action = request.getParameter("action");

        if ("prepararWompi".equals(action)) {
            prepararWompi(request, response);
            return;
        }

        if ("guardarImagenProducto".equals(action)) {
            HttpSession session = request.getSession(false);
            Usuario admin = session == null ? null : (Usuario) session.getAttribute("usuarioLogueado");
            if (admin == null || admin.getRolesIdRol() != 1) {
                responderError(response, HttpServletResponse.SC_FORBIDDEN, "Se requiere rol administrador.");
                return;
            }
            try {
                int idProducto = Integer.parseInt(request.getParameter("idProducto"));
                String input = request.getParameter("imagen");
                String referencia = CloudinaryConfig.referenceFromInput(input);
                if (referencia == null) throw new IllegalArgumentException("Imagen de Cloudinary inválida.");
                boolean ok = new ProductoDAO().actualizarImagen(idProducto, referencia);
                if (!ok) throw new IllegalStateException("No se pudo actualizar la imagen del producto.");
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");
                response.getWriter().write("{\"status\":\"success\",\"imagen\":\"" + escapeJson(referencia) + "\",\"url\":\"" + escapeJson(CloudinaryConfig.toUrl(referencia)) + "\"}");
            } catch (Exception e) {
                responderError(response, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
            }
            return;
        }

        if ("checkout".equals(action)) {
            HttpSession session = request.getSession(false);
            boolean usuarioLogueado = session != null && session.getAttribute("usuarioLogueado") != null;
            if (!usuarioLogueado) { response.sendRedirect(request.getContextPath() + "/LoginServlet"); return; }
            if ("true".equalsIgnoreCase(request.getParameter("carritoVacio"))) {
                request.setAttribute("mensajeCarritoServidor", "Tu carrito está vacío.");
                request.setAttribute("detalleCarritoServidor", "Agrega al menos un producto antes de continuar al pago.");
            }
            request.getRequestDispatcher("/Vista/pantalla_Checkout.jsp").forward(request, response);
            return;
        }

        if ("procesarCompra".equals(action)) {
            HttpSession session = request.getSession(false);
            Usuario user = (session != null) ? (Usuario) session.getAttribute("usuarioLogueado") : null;

            if (user == null) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");
                response.getWriter().write("{\"status\":\"error\",\"message\":\"Sesión expirada o no autorizada.\"}");
                return;
            }

            String metodoPago = request.getParameter("metodoPago");
            if (!"contraentrega".equalsIgnoreCase(metodoPago)) {
                responderError(response, HttpServletResponse.SC_BAD_REQUEST, "Debes seleccionar Efectivo contra entrega antes de confirmar el pedido.");
                return;
            }
            if (!validarDatosPago(request, metodoPago)) {
                responderError(response, HttpServletResponse.SC_BAD_REQUEST, "Completa los datos de quien recibe el pedido.");
                return;
            }

            String receptorNombre = request.getParameter("contraNombrePedido");
            String receptorDocumento = request.getParameter("contraDocumento");
            String receptorTelefono = request.getParameter("contraTelefono");
            String receptorNotas = request.getParameter("contraNotas");

            // La dirección debe existir y pertenecer al usuario autenticado.
            int direccionId;
            try {
                direccionId = Integer.parseInt(request.getParameter("direccionId"));
            } catch (Exception ex) {
                responderError(response, HttpServletResponse.SC_BAD_REQUEST, "Debes seleccionar una dirección de envío registrada antes de continuar.");
                return;
            }
            if (direccionId <= 0 || !direccionPerteneceAUsuario(direccionId, user.getIdUsuario())) {
                responderError(response, HttpServletResponse.SC_BAD_REQUEST, "La dirección seleccionada no existe o no pertenece a tu cuenta.");
                return;
            }

            if (receptorNombre == null || receptorNombre.trim().isEmpty()
                    || receptorDocumento == null || receptorDocumento.trim().isEmpty()
                    || receptorTelefono == null || receptorTelefono.trim().isEmpty()) {
                responderError(response, HttpServletResponse.SC_BAD_REQUEST, "Nombre, cédula/ID y teléfono de quien recibe son obligatorios.");
                return;
            }
            receptorNombre = receptorNombre.trim();
            receptorDocumento = receptorDocumento.trim();
            receptorTelefono = receptorTelefono.trim();
            receptorNotas = receptorNotas == null ? "" : receptorNotas.trim();
            if (receptorNombre.length() > 120 || receptorDocumento.length() > 30 || receptorTelefono.length() > 30 || receptorNotas.length() > 500) {
                responderError(response, HttpServletResponse.SC_BAD_REQUEST, "Los datos de quien recibe superan la longitud permitida.");
                return;
            }

            // Lectura flexible de parámetros para evitar errores 500 por nombres de campos
            String numPedidoStr = request.getParameter("numeroPedido");
            if (numPedidoStr == null || numPedidoStr.trim().isEmpty()) {
                numPedidoStr = request.getParameter("numPedido");
            }
            if (numPedidoStr == null || numPedidoStr.trim().isEmpty()) {
                numPedidoStr = String.valueOf((int) (Math.random() * 90000) + 10000);
            }

            String totalStr = request.getParameter("total");
            if (totalStr == null || totalStr.trim().isEmpty()) {
                totalStr = request.getParameter("monto");
            }
            if (totalStr == null || totalStr.trim().isEmpty()) {
                totalStr = "0.0";
            }

            String carritoJson = request.getParameter("carritoJson");
            if (carritoJson == null || carritoJson.trim().isEmpty()) {
                carritoJson = request.getParameter("carrito");
            }

            // El checkout no puede crear una orden sin ítems válidos.
            if (carritoJson == null || carritoJson.trim().isEmpty() || "[]".equals(carritoJson.trim())) {
                responderError(response, HttpServletResponse.SC_BAD_REQUEST, "El carrito está vacío.");
                return;
            }

            Connection conn = null;
            try {
                int numeroPedido = Integer.parseInt(numPedidoStr.replaceAll("[^0-9]", ""));
                if (numeroPedido <= 0) numeroPedido = (int) (System.currentTimeMillis() % 90000) + 10000;

                // El total recibido del navegador es solo informativo: el servidor calcula el total real.
                conn = getConnection();
                try (Statement st = conn.createStatement()) {
                    st.executeUpdate("CREATE TABLE IF NOT EXISTS datos_recepcion_pedido ("
                            + "id_dato_recepcion INT AUTO_INCREMENT PRIMARY KEY,"
                            + "pedido_id_pedido INT NOT NULL UNIQUE,"
                            + "nombre_receptor VARCHAR(120) NOT NULL,"
                            + "documento_receptor VARCHAR(30) NOT NULL,"
                            + "telefono_receptor VARCHAR(30) NOT NULL,"
                            + "notas_entrega VARCHAR(500) NULL,"
                            + "FOREIGN KEY (pedido_id_pedido) REFERENCES pedido(id_pedido) ON DELETE CASCADE"
                            + ") ENGINE=InnoDB");
                }
                conn.setAutoCommit(false);

                String sqlPedido = "INSERT INTO pedido (numero_pedido, fecha_pedido, total, usuario_id_usuario, direccion_id_direccion, estado_pedido, estado_pedido_id_estado_pedido) VALUES (?, NOW(), ?, ?, ?, 'Pendiente', 1)";
                int idPedidoGenerado;
                double totalServidor = 0.0;
                double costoEnvio = 0.0;
                try {
                    String costoEnvioParam = request.getParameter("costoEnvio");
                    if (costoEnvioParam != null && !costoEnvioParam.trim().isEmpty()) costoEnvio = Double.parseDouble(costoEnvioParam);
                } catch (NumberFormatException ignored) { costoEnvio = 0.0; }
                if (costoEnvio < 0 || costoEnvio > 12000) costoEnvio = 0.0;

                // Extraer cada objeto del JSON sin depender de nombres/descripciones que puedan contener comas.
                java.util.regex.Matcher objetos = java.util.regex.Pattern.compile("\\{(.*?)\\}", java.util.regex.Pattern.DOTALL).matcher(carritoJson);
                java.util.List<int[]> items = new java.util.ArrayList<>();
                while (objetos.find()) {
                    String obj = objetos.group(1);
                    java.util.regex.Matcher mid = java.util.regex.Pattern.compile("\\\"id\\\"\\s*:\\s*(\\d+)").matcher(obj);
                    java.util.regex.Matcher mc = java.util.regex.Pattern.compile("\\\"cantidad\\\"\\s*:\\s*(\\d+)").matcher(obj);
                    if (mid.find() && mc.find()) {
                        int idProducto = Integer.parseInt(mid.group(1));
                        int cantidad = Integer.parseInt(mc.group(1));
                        if (idProducto > 0 && cantidad > 0) items.add(new int[]{idProducto, cantidad});
                    }
                }
                if (items.isEmpty()) {
                    throw new IllegalArgumentException("No se encontraron productos válidos en el carrito.");
                }

                String sqlProducto = "SELECT precio, stock, estado_producto FROM producto WHERE id_producto = ? FOR UPDATE";
                java.util.List<double[]> detalle = new java.util.ArrayList<>();
                try (PreparedStatement psProd = conn.prepareStatement(sqlProducto)) {
                    for (int[] item : items) {
                        psProd.setInt(1, item[0]);
                        try (ResultSet rsProd = psProd.executeQuery()) {
                            if (!rsProd.next()) throw new IllegalArgumentException("El producto #" + item[0] + " ya no está disponible.");
                            double precio = rsProd.getDouble("precio");
                            int stock = rsProd.getInt("stock");
                            String estadoProducto = rsProd.getString("estado_producto");
                            if (precio <= 0) throw new IllegalArgumentException("El producto #" + item[0] + " tiene un precio inválido.");
                            if (estadoProducto != null && !"Activo".equalsIgnoreCase(estadoProducto.trim())) throw new IllegalArgumentException("El producto #" + item[0] + " no está disponible.");
                            if (item[1] > stock) throw new IllegalArgumentException("La cantidad solicitada del producto #" + item[0] + " supera el stock disponible. Solo hay " + stock + " unidad(es).");
                            double subtotal = precio * item[1];
                            totalServidor += subtotal;
                            detalle.add(new double[]{item[0], item[1], precio, subtotal});
                        }
                    }
                }

                totalServidor += costoEnvio;

                try (PreparedStatement psPedido = conn.prepareStatement(sqlPedido, Statement.RETURN_GENERATED_KEYS)) {
                    psPedido.setInt(1, numeroPedido);
                    psPedido.setDouble(2, totalServidor);
                    psPedido.setInt(3, user.getIdUsuario());
                    psPedido.setInt(4, direccionId);
                    psPedido.executeUpdate();
                    try (ResultSet rsKeys = psPedido.getGeneratedKeys()) {
                        if (!rsKeys.next()) throw new IllegalStateException("No fue posible obtener el ID de la orden.");
                        idPedidoGenerado = rsKeys.getInt(1);
                    }
                }

                try (PreparedStatement psReceptor = conn.prepareStatement(
                        "INSERT INTO datos_recepcion_pedido (pedido_id_pedido,nombre_receptor,documento_receptor,telefono_receptor,notas_entrega) VALUES (?,?,?,?,?)")) {
                    psReceptor.setInt(1, idPedidoGenerado);
                    psReceptor.setString(2, receptorNombre);
                    psReceptor.setString(3, receptorDocumento);
                    psReceptor.setString(4, receptorTelefono);
                    psReceptor.setString(5, receptorNotas);
                    psReceptor.executeUpdate();
                }

                // Registrar el método de pago. Para contra entrega se registra el monto
                // como valor pendiente de cobro al recibir el pedido.
                if ("contraentrega".equalsIgnoreCase(metodoPago)) {
                    int metodoEfectivo = 0;
                    try (PreparedStatement psMetodo = conn.prepareStatement(
                            "SELECT id_metodo_de_pago FROM metodo_de_pago "
                            + "WHERE LOWER(descripcion_metodo_de_pago) IN "
                            + "('efectivo contra entrega','contra entrega','efectivo') "
                            + "ORDER BY CASE WHEN LOWER(descripcion_metodo_de_pago) = 'efectivo contra entrega' THEN 0 ELSE 1 END LIMIT 1")) {
                        try (ResultSet rsMetodo = psMetodo.executeQuery()) {
                            if (rsMetodo.next()) metodoEfectivo = rsMetodo.getInt(1);
                        }
                    }
                    if (metodoEfectivo == 0) {
                        try (PreparedStatement psIns = conn.prepareStatement(
                                "INSERT INTO metodo_de_pago (descripcion_metodo_de_pago) VALUES ('Efectivo contra entrega')",
                                Statement.RETURN_GENERATED_KEYS)) {
                            psIns.executeUpdate();
                            try (ResultSet rs = psIns.getGeneratedKeys()) {
                                if (rs.next()) metodoEfectivo = rs.getInt(1);
                            }
                        }
                    }
                    if (metodoEfectivo > 0) {
                        try (PreparedStatement psPago = conn.prepareStatement(
                                "INSERT INTO pago (fecha_pago, monto_pagado, metodo_de_pago_id_metodo_pago, pedido_id_pedido) "
                                + "VALUES (CURDATE(), ?, ?, ?)")) {
                            psPago.setDouble(1, totalServidor);
                            psPago.setInt(2, metodoEfectivo);
                            psPago.setInt(3, idPedidoGenerado);
                            psPago.executeUpdate();
                        }
                    }
                }

                // La tabla detalle_pedido usa precio_unitario (no subtotal).
                String sqlDetalle = "INSERT INTO detalle_pedido (cantidad, precio_unitario, producto_id_producto, pedido_id_pedido) VALUES (?, ?, ?, ?)";
                try (PreparedStatement psDetalle = conn.prepareStatement(sqlDetalle)) {
                    for (double[] d : detalle) {
                        psDetalle.setInt(1, (int) d[1]);
                        psDetalle.setDouble(2, d[2]);
                        psDetalle.setInt(3, (int) d[0]);
                        psDetalle.setInt(4, idPedidoGenerado);
                        psDetalle.addBatch();
                    }
                    psDetalle.executeBatch();
                }

                // Efectivo contra entrega confirma la compra en este punto, por lo que
                // el stock se descuenta dentro de la misma transacción del pedido.
                descontarStock(conn, detalle);

                conn.commit();
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");
                response.getWriter().write("{\"status\":\"success\",\"pedidoId\":" + idPedidoGenerado + ",\"numeroPedido\":" + numeroPedido + ",\"totalServidor\":" + totalServidor + ",\"estado\":\"Pendiente\"}");
                return;

            } catch (Exception e) {
                if (conn != null) {
                    try { conn.rollback(); } catch (Exception ignored) {}
                }
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");
                String msg = e.getMessage() == null ? "No fue posible procesar la compra." : e.getMessage().replace("\"", "\\\"");
                response.getWriter().write("{\"status\":\"error\",\"message\":\"" + msg + "\"}");
                return;
            } finally {
                if (conn != null) {
                    try { conn.close(); } catch (Exception ex) { ex.printStackTrace(); }
                }
            }
        }

        doGet(request, response);
    }


    private void cargarInfoProducto(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("usuarioLogueado") == null) {
            responderError(response, HttpServletResponse.SC_UNAUTHORIZED, "Inicia sesión para continuar.");
            return;
        }
        try {
            int id = Integer.parseInt(request.getParameter("id"));
            String sql = "SELECT id_producto,nombre_prod,precio,imagen_url,stock,estado_producto FROM producto WHERE id_producto=?";
            try (Connection conn=getConnection(); PreparedStatement ps=conn.prepareStatement(sql)) {
                ps.setInt(1,id);
                try(ResultSet rs=ps.executeQuery()) {
                    if(!rs.next()){ responderError(response,404,"Producto no encontrado."); return; }
                    String imagen=rs.getString("imagen_url");
                    if(imagen==null||imagen.trim().isEmpty()) imagen="img/default.jpg"; else imagen=CloudinaryConfig.toUrl(imagen);
                    String json="{\"status\":\"success\",\"id\":"+rs.getInt("id_producto")+",\"nombre\":\""+escapeJson(rs.getString("nombre_prod"))+"\",\"precio\":"+rs.getDouble("precio")+",\"imagen\":\""+escapeJson(imagen)+"\",\"stock\":"+rs.getInt("stock")+"}";
                    response.getWriter().write(json);
                }
            }
        } catch(Exception e) { responderError(response,400,"No fue posible cargar el producto."); }
    }

    private void validarStock(HttpServletRequest request, HttpServletResponse response) throws IOException {
        
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        try {
            String idParam = request.getParameter("id");
            String cantidadParam = request.getParameter("cantidad");
            int id = Integer.parseInt(idParam == null ? "0" : idParam.trim());
            int requested = Math.max(1, Integer.parseInt(cantidadParam == null ? "1" : cantidadParam.trim()));
            if (id <= 0) {
                responderError(response, HttpServletResponse.SC_BAD_REQUEST, "Producto inválido.");
                return;
            }

            try (Connection c = getConnection();
                 PreparedStatement ps = c.prepareStatement(
                         "SELECT stock, estado_producto FROM producto WHERE id_producto = ? LIMIT 1")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        responderError(response, HttpServletResponse.SC_NOT_FOUND, "Producto no encontrado.");
                        return;
                    }
                    int stock = rs.getInt("stock");
                    String estado = rs.getString("estado_producto");
                    boolean activo = estado == null || estado.trim().isEmpty() || "Activo".equalsIgnoreCase(estado.trim());
                    boolean ok = activo && requested <= stock;
                    String message = ok ? "Stock disponible." :
                            (!activo ? "Este producto no está disponible." : "Solo hay " + stock + " unidad(es) disponibles.");
                    String json = "{\"status\":\"" + (ok ? "success" : "error")
                            + "\",\"stock\":" + stock
                            + ",\"message\":\"" + escapeJson(message) + "\"}";
                    response.getWriter().write(json);
                }
            }
        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("{\"status\":\"error\",\"message\":\"No fue posible validar el stock en este momento.\"}");
        }
    }

    private String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    /** Descuenta stock de forma atómica. La conexión debe estar dentro de una transacción. */
    private void descontarStock(Connection conn, java.util.List<double[]> detalle) throws SQLException {
        String sql = "UPDATE producto SET stock = stock - ? WHERE id_producto = ? AND stock >= ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (double[] d : detalle) {
                int productoId = (int) d[0];
                int cantidad = (int) d[1];
                ps.setInt(1, cantidad);
                ps.setInt(2, productoId);
                ps.setInt(3, cantidad);
                if (ps.executeUpdate() != 1) {
                    throw new IllegalStateException("El stock del producto #" + productoId + " cambió mientras se procesaba la compra. Intenta nuevamente.");
                }
            }
        }
    }

    /** Crea el pedido en estado Pendiente y devuelve los datos para abrir el checkout de Wompi. */
    private void prepararWompi(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        Usuario user = session == null ? null : (Usuario) session.getAttribute("usuarioLogueado");
        if (user == null) { responderError(response, 401, "Sesión expirada. Inicia sesión nuevamente."); return; }

        String carrito = request.getParameter("carritoJson");
        if (carrito == null || carrito.isBlank()) { responderError(response, 400, "El carrito está vacío."); return; }

        Connection conn = null;
        try {
            int direccionId = Integer.parseInt(request.getParameter("direccionId"));
            if (!direccionPerteneceAUsuario(direccionId, user.getIdUsuario())) {
                throw new IllegalArgumentException("La dirección seleccionada no pertenece a tu cuenta.");
            }
            // Envío estándar gratis; express $12.000 (el servidor decide, no el navegador).
            double costoEnvio = "express".equals(request.getParameter("tipoEnvio")) ? 12000 : 0;

            // Productos del carrito: [{"id":1,"cantidad":2}, ...]
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("\"id\"\\s*:\\s*(\\d+).*?\"cantidad\"\\s*:\\s*(\\d+)").matcher(carrito);
            conn = getConnection();
            conn.setAutoCommit(false);

            // El total se calcula con los precios de la base de datos.
            double total = costoEnvio;
            java.util.List<double[]> detalle = new java.util.ArrayList<>();
            while (m.find()) {
                int idProducto = Integer.parseInt(m.group(1));
                int cantidad = Integer.parseInt(m.group(2));
                try (PreparedStatement ps = conn.prepareStatement("SELECT precio, stock, estado_producto FROM producto WHERE id_producto=?")) {
                    ps.setInt(1, idProducto);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next() || !"Activo".equalsIgnoreCase(rs.getString("estado_producto")) || cantidad < 1 || cantidad > rs.getInt("stock")) {
                            throw new IllegalArgumentException("Stock insuficiente para el producto #" + idProducto);
                        }
                        double precio = rs.getDouble("precio");
                        total += precio * cantidad;
                        detalle.add(new double[]{idProducto, cantidad, precio});
                    }
                }
            }
            if (detalle.isEmpty()) throw new IllegalArgumentException("No hay productos válidos en el carrito.");

            String referencia = Util.WompiService.newReference();
            int numeroPedido = (int) (System.currentTimeMillis() % 900000) + 100000;
            int pedidoId;
            String sql = "INSERT INTO pedido(numero_pedido, fecha_pedido, total, estado_pedido, usuario_id_usuario, direccion_id_direccion, "
                    + "estado_pedido_id_estado_pedido, metodo_pago, wompi_reference, wompi_status) VALUES(?, CURDATE(), ?, 'Pendiente', ?, ?, 1, 'WOMPI', ?, 'PENDING')";
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, numeroPedido);
                ps.setDouble(2, total);
                ps.setInt(3, user.getIdUsuario());
                ps.setInt(4, direccionId);
                ps.setString(5, referencia);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) { rs.next(); pedidoId = rs.getInt(1); }
            }
            try (PreparedStatement ps = conn.prepareStatement("INSERT INTO detalle_pedido(cantidad, precio_unitario, producto_id_producto, pedido_id_pedido) VALUES(?,?,?,?)")) {
                for (double[] d : detalle) {
                    ps.setInt(1, (int) d[1]); ps.setDouble(2, d[2]); ps.setInt(3, (int) d[0]); ps.setInt(4, pedidoId);
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            conn.commit();

            long centavos = Math.round(total * 100);
            // Wompi rechaza redirect-url con localhost o IP; en local se usa localtest.me, que apunta a 127.0.0.1.
            String base = Util.WompiService.redirectBase();
            if (base.isEmpty()) {
                String host = request.getServerName();
                if ("localhost".equals(host) || "127.0.0.1".equals(host)) host = "localtest.me";
                int puerto = request.getServerPort();
                base = request.getScheme() + "://" + host + (puerto == 80 || puerto == 443 ? "" : ":" + puerto) + request.getContextPath();
            }
            String redirectUrl = base.replaceAll("/+$", "") + "/WompiResultadoServlet";
            String json = "{\"status\":\"success\",\"reference\":\"" + referencia + "\",\"amountInCents\":" + centavos
                    + ",\"publicKey\":\"" + Util.WompiService.publicKey() + "\",\"integrity\":\"" + Util.WompiService.integrity(referencia, centavos, "COP")
                    + "\",\"redirectUrl\":\"" + redirectUrl + "\",\"checkoutUrl\":\"" + Util.WompiService.checkoutUrl() + "\"}";
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write(json);
        } catch (Exception e) {
            if (conn != null) try { conn.rollback(); } catch (Exception ignored) { }
            responderError(response, 400, e.getMessage() == null ? "No se pudo preparar el pago." : e.getMessage());
        } finally {
            if (conn != null) try { conn.close(); } catch (Exception ignored) { }
        }
    }

    private boolean validarDatosPago(HttpServletRequest request, String metodo) {
        if (metodo == null) return false;
        java.util.function.Predicate<String> filled = name -> {
            String v = request.getParameter(name);
            return v != null && !v.trim().isEmpty();
        };
        switch (metodo.toLowerCase()) {
            case "tarjeta":
                return filled.test("txtNombreTitular") && filled.test("txtNumeroTarjeta")
                        && filled.test("txtFechaVencimiento") && filled.test("txtCvv") && filled.test("selectCuotas");
            case "nequi":
                return filled.test("nequiTelefono");
            case "daviplata":
                return filled.test("daviplataTipoDocumento") && filled.test("daviplataDocumento") && filled.test("daviplataTelefono");
            case "pse":
                return filled.test("pseTipoPersona") && filled.test("pseBanco") && filled.test("pseCorreo");
            case "contraentrega":
                return filled.test("contraNombrePedido")
                        && filled.test("contraDocumento")
                        && filled.test("contraTelefono")
                        && filled.test("contraNotas");
            default:
                return false;
        }
    }

    private void responderError(HttpServletResponse response, int status, String mensaje) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        String seguro = mensaje == null ? "Error" : mensaje.replace("\\", "\\\\").replace("\"", "\\\"");
        response.getWriter().write("{\"status\":\"error\",\"message\":\"" + seguro + "\"}");
    }
}
