package dev.hs.htc.geometry.client;

import dev.hs.htc.geometry.AlphaMask;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.logging.Logger;

/** Dados derivados do JAR vanilla durante a compilação; nunca usa resource pack do cliente para dano. */
public final class DragonWingMask {
    private DragonWingMask(){}
    public static final AlphaMask MASK=load();
    private static AlphaMask load() {
        if(!Boolean.parseBoolean(System.getProperty("htc.dragonWingAlpha","true"))) return null;
        try(var stream=DragonWingMask.class.getResourceAsStream("/htc/dragon-alpha.txt")) {
            if(stream==null) throw new IllegalStateException("Recurso ausente");
            return AlphaMask.read(new InputStreamReader(stream,StandardCharsets.UTF_8));
        } catch(Exception e) {
            Logger.getLogger("HTC").warning("HTC: máscara das asas indisponível, usando membrana anterior: "+e);
            return null;
        }
    }
}
