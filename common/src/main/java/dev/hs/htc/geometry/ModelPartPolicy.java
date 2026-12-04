package dev.hs.htc.geometry;

/** Política anatômica: ignora o revestimento da cabeça, não a cabeça.
 * Os caminhos são nomes das peças do modelo, não nomes de texturas.
 */
public final class ModelPartPolicy {
    private ModelPartPolicy() {}
    public static boolean decorativeHead(String path) {
        String[] parts=path.split("/");
        for(int i=1;i<parts.length;i++) {
            if(parts[i-1].equals("head") &&
                (parts[i].equals("hat") || parts[i].equals("hat_rim"))) return true;
        }
        return false;
    }
}
