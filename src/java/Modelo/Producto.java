package Modelo;

import Configuracion.CloudinaryConfig;

public class Producto {
    private int idProducto;
    private String nombreProd;
    private String descripcionProd;
    private double precio;
    private int stock;
    private int categoriaIdCategoria;
    private String imagen;
    private String estadoProducto;
    private int subcategoriaId;
    private String subcategoriaNombre;

    public int getIdProducto() { return idProducto; }
    public void setIdProducto(int idProducto) { this.idProducto = idProducto; }
    public String getNombreProd() { return nombreProd; }
    public void setNombreProd(String nombreProd) { this.nombreProd = nombreProd; }
    public String getDescripcionProd() { return descripcionProd; }
    public void setDescripcionProd(String descripcionProd) { this.descripcionProd = descripcionProd; }
    public double getPrecio() { return precio; }
    public void setPrecio(double precio) { this.precio = precio; }
    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }
    public int getCategoriaIdCategoria() { return categoriaIdCategoria; }
    public void setCategoriaIdCategoria(int categoriaIdCategoria) { this.categoriaIdCategoria = categoriaIdCategoria; }
    public String getImagen() { return imagen; }
    public void setImagen(String imagen) { this.imagen = imagen; }
    public String getImagenUrl() {
        if (imagen == null || imagen.trim().isEmpty()) return "img/default.jpg";
        return CloudinaryConfig.toUrl(imagen);
    }
    public void setImagenUrl(String imagenUrl) { this.imagen = imagenUrl; }
    public int getSubcategoriaId() { return subcategoriaId; }
    public void setSubcategoriaId(int subcategoriaId) { this.subcategoriaId = subcategoriaId; }
    public String getSubcategoriaNombre() { return subcategoriaNombre; }
    public void setSubcategoriaNombre(String subcategoriaNombre) { this.subcategoriaNombre = subcategoriaNombre; }
    public String getEstadoProducto() { return estadoProducto; }
    public void setEstadoProducto(String estadoProducto) { this.estadoProducto = estadoProducto; }
}
