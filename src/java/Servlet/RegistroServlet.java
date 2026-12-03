package Servlet;

import Controlador.UsuarioDAO;
import Modelo.Usuario;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Properties;

@WebServlet(name = "RegistroServlet", urlPatterns = {"/RegistroServlet"})
public class RegistroServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.getRequestDispatcher("/Vista/Registro.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");

        try {
            String nombre = request.getParameter("txtNombre");
            String apellido = request.getParameter("txtApellido");
            String idTipoDocStr = request.getParameter("cboTipoDoc");
            String numDoc = request.getParameter("txtIdentificacion");
            String telefono = request.getParameter("txtTelefono");

            // --- VALIDACIÓN DE NÚMERO DE DOCUMENTO (Exactamente 10 dígitos) ---
            if (numDoc == null || numDoc.trim().length() != 10) {
                request.setAttribute("error", "El número de documento debe tener exactamente 10 dígitos o le falta un dígito.");
                request.getRequestDispatcher("/Vista/Registro.jsp").forward(request, response);
                return;
            }
            // ------------------------------------------------------------------

            // --- VALIDACIÓN DE TELÉFONO (Exactamente 10 dígitos) ---
            if (telefono == null || telefono.trim().length() != 10) {
                request.setAttribute("error", "El número de celular debe tener exactamente 10 dígitos o le falta un dígito.");
                request.getRequestDispatcher("/Vista/Registro.jsp").forward(request, response);
                return;
            }
            // --------------------------------------------------------

            String fechaNacStr = request.getParameter("txtFechaNacimiento");
            String correo = request.getParameter("txtCorreo");
            String clave = request.getParameter("txtClave");
            String autorizacion = request.getParameter("chkAutorizacion");

            if (autorizacion == null) {
                autorizacion = "NO";
            }

            Usuario nuevoUsuario = new Usuario();
            nuevoUsuario.setNombre(nombre != null ? nombre.trim() : "");
            nuevoUsuario.setApellido(apellido != null ? apellido.trim() : "");
            nuevoUsuario.setNumeroIdentificacion(numDoc != null ? numDoc.trim() : "");
            nuevoUsuario.setTelefono(telefono != null ? telefono.trim() : "");
            nuevoUsuario.setCorreo(correo != null ? correo.trim() : "");
            nuevoUsuario.setClave(clave != null ? clave.trim() : "");
            nuevoUsuario.setAutorizacionDatos(autorizacion);

            int idTipoDoc = 1;
            if (idTipoDocStr != null && !idTipoDocStr.trim().isEmpty()) {
                idTipoDoc = Integer.parseInt(idTipoDocStr);
            }
            nuevoUsuario.setTipoDocumentoIdTipoDocumento(idTipoDoc);
            nuevoUsuario.setTipoUsuarioIdTipoUsuario(4);

            if (fechaNacStr != null && !fechaNacStr.trim().isEmpty()) {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                Date parsedDate = sdf.parse(fechaNacStr);
                nuevoUsuario.setFechaNacimiento(new Timestamp(parsedDate.getTime()));
            } else {
                nuevoUsuario.setFechaNacimiento(new Timestamp(System.currentTimeMillis()));
            }

            long dosAnios = System.currentTimeMillis() + (365L * 2 * 24 * 60 * 60 * 1000);
            nuevoUsuario.setFechaVencimientoClave(new java.sql.Date(dosAnios));

            UsuarioDAO dao = new UsuarioDAO();
            boolean insertado = dao.insertarUsuario(nuevoUsuario);

            if (insertado) {
                String host = "smtp.gmail.com";
                final String remitente = "store.beautyboost@gmail.com";
                final String password = "axfvdwywpaotoqzo";

                Properties props = new Properties();
                props.put("mail.smtp.auth", "true");
                props.put("mail.smtp.host", host);
                props.put("mail.smtp.port", "465");
                props.put("mail.smtp.ssl.enable", "true");
                props.put("mail.smtp.socketFactory.port", "465");
                props.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
                props.put("mail.smtp.ssl.trust", "smtp.gmail.com");

                Session sessionMail = Session.getInstance(props, new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(remitente, password);
                    }
                });

                // --- 1. ENVÍO DE CORREO DE BIENVENIDA AL USUARIO ---
                try {
                    Message message = new MimeMessage(sessionMail);
                    message.setFrom(new InternetAddress(remitente));
                    // Se asegura el trim() para evitar errores si el correo trae espacios accidentales
                    message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(correo != null ? correo.trim() : ""));
                    message.setSubject("¡Registro Exitoso - Bienvenido a Beauty Boost!");

                    String contenidoHtml =
                        "<div style='font-family: Arial, sans-serif; background-color: #faf5f3; padding: 30px; color: #333;'>" +
                            "<div style='max-width: 600px; margin: 0 auto; background: #ffffff; border-radius: 15px; padding: 30px; box-shadow: 0 4px 15px rgba(0,0,0,0.05);'>" +
                                "<h1 style='color: #2b2b2b; text-align: center; font-family: serif; letter-spacing: 2px;'>BEAUTY BOOST</h1>" +
                                "<h2 style='color: #444;'>¡Hola, " + nombre + "!</h2>" +
                                "<p style='font-size: 14px; color: #666;'>Te escribimos para confirmarte que te has registrado correctamente a nuestra página.</p>" +
                                "<hr style='border: none; border-top: 1px solid #eaeaea; margin: 20px 0;'>" +
                                "<div style='background-color: #fdf8f6; padding: 20px; border-radius: 10px;'>" +
                                    "<h3 style='color: #1f1b1b; margin-top: 0; font-family: serif;'>BIENVENIDA A Beauty Boost</h3>" +
                                    "<p style='font-size: 14px; line-height: 1.6; color: #555;'>" +
                                        "Estimado/a <b>" + nombre + " " + apellido + "</b>,<br><br>" +
                                        "Queremos darte la más cordial bienvenida a nuestra página de maquillaje. " +
                                        "<b>Estamos muy orgullosos de que te hayas registrado</b> y de que comiences a formar parte de nuestra gran familia Beauty Boost.<br><br>" +
                                        "A partir de ahora podrás disfrutar de recomendaciones personalizadas, más de 50 marcas exclusivas y una experiencia de compra única pensada para ti.<br><br>" +
                                        "Con mucho cariño,<br>" +
                                        "<b>El equipo de Beauty Boost</b>" +
                                    "</p>" +
                                "</div>" +
                            "</div>" +
                        "</div>";

                    message.setContent(contenidoHtml, "text/html; charset=utf-8");
                    Transport.send(message);

                } catch (Exception mailEx) {
                    System.out.println("⚠️ Aviso: No se pudo enviar el correo de bienvenida al usuario: " + mailEx.getMessage());
                    mailEx.printStackTrace();
                }

                // --- 2. NOTIFICACIÓN PARA EL ADMINISTRADOR ---
                try {
                    SimpleDateFormat formatoFecha = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
                    String fechaActual = formatoFecha.format(new Date());

                    Message messageAdmin = new MimeMessage(sessionMail);
                    messageAdmin.setFrom(new InternetAddress(remitente));
                    messageAdmin.setRecipients(Message.RecipientType.TO, InternetAddress.parse("store.beautyboost@gmail.com"));
                    messageAdmin.setSubject("Nuevo Registro de Usuario en el Sistema");

                    String contenidoAdminHTML = "<div style='font-family: Arial, sans-serif; padding: 20px; color: #333;'>" +
                            "<h2 style='color: #2c3e50;'>Registro de Nuevo Usuario</h2>" +
                            "<p>Se ha registrado exitosamente un nuevo usuario en la plataforma con los siguientes datos:</p>" +
                            "<ul>" +
                            "<li><b>Fecha y Hora (Día/Mes/Año):</b> " + fechaActual + "</li>" +
                            "<li><b>Nombre Completo:</b> " + nombre + " " + apellido + "</li>" +
                            "<li><b>Tipo de Identificación:</b> " + idTipoDocStr + "</li>" +
                            "<li><b>Número de Identificación:</b> " + numDoc + "</li>" +
                            "<li><b>Teléfono:</b> " + telefono + "</li>" +
                            "<li><b>Correo Electrónico:</b> " + correo.trim() + "</li>" +
                            "</ul>" +
                            "</div>";

                    messageAdmin.setContent(contenidoAdminHTML, "text/html; charset=utf-8");
                    Transport.send(messageAdmin);

                } catch (Exception adminMailEx) {
                    System.out.println("⚠️ Aviso: No se pudo enviar la notificación al administrador: " + adminMailEx.getMessage());
                }
                // ---------------------------------------------

                request.setAttribute("error", "¡Cuenta creada con éxito! Ya puedes iniciar sesión.");
                request.getRequestDispatcher("/Vista/Login.jsp").forward(request, response);
            } else {
                request.setAttribute("error", "Error al guardar en base de datos. Verifique que la cédula o correo no estén registrados previamente.");
                request.getRequestDispatcher("/Vista/Registro.jsp").forward(request, response);
            }

        } catch (Exception e) {
            System.out.println("Error detallado en Registro Servlet: " + e.getMessage());
            e.printStackTrace();
            request.setAttribute("error", "Error inesperado: " + e.getMessage());
            request.getRequestDispatcher("/Vista/Registro.jsp").forward(request, response);
        }
    }
}