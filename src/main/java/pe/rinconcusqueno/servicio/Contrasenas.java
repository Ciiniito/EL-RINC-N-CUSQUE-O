package pe.rinconcusqueno.servicio;

import org.mindrot.jbcrypt.BCrypt;

/** Cifrado de contrasenas con BCrypt (RNF01). Nunca se guarda la contrasena en texto plano. */
public final class Contrasenas {

    private static final int COSTO_BCRYPT = 10;

    private Contrasenas() {
    }

    public static String cifrar(String contrasena) {
        return BCrypt.hashpw(contrasena, BCrypt.gensalt(COSTO_BCRYPT));
    }

    public static boolean coincide(String contrasena, String hash) {
        if (contrasena == null || hash == null || !hash.startsWith("$2")) {
            return false;
        }
        try {
            return BCrypt.checkpw(contrasena, hash);
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            // Hash corrupto o con formato invalido: se trata como contrasena incorrecta
            return false;
        }
    }
}
