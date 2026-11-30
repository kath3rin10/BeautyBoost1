package Servlet;

import Util.WompiService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@WebServlet(name = "WompiWebhookServlet", urlPatterns = {"/WompiWebhookServlet"})
public class WompiWebhookServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String json = new String(req.getInputStream().readAllBytes(), "UTF-8");

        if (!"transaction.updated".equals(WompiService.campo(json, "event"))) {
            responder(resp, 400, "invalid_event");
            return;
        }
        if (!checksumValido(json)) {
            responder(resp, 401, "invalid_checksum");
            return;
        }

        try {
            String estado = WompiService.actualizarPedido(
                    WompiService.campo(json, "reference"),
                    WompiService.campo(json, "id"),
                    WompiService.campo(json, "status"),
                    Long.parseLong(WompiService.campo(json, "amount_in_cents")));
            responder(resp, estado == null ? 404 : 200, estado == null ? "reference_not_found" : "ok");
        } catch (Exception e) {
            responder(resp, 500, "error");
        }
    }
    private boolean checksumValido(String json) {
        String secreto = WompiService.eventSecret();
        if (secreto.isBlank()) return false;

        Matcher lista = Pattern.compile("\"properties\"\\s*:\\s*\\[(.*?)\\]", Pattern.DOTALL).matcher(json);
        if (!lista.find()) return false;

        StringBuilder concatenado = new StringBuilder();
        Matcher prop = Pattern.compile("\"transaction\\.([^\"]+)\"").matcher(lista.group(1));
        while (prop.find()) concatenado.append(WompiService.campo(json, prop.group(1)));
        concatenado.append(WompiService.campo(json, "timestamp")).append(secreto);

        return WompiService.sha256(concatenado.toString()).equalsIgnoreCase(WompiService.campo(json, "checksum"));
    }

    private void responder(HttpServletResponse resp, int codigo, String texto) throws IOException {
        resp.setStatus(codigo);
        resp.getWriter().write(texto);
    }
}
