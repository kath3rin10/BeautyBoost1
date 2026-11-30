package Util;

import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Properties;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

/** Servicio centralizado de correo de Beauty Boost. */
public class EmailService {
    private static final String CONFIG_RESOURCE = "/beautyboost-mail.properties";
    private static final String DEFAULT_REMITENTE = "store.beautyboost@gmail.com";
    private static final Properties CONFIG = cargarConfig();

    private static Properties cargarConfig() {
        Properties p = new Properties();
        try (InputStream in = EmailService.class.getResourceAsStream(CONFIG_RESOURCE)) {
            if (in != null) p.load(in);
        } catch (Exception e) {
            System.err.println("Beauty Boost: no se pudo leer beautyboost-mail.properties: " + e.getMessage());
        }
        return p;
    }

    private static String valor(String key) {
        String v = CONFIG.getProperty(key);
        if (v != null && !v.isBlank()) return v.trim();
        v = System.getProperty(key);
        if (v != null && !v.isBlank()) return v.trim();
        v = System.getenv(key);
        return v == null ? "" : v.trim();
    }

    private static String obtenerPasswordApp(String tipo) {
        String p = valor("gmail.app.password");
        if (p.isBlank()) p = valor("BEAUTYBOOST_GMAIL_APP_PASSWORD");
        if (p.isBlank() && "registro".equals(tipo)) p = valor("BEAUTYBOOST_GMAIL_APP_PASSWORD_REGISTRO");
        if (p.isBlank() && "recuperacion".equals(tipo)) p = valor("BEAUTYBOOST_GMAIL_APP_PASSWORD_RECUPERACION");
        return p.replace(" ", "").trim();
    }

    private static String remitente() {
        String r = valor("gmail.username");
        return r.isBlank() ? DEFAULT_REMITENTE : r;
    }

    private static Session crearSesion(String passwordApp) {
        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", "smtp.gmail.com");
        props.put("mail.smtp.port", "587");
        props.put("mail.smtp.ssl.trust", "smtp.gmail.com");
        props.put("mail.smtp.connectiontimeout", "10000");
        props.put("mail.smtp.timeout", "15000");
        props.put("mail.smtp.writetimeout", "15000");
        final String user = remitente();
        return Session.getInstance(props, new Authenticator() {
            @Override protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(user, passwordApp);
            }
        });
    }

    private static void enviarCorreo(String destinatario, String asunto, String html, String passwordApp)
            throws MessagingException {
        if (passwordApp.isBlank()) {
            throw new MessagingException("Falta la App Password de Gmail. Configura gmail.app.password en "
                    + "WEB-INF/classes/beautyboost-mail.properties o BEAUTYBOOST_GMAIL_APP_PASSWORD en GlassFish.");
        }
        MessagingException ultimo = null;
        // Intento 1: Gmail SMTP con STARTTLS (587).
        try {
            enviarPorSesion(destinatario, asunto, html, crearSesion(passwordApp));
            return;
        } catch (MessagingException e) {
            ultimo = e;
        }
        // Intento 2: Gmail SMTP SSL (465), útil en redes que bloquean STARTTLS.
        try {
            Properties props = new Properties();
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.host", "smtp.gmail.com");
            props.put("mail.smtp.port", "465");
            props.put("mail.smtp.ssl.enable", "true");
            props.put("mail.smtp.ssl.trust", "smtp.gmail.com");
            props.put("mail.smtp.connectiontimeout", "10000");
            props.put("mail.smtp.timeout", "15000");
            final String user = remitente();
            Session ssl = Session.getInstance(props, new Authenticator() {
                @Override protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(user, passwordApp);
                }
            });
            enviarPorSesion(destinatario, asunto, html, ssl);
            return;
        } catch (MessagingException e) {
            if (ultimo != null) e.addSuppressed(ultimo);
            throw e;
        }
    }

    private static void enviarPorSesion(String destinatario, String asunto, String html, Session session)
            throws MessagingException {
        Message message = new MimeMessage(session);
        message.setFrom(new InternetAddress(remitente()));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(destinatario));
        message.setSubject(asunto);
        message.setContent(html, "text/html; charset=UTF-8");
        Transport.send(message);
    }

    public static void enviarCorreoBienvenida(String correoDestino, String nombre) {
        try {
            String n = nombre == null ? "" : nombre.trim();
            String corto = n.split("\\s+", 2)[0];
            String html = "<div style='font-family:Arial,sans-serif;max-width:640px;margin:auto;padding:28px;color:#333'>"
                    + "<h1 style='color:#6b2d2d'>BEAUTY BOOST</h1><h2>¡Hola, " + corto + "!</h2>"
                    + "<p>Tu cuenta fue creada correctamente. Gracias por formar parte de Beauty Boost.</p>"
                    + "<p>Ya puedes iniciar sesión y disfrutar de nuestro catálogo.</p>"
                    + "<p>Con cariño,<br><b>El equipo de Beauty Boost</b></p></div>";
            enviarCorreo(correoDestino, "¡Bienvenida a Beauty Boost!", html, obtenerPasswordApp("registro"));
        } catch (Exception e) {
            System.err.println("Beauty Boost - correo bienvenida: " + e.getMessage());
        }
    }

    public static void enviarCorreoRecuperacion(String correoDestino, String nombreUsuario, String nuevaClave)
            throws MessagingException {
        String html = "<div style='font-family:Arial,sans-serif;max-width:640px;margin:auto;padding:28px;color:#333'>"
                + "<h2 style='color:#6b2d2d'>Beauty Boost - Recuperación de contraseña</h2>"
                + "<p>Hola, <b>" + nombreUsuario + "</b>.</p>"
                + "<p>Tu nueva contraseña temporal es:</p>"
                + "<div style='background:#faf5f3;padding:18px;border-radius:10px;border:1px solid #ebd5cd;text-align:center'>"
                + "<b style='color:#a94f65;font-size:22px;letter-spacing:2px'>" + nuevaClave + "</b></div>"
                + "<p>Inicia sesión y cambia la contraseña cuando sea posible.</p></div>";
        enviarCorreo(correoDestino, "Recuperación de contraseña - Beauty Boost", html, obtenerPasswordApp("recuperacion"));
    }

    public static void enviarNotificacionAdminRecuperacion(String nombreUsuario, String correoUsuario)
            throws MessagingException {
        String fecha = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss").format(new Date());
        String html = "<div style='font-family:Arial,sans-serif;padding:20px;color:#333'><h2>Recuperación de contraseña</h2>"
                + "<p>Se solicitó una recuperación en Beauty Boost.</p><p>Fecha: " + fecha + "</p>"
                + "<p>Usuario: " + nombreUsuario + "<br>Correo: " + correoUsuario + "</p></div>";
        enviarCorreo(remitente(), "Nueva recuperación de contraseña - Beauty Boost", html, obtenerPasswordApp("recuperacion"));
    }
}
