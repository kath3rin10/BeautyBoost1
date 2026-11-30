package Servlet;

import Conexion.Conexion;
import Configuracion.CloudinaryConfig;
import Controlador.CategoriaDAO;
import Controlador.ProductoDAO;
import Modelo.Categoria;
import Modelo.Producto;
import Modelo.Usuario;
import java.io.IOException;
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

@WebServlet(name = "AdminProductoServlet", urlPatterns = {"/AdminProductoServlet"})
public class AdminProductoServlet extends HttpServlet {

    private final ProductoDAO productoDAO = new ProductoDAO();

    private boolean esAdministrador(HttpSession session) {
        Usuario usuario = session == null ? null : (Usuario) session.getAttribute("usuarioLogueado");
        return usuario != null && usuario.getRolesIdRol() == 1;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Siempre recargar productos desde MySQL antes de mostrar la vista.
        List<Map<String, Object>> listaProductos = productoDAO.listar();
        request.setAttribute("listaProductos", listaProductos);
        List<Map<String, Object>> listaCategorias = new ArrayList<>();


        HttpSession session = request.getSession(false);
        if (session == null || !esAdministrador(session)) {
            response.sendRedirect(request.getContextPath() + "/Vista/Login.jsp");
            return;
        }

        
        
        for (Categoria cat : new CategoriaDAO().consultarCategorias()) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", cat.getIdCategoria());
            map.put("nombre", cat.getNombreCategoria());
            listaCategorias.add(map);
        }
        request.setAttribute("listaCategorias", listaCategorias);
        request.setAttribute("listaSubcategorias", cargarSubcategorias());
        request.getRequestDispatcher("/Vista/adminProductos.jsp").forward(request, response);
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
        ProductoDAO dao = new ProductoDAO();
        boolean ok = false;
        String mensaje;

        try {
            if ("crear".equals(action)) {
                Producto p = productoDesdeRequest(request, false);
                String imagenUrl = valor(request.getParameter("imagenUrl"));
                if (imagenUrl.isEmpty()) imagenUrl = valor(request.getParameter("imagen_url"));
                if (imagenUrl.isEmpty()) imagenUrl = valor(request.getParameter("url_imagen"));

                if (imagenUrl.isEmpty()) {
                    throw new IllegalArgumentException("Debes ingresar el nombre o la URL de la imagen de Cloudinary.");
                }
                p.setImagen(normalizarReferenciaImagen(imagenUrl));
                ok = dao.insertarProducto(p);
                mensaje = ok ? "Producto registrado correctamente." : "No se pudo registrar el producto.";

            } else if ("actualizar".equals(action)) {
                Producto p = productoDesdeRequest(request, true);
                String imagenUrl = valor(request.getParameter("imagenUrl"));
                if (imagenUrl.isEmpty()) imagenUrl = valor(request.getParameter("imagen_url"));
                if (imagenUrl.isEmpty()) imagenUrl = valor(request.getParameter("url_imagen"));
                if(!imagenUrl.isEmpty()) {
                    p.setImagen(normalizarReferenciaImagen(imagenUrl));
                } else {
                    p.setImagen(normalizarReferenciaImagen(request.getParameter("imagenActual")));
                }
                ok = dao.actualizarProducto(p);
                mensaje = ok ? "Producto actualizado correctamente." : "No se pudo actualizar el producto.";

            } else if ("eliminar".equals(action)) {
                int id = enteroSeguro(request.getParameter("idProducto"), 0);
                if (id <= 0) throw new IllegalArgumentException("No se recibió un ID de producto válido.");
                ok = dao.eliminarProducto(id);
                mensaje = ok ? "Producto eliminado correctamente." : "No se pudo eliminar el producto. Puede tener registros relacionados.";
            } else {
                mensaje = "Acción no reconocida.";
            }
        } catch (Exception e) {
            mensaje = "No se pudo completar la operación: " + e.getMessage();
        }

