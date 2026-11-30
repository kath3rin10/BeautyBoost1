package Servlet;

import Controlador.UsuarioDAO;
import Modelo.Usuario;
import java.io.IOException;
import java.util.Properties;
import java.util.Random;
import java.util.Date;
import java.text.SimpleDateFormat;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.mail.*;
import jakarta.mail.internet.*;

@WebServlet(name = "RecuperarPasswordServlet", urlPatterns = {"/RecuperarPasswordServlet"})
public class RecuperarPasswordServlet extends HttpServlet {

    // Método para generar una clave aleatoria segura de 8 caracteres
    private String generarClaveAleatoria() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder sb = new StringBuilder();
        Random random = new Random();
        for (int i = 0; i < 8; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        request.setCharacterEncoding("UTF-8");
        String correo = request.getParameter("txtCorreo");

        if (correo != null && !correo.trim().isEmpty()) {
            UsuarioDAO dao = new UsuarioDAO();
            Usuario usuario = dao.consultarUsuario(correo.trim());

            if (usuario != null) {
                // Generar nueva contraseña temporal
                String nuevaClave = generarClaveAleatoria();

                // Actualizar la contraseña en la base de datos MySQL
                boolean actualizado = dao.actualizarPassword(correo.trim(), nuevaClave);

                if (actualizado) {
                    // CONFIGURACIÓN DEL CORREO DE ADMINISTRADOR
                    final String remitente = "store.beautyboost@gmail.com"; 
                    final String passwordApp = "mugikwhmesluzxcp"; // Sin espacios

                    Properties props = new Properties();
                    props.put("mail.smtp.auth", "true");
                    props.put("mail.smtp.starttls.enable", "true");
                    props.put("mail.smtp.host", "smtp.gmail.com");
                    props.put("mail.smtp.port", "587");
                    props.put("mail.smtp.ssl.trust", "smtp.gmail.com");

                    Session session = Session.getInstance(props, new Authenticator() {
                        protected PasswordAuthentication getPasswordAuthentication() {
                            return new PasswordAuthentication(remitente, passwordApp);
                        }
                    });

                    try {
                        // 1. CORREO ENVIADO AL USUARIO (Contraseña temporal)
                        Message message = new MimeMessage(session);
                        message.setFrom(new InternetAddress(remitente));
                        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(correo.trim()));
                        message.setSubject("Restablecimiento de Contraseña - Beauty Boost");
                        
                        String contenidoHTML = "<div style='font-family: Arial, sans-serif; padding: 20px; color: #333;'>"
                                + "<h2 style='color: #d87d6a;'>Beauty Boost - Restablecimiento de Cuenta</h2>"
                                + "<p>Hola, <b>" + usuario.getNombre() + "</b>.</p>"
                                + "<p>Hemos recibido una solicitud para restablecer tu contraseña. Tu nueva contraseña temporal es:</p>"
                                + "<div style='background: #faf5f3; padding: 15px; border-radius: 8px; border: 1px solid #ebd5cd; margin: 20px 0; text-align: center;'>"
                                + "<b style='color: #d87d6a; font-size: 18px;'>" + nuevaClave + "</b>"
                                + "</div>"
                                + "<p>Te sugerimos iniciar sesión con esta clave y cambiarla posteriormente desde tu perfil si lo deseas.</p>"
                                + "</div>";
                        
                        message.setContent(contenidoHTML, "text/html; charset=utf-8");
                        Transport.send(message);

                        // 2. CORREO DE NOTIFICACIÓN PARA EL ADMINISTRADOR (Con día, mes, año, nombre y correo)
                        SimpleDateFormat formatoFecha = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
                        String fechaActual = formatoFecha.format(new Date());

                        Message messageAdmin = new MimeMessage(session);
                        messageAdmin.setFrom(new InternetAddress(remitente));
                        
                        // ✅ CAMBIADO: Ahora la notificación llega al correo institucional de la tienda
                        messageAdmin.setRecipients(Message.RecipientType.TO, InternetAddress.parse("store.beautyboost@gmail.com"));
                        messageAdmin.setSubject("Nueva recuperación de contraseña - Beauty Boost");

                        String contenidoAdminHTML = "<div style='font-family: Arial, sans-serif; padding: 20px; color: #333;'>"
                                + "<h2 style='color: #2c3e50;'>Registro de Recuperación de Contraseña</h2>"
                                + "<p>Se ha solicitado la recuperación de contraseña de un usuario en el sistema con los siguientes datos:</p>"
                                + "<ul>"
                                + "<li><b>Fecha y Hora (Día/Mes/Año):</b> " + fechaActual + "</li>"
                                + "<li><b>Nombre del Usuario:</b> " + usuario.getNombre() + "</li>"
                                + "<li><b>Correo del Usuario:</b> " + correo.trim() + "</li>"
                                + "</ul>"
                                + "</div>";

                        messageAdmin.setContent(contenidoAdminHTML, "text/html; charset=utf-8");
                        Transport.send(messageAdmin);

                        request.setAttribute("mensaje", "¡Nueva contraseña generada y enviada con éxito! Revisa tu correo.");
                    } catch (Exception e) {
                        e.printStackTrace();
                        request.setAttribute("error", "Error técnico al enviar el correo: " + e.toString());
                    }
                } else {
                    request.setAttribute("error", "No se pudo actualizar la contraseña en la base de datos.");
                }
            } else {
                request.setAttribute("error", "El correo electrónico ingresado no se encuentra registrado en el sistema.");
            }
        } else {
            request.setAttribute("error", "Por favor ingresa un correo válido.");
        }

        request.getRequestDispatcher("/Vista/RecuperarPassword.jsp").forward(request, response);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.getRequestDispatcher("/Vista/RecuperarPassword.jsp").forward(request, response);
    }
}