package Util;

import Conexion.Conexion;
import java.io.FileInputStream;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.MessageDigest;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManagerFactory;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Properties;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class WompiService {

    private static final String CONFIG_RESOURCE = "/beautyboost-wompi.properties";
    private static final Properties CONFIG = cargarConfig();

    private WompiService() {}

    private static Properties cargarConfig() {
        Properties p = new Properties();
        try (InputStream in = WompiService.class.getResourceAsStream(CONFIG_RESOURCE)) {
            if (in != null) p.load(in);
        } catch (Exception e) {
            System.err.println("Beauty Boost: no se pudo leer beautyboost-wompi.properties: " + e.getMessage());
        }
        return p;
    }

    private static String valor(String key, String porDefecto) {
        String v = CONFIG.getProperty(key);
        return (v == null || v.isBlank()) ? porDefecto : v.trim();
    }

    public static String publicKey()      { return valor("wompi.public.key", ""); }
    public static String eventSecret()    { return valor("wompi.events.secret", ""); }
    public static String checkoutUrl()    { return valor("wompi.checkout.url", "https://checkout.wompi.co/p/"); }
    public static String redirectBase()   { return valor("wompi.redirect.base", ""); }
    private static String apiUrl()        { return valor("wompi.api.url", "https://sandbox.wompi.co/v1"); }
    private static String integritySecret() { return valor("wompi.integrity.secret", ""); }

    public static String newReference() {
        return "BB-" + UUID.randomUUID().toString().replace("-", "").substring(0, 18).toUpperCase();
    }

    public static String integrity(String reference, long amountInCents, String currency) {
        return sha256(reference + amountInCents + currency + integritySecret());
    }

    public static String sha256(String texto) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(texto.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }

    public static String consultarTransaccion(String transactionId) {
        try {
            HttpsURLConnection con = (HttpsURLConnection) new URL(apiUrl() + "/transactions/" + transactionId).openConnection();
            con.setSSLSocketFactory(sslDelJdk());
            con.setConnectTimeout(10000);
            con.setReadTimeout(10000);
            if (con.getResponseCode() != 200) {
                System.err.println("Beauty Boost: Wompi respondio HTTP " + con.getResponseCode());
                return null;
            }
            try (InputStream in = con.getInputStream()) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (Exception e) {
            System.err.println("Beauty Boost: error consultando Wompi: " + e);
            return null;
        }
    }

    private static SSLSocketFactory sslDelJdk() throws Exception {
        KeyStore ks = KeyStore.getInstance(KeyStore.getDefaultType());
        try (FileInputStream in = new FileInputStream(System.getProperty("java.home") + "/lib/security/cacerts")) {
            ks.load(in, "changeit".toCharArray());
        }
        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(ks);
        SSLContext ctx = SSLContext.getInstance("TLS");
        ctx.init(null, tmf.getTrustManagers(), null);
        return ctx.getSocketFactory();
    }

    public static String campo(String json, String key) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(?:\"([^\"]*)\"|(-?\\d+))").matcher(json);
        if (!m.find()) return "";
        return m.group(1) != null ? m.group(1) : m.group(2);
    }

    public static String actualizarPedido(String reference, String transactionId, String status, long amountInCents) throws Exception {
        try (Connection c = new Conexion().getConn()) {
            c.setAutoCommit(false);
            try {
                int pedidoId;
                double total;
                String estadoActual;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT id_pedido, total, estado_pedido FROM pedido WHERE wompi_reference=? FOR UPDATE")) {
                    ps.setString(1, reference);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) { c.rollback(); return null; }
                        pedidoId = rs.getInt("id_pedido");
                        total = rs.getDouble("total");
                        estadoActual = rs.getString("estado_pedido");
                    }
                }
                if (amountInCents != Math.round(total * 100)) throw new IllegalStateException("El monto pagado no coincide con el pedido.");

                boolean yaPagado = "Pagado".equalsIgnoreCase(estadoActual);
                String estado = "APPROVED".equals(status) ? "Pagado"
                        : ("DECLINED".equals(status) || "ERROR".equals(status) || "VOIDED".equals(status)) ? "Rechazado"
                        : "Pendiente";
                if (yaPagado) estado = "Pagado";

                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE pedido SET wompi_transaction_id=?, wompi_status=?, estado_pedido=? WHERE id_pedido=?")) {
                    ps.setString(1, transactionId);
                    ps.setString(2, status);
                    ps.setString(3, estado);
                    ps.setInt(4, pedidoId);
                    ps.executeUpdate();
                }

                if ("APPROVED".equals(status) && !yaPagado) {
                    descontarStock(c, pedidoId);
                    try (PreparedStatement ps = c.prepareStatement(
                            "INSERT INTO pago(fecha_pago, monto_pagado, metodo_de_pago_id_metodo_pago, pedido_id_pedido, wompi_transaction_id, wompi_status) "
                            + "VALUES(CURDATE(), ?, 3, ?, ?, ?)")) { // 3 = Wompi en metodo_de_pago
                        ps.setDouble(1, total);
                        ps.setInt(2, pedidoId);
                        ps.setString(3, transactionId);
                        ps.setString(4, status);
                        ps.executeUpdate();
                    }
                }
                c.commit();
                return estado;
            } catch (Exception e) {
                c.rollback();
                throw e;
            }
        }
    }

    private static void descontarStock(Connection c, int pedidoId) throws Exception {
        try (PreparedStatement ps = c.prepareStatement("SELECT producto_id_producto, cantidad FROM detalle_pedido WHERE pedido_id_pedido=?")) {
            ps.setInt(1, pedidoId);
            try (ResultSet rs = ps.executeQuery();
                 PreparedStatement up = c.prepareStatement("UPDATE producto SET stock=stock-? WHERE id_producto=? AND stock>=?")) {
                while (rs.next()) {
                    int cantidad = rs.getInt("cantidad");
                    up.setInt(1, cantidad);
                    up.setInt(2, rs.getInt("producto_id_producto"));
                    up.setInt(3, cantidad);
                    if (up.executeUpdate() != 1) throw new IllegalStateException("Stock insuficiente al confirmar el pago.");
                }
            }
        }
    }
}