        session.setAttribute(ok ? "mensajeExito" : "mensajeError", mensaje);
        response.sendRedirect(request.getContextPath() + "/AdminProductoServlet");
    }

    private Producto productoDesdeRequest(HttpServletRequest request, boolean actualizar) {
        Producto p = new Producto();
        int id = enteroSeguro(request.getParameter("idProducto"), 0);
        if (actualizar && id <= 0) {
            throw new IllegalArgumentException("No se recibió un ID de producto válido.");
        }
        if (actualizar) p.setIdProducto(id);

        String nombre = valor(request.getParameter("nombre"));
        if (nombre.isEmpty()) throw new IllegalArgumentException("El nombre del producto es obligatorio.");
        p.setNombreProd(nombre);

        String descripcion = valor(request.getParameter("descripcion"));
        p.setDescripcionProd(descripcion.isEmpty() ? "Producto de Beauty Boost" : descripcion);

        double precio = decimalSeguro(request.getParameter("precio"), -1D);
        if (precio < 0) throw new IllegalArgumentException("El precio debe ser un número mayor o igual a 0.");
        p.setPrecio(precio);

        int stock = enteroSeguro(request.getParameter("stock"), -1);
        if (stock < 0) throw new IllegalArgumentException("El stock debe ser un número entero mayor o igual a 0.");
        p.setStock(stock);

        int categoria = enteroSeguro(request.getParameter("categoriaId"), 0);
        if (categoria <= 0) throw new IllegalArgumentException("Debes seleccionar una categoría válida.");
        p.setCategoriaIdCategoria(categoria);

        int subcategoria = enteroSeguro(request.getParameter("subcategoriaId"), 0);
        if (subcategoria > 0) p.setSubcategoriaId(subcategoria);
        else p.setSubcategoriaId(0);

        String estado = valor(request.getParameter("estado"));
        p.setEstadoProducto("Inactivo".equalsIgnoreCase(estado) ? "Inactivo" : "Activo");
        return p;
    }

    private int enteroSeguro(String value, int valorPorDefecto) {
        String limpio = valor(value);
        if (limpio.isEmpty()) return valorPorDefecto;
        try {
            return Integer.parseInt(limpio);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("El valor '" + limpio + "' no es un número entero válido.");
        }
    }

    private double decimalSeguro(String value, double valorPorDefecto) {
        String limpio = valor(value).replace(",", ".");
        if (limpio.isEmpty()) return valorPorDefecto;
        try {
            return Double.parseDouble(limpio);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("El valor '" + limpio + "' no es un número válido.");
        }
    }

    private String normalizarReferenciaImagen(String input) {
        String referencia = CloudinaryConfig.referenceFromInput(input);
        if (referencia == null || referencia.trim().isEmpty()) {
            throw new IllegalArgumentException("La imagen debe ser un nombre de archivo válido o una URL HTTPS de Cloudinary.");
        }
        return referencia;
    }

    private List<Map<String,Object>> cargarSubcategorias(){
        List<Map<String,Object>> r=new ArrayList<>();
        String sql="SELECT id_subcategoria,nombre_subcategoria,categoria_id_categoria FROM subcategoria ORDER BY categoria_id_categoria,nombre_subcategoria";
        try(java.sql.Connection c=new Conexion().getConn();java.sql.PreparedStatement ps=c.prepareStatement(sql);java.sql.ResultSet rs=ps.executeQuery()){while(rs.next()){Map<String,Object> m=new HashMap<>();m.put("id",rs.getInt(1));m.put("nombre",rs.getString(2));m.put("categoria",rs.getInt(3));r.add(m);}}catch(Exception e){System.out.println("Subcategorias: "+e.getMessage());} return r;
    }

    private List<Map<String, Object>> cargarProductos() {
        List<Map<String, Object>> lista = new ArrayList<>();
        String sql = "SELECT p.id_producto, p.nombre_prod, p.descripcion_prod, p.precio, p.stock, p.estado_producto, p.imagen_url, p.subcategoria_id_subcategoria, "
                + "c.id_categoria, c.nombre_categoria FROM producto p LEFT JOIN categoria c "
                + "ON p.categoria_id_categoria = c.id_categoria ORDER BY p.id_producto DESC";
        try (java.sql.Connection conn = new Conexion().getConn();
             java.sql.PreparedStatement ps = conn.prepareStatement(sql);
             java.sql.ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> prod = new HashMap<>();
                prod.put("id", rs.getInt("id_producto"));
                prod.put("nombre", rs.getString("nombre_prod"));
                prod.put("descripcion", rs.getString("descripcion_prod"));
                prod.put("precio", rs.getDouble("precio"));
                prod.put("stock", rs.getInt("stock"));
                prod.put("estado", rs.getString("estado_producto"));
                prod.put("imagen", rs.getString("imagen_url"));
                prod.put("idCategoria", rs.getInt("id_categoria"));
                prod.put("nombreCategoria", rs.getString("nombre_categoria"));
                prod.put("subcategoriaId", rs.getInt("subcategoria_id_subcategoria"));
                lista.add(prod);
            }
        } catch (Exception e) {
            System.out.println("Aviso: imagen_url no disponible o consulta de inventario falló. Se intenta consulta compatible: " + e.getMessage());
            String legacy = "SELECT p.id_producto, p.nombre_prod, p.precio, p.stock, p.estado_producto, c.id_categoria, c.nombre_categoria "
                    + "FROM producto p LEFT JOIN categoria c ON p.categoria_id_categoria = c.id_categoria ORDER BY p.id_producto DESC";
            try (java.sql.Connection conn = new Conexion().getConn();
                 java.sql.PreparedStatement ps = conn.prepareStatement(legacy);
                 java.sql.ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String,Object> prod = new HashMap<>();
                    prod.put("id", rs.getInt("id_producto"));
                    prod.put("nombre", rs.getString("nombre_prod"));
                    prod.put("descripcion", "");
                    prod.put("precio", rs.getDouble("precio"));
                    prod.put("stock", rs.getInt("stock"));
                    prod.put("estado", rs.getString("estado_producto"));
                    prod.put("imagen", null);
                    prod.put("idCategoria", rs.getInt("id_categoria"));
                    prod.put("nombreCategoria", rs.getString("nombre_categoria"));
                prod.put("subcategoriaId", rs.getInt("subcategoria_id_subcategoria"));
                    lista.add(prod);
                }
            } catch (Exception legacyError) {
                System.out.println("Error cargando inventario compatible: " + legacyError.getMessage());
            }
        }
        return lista;
    }

    private String valor(String value) { return value == null ? "" : value.trim(); }
}
