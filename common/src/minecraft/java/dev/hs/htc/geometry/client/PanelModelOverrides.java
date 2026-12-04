package dev.hs.htc.geometry.client;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.logging.Logger;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

/** Substitui somente os modelos de painéis gerados, antes da resolução de dependências. */
public final class PanelModelOverrides {
    private static final Logger LOG=Logger.getLogger("HTC");
    private PanelModelOverrides(){}
    public static Map<Identifier,UnbakedModel> apply(Map<Identifier,UnbakedModel> models,ResourceManager resources) {
        if(!Boolean.parseBoolean(System.getProperty("htc.panelInteriorRendering","true"))) return models;
        int applied=0,skipped=0,failed=0;
        var result=new HashMap<>(models);
        try(var stream=PanelModelOverrides.class.getResourceAsStream("/htc/panel-model-index.txt")) {
            if(stream==null) {
                LOG.warning("HTC: índice de modelos internos ausente.");
                return models;
            }
            try(var reader=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8))) {
                String line;
                while((line=reader.readLine())!=null) {
                    if(line.isBlank()||line.startsWith("#")) continue;
                    String[] row=line.split("\\|",-1);
                    if(row.length!=3||!row[0].startsWith("minecraft:block/")||
                        !row[1].startsWith("htc/panel-models/")||row[1].contains("..")) {
                        failed++;continue;
                    }
                    try {
                        Identifier id=Identifier.parse(row[0]);
                        String path=row[0].substring("minecraft:".length());
                        boolean trapdoor=path.contains("_trapdoor");
                        if(!Boolean.parseBoolean(System.getProperty(trapdoor?"htc.preciseTrapdoors":"htc.preciseDoors","true"))) {
                            skipped++;continue;
                        }
                        if(!result.containsKey(id)) {skipped++;continue;}
                        // Não sobrescreve o modelo folha se um resource pack mudou seu JSON.
                        var original=resources.getResource(Identifier.parse("minecraft:models/"+path+".json"));
                        if(original.isEmpty()) {skipped++;continue;}
                        String digest;
                        try(var in=original.get().open()) {
                            digest=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(in.readAllBytes()));
                        }
                        if(!digest.equals(row[2])) {skipped++;continue;}
                        try(var json=PanelModelOverrides.class.getResourceAsStream("/"+row[1])) {
                            if(json==null) throw new IllegalStateException("JSON interno ausente");
                            try(var modelReader=new InputStreamReader(json,StandardCharsets.UTF_8)) {
                                CuboidModel replacement=CuboidModel.fromStream(modelReader);
                                if(replacement==null) throw new IllegalStateException("Modelo vazio");
                                result.put(id,replacement);
                                applied++;
                            }
                        }
                    } catch(Exception e) {
                        failed++;
                        LOG.warning("HTC: modelo interno ignorado: "+row[0]+": "+e);
                    }
                }
            }
        } catch(Exception e) {
            LOG.warning("HTC: não foi possível carregar o índice de painéis: "+e);
            return models;
        }
        LOG.info("HTC: faces internas — "+applied+" modelos aplicados, "+skipped+" preservados, "+failed+" falhas.");
        return applied==0?models:Map.copyOf(result);
    }
}
