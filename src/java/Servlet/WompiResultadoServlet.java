package Servlet;

import Util.WompiService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet(name = "WompiResultadoServlet", urlPatterns = {"/WompiResultadoServlet"})
public class WompiResultadoServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String mensaje = "No pudimos confirmar tu pago. Si te cobraron, tu pedido se actualizara en unos minutos.";
        String estado = "Pendiente";

        String id = req.getParameter("id");
        System.err.println("Beauty Boost [Wompi]: retorno con id=" + id);
        if (id != null && id.matches("[A-Za-z0-9_-]+")) {
            String json = WompiService.consultarTransaccion(id);
            if (json == null) System.err.println("Beauty Boost [Wompi]: no se pudo consultar la transaccion " + id);
            if (json != null) {
                try {
                    String resultado = WompiService.actualizarPedido(
                            WompiService.campo(json, "reference"), id,
                            WompiService.campo(json, "status"),
                            Long.parseLong(WompiService.campo(json, "amount_in_cents")));
                    System.err.println("Beauty Boost [Wompi]: transaccion " + id + " -> pedido " + resultado);
                    if (resultado != null) {
                        estado = resultado;
                        mensaje = switch (resultado) {
                            case "Pagado" -> "¡Pago aprobado! Tu pedido ya está en preparación.";
                            case "Rechazado" -> "Tu pago fue rechazado. Puedes intentarlo de nuevo con otro medio de pago.";
                            default -> "Tu pago está pendiente de confirmación. Te avisaremos cuando se apruebe.";
                        };
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    mensaje = "Hubo un problema al registrar tu pago. Contáctanos con el código " + id + ".";
                }
            }
        }

        req.setAttribute("estado", estado);
        req.setAttribute("mensaje", mensaje);
        req.getRequestDispatcher("/Vista/wompiResultado.jsp").forward(req, resp);
    }
}
