package Configuracion;

import java.net.URI;
import java.net.URISyntaxException;

/**
 * Configuración centralizada para las imágenes de Cloudinary.
 * La base de datos NO guarda URLs completas: solo guarda el nombre/public_id.
 */
public final class CloudinaryConfig {
    public static final String BASE_URL = "https://res.cloudinary.com/rzxmfg9i/image/upload/";

    private CloudinaryConfig() {
    }

    /** Convierte una referencia almacenada en BD en una URL completa de Cloudinary. */
    public static String toUrl(String reference) {
        if (reference == null || reference.trim().isEmpty()) {
            return "";
        }
        String value = reference.trim().replace('\\', '/');
        if (value.matches("(?i)^https?://res\\.cloudinary\\.com/.*")) {
            value = referenceFromInput(value);
        } else if (value.matches("(?i)^https?://.*")) {
            return value;
        }
        if (value == null || value.isEmpty()) return "";
        return BASE_URL + value.replaceFirst("^/+", "");
    }

    /**
     * Extrae solo el public_id/ruta del recurso a partir de una URL de Cloudinary
     * o de un valor escrito por el administrador. Esto es lo que se persiste en BD.
     */
    public static String referenceFromInput(String input) {
        if (input == null) return null;
        String value = input.trim().replace('\\', '/');
        if (value.isEmpty()) return null;

        if (value.matches("(?i)^https?://res\\.cloudinary\\.com/.*")) {
            try {
                URI uri = new URI(value);
                String path = uri.getPath();
                if (path == null) return null;
                int uploadIndex = path.toLowerCase().indexOf("/image/upload/");
                if (uploadIndex < 0) return null;
                String ref = path.substring(uploadIndex + "/image/upload/".length());
                ref = ref.replaceFirst("^v\\d+/", "");
                return limpiarReferencia(ref);
            } catch (URISyntaxException ex) {
                return null;
            }
        }

        value = value.replaceFirst("(?i)^https?://", "");
        value = value.replaceFirst("(?i)^Vista/img/", "");
        value = value.replaceFirst("(?i)^web/img/", "");
        value = value.replaceFirst("(?i)^img/", "");
        return limpiarReferencia(value);
    }

    private static String limpiarReferencia(String value) {
        if (value == null) return null;
        String ref = value.trim().replace('\\', '/').replaceFirst("^/+", "");
        if (ref.isEmpty() || ref.contains("..")) return null;
        if (!ref.matches("[A-Za-z0-9_./% -]+\\.[A-Za-z0-9]{2,8}")) return null;
        return ref;
    }
}
