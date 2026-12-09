package dev.hs.htc.geometry;

/** Política anatômica: ignora o revestimento da cabeça, não a cabeça.
 * Os caminhos são nomes das peças do modelo, não nomes de texturas.
 */
public final class ModelPartPolicy {
    private ModelPartPolicy() {}
    /** Camada cosmética da skin; nunca cria uma segunda caixa no membro. */
    public static boolean playerOverlay(String path) {
        for(String part:path.split("/")) {
            if(part.equals("hat")||part.equals("hat_rim")||part.equals("jacket")||
                part.equals("left_sleeve")||part.equals("right_sleeve")||
                part.equals("left_pants")||part.equals("right_pants")) return true;
        }
        return false;
    }
    public static boolean decorativeHead(String path) {
        String[] parts=path.split("/");
        for(int i=1;i<parts.length;i++) {
            if(parts[i-1].equals("head") &&
                (parts[i].equals("hat") || parts[i].equals("hat_rim"))) return true;
        }
        return false;
    }
}
