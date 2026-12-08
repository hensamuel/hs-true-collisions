package dev.hs.htc.geometry;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Seleção de vegetação; não altera colisão, escalada ou interação com entidades. */
public final class PlantShapes {
    private static final Logger LOG=Logger.getLogger("HTC");
    private static final boolean ENABLED=Boolean.parseBoolean(System.getProperty("htc.precisePlants","true"));
    private record Rule(Map<String,String> when,VoxelShape shape){}
    private static final Map<String,List<Rule>> DATA=load();
    private static final Map<BlockState,Optional<VoxelShape>> CACHE=new ConcurrentHashMap<>();
    private PlantShapes(){}
    private static final ThreadLocal<Boolean> VANILLA_OUTLINE=new ThreadLocal<>();
    /** Partículas de quebra usam a forma original, não uma emissão por microcaixa. */
    public static VoxelShape vanillaOutline(java.util.function.Supplier<VoxelShape> original) {
        Boolean previous=VANILLA_OUTLINE.get();
        VANILLA_OUTLINE.set(true);
        try {return original.get();}
        finally {if(previous==null) VANILLA_OUTLINE.remove();else VANILLA_OUTLINE.set(previous);}
    }
    private static Map<String,List<Rule>> load() {
        if(!ENABLED) return Map.of();
        try(var stream=PlantShapes.class.getResourceAsStream("/htc/plant-shapes.txt")) {
            if(stream==null) {LOG.warning("HTC: geometria de vegetação ausente.");return Map.of();}
            Map<String,List<Rule>> result=new HashMap<>();
            try(var reader=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8))) {
                String line;
                while((line=reader.readLine())!=null) {
                    if(line.isBlank()||line.startsWith("#")) continue;
                    String[] fields=line.split("\\|",-1);
                    if(fields.length!=3||!fields[0].startsWith("minecraft:")||fields[0].endsWith("_leaves"))
                        throw new IllegalArgumentException("Regra de vegetação inválida");
                    Map<String,String> conditions=new HashMap<>();
                    if(!fields[1].isEmpty()) for(String condition:fields[1].split(",")) {
                        String[] kv=condition.split("=",-1);
                        if(kv.length!=2||kv[0].isEmpty()||kv[1].isEmpty()||conditions.put(kv[0],kv[1])!=null)
                            throw new IllegalArgumentException("Condição inválida");
                    }
                    VoxelShape shape=Shapes.empty();
                    String[] boxes=fields[2].split(";");
                    if(boxes.length>512) throw new IllegalArgumentException("Limite de caixas");
                    for(String box:boxes) {
                        String[] parts=box.split(",");
                        if(parts.length!=6) throw new IllegalArgumentException("Caixa inválida");
                        int[] a=new int[6];
                        for(int i=0;i<6;i++) {
                            a[i]=Integer.parseInt(parts[i]);
                            if(a[i]<0||a[i]>32) throw new IllegalArgumentException("Limites inválidos");
                        }
                        if(a[0]>=a[3]||a[1]>=a[4]||a[2]>=a[5]) throw new IllegalArgumentException("Caixa vazia");
                        shape=Shapes.or(shape,Shapes.box(a[0]/32d,a[1]/32d,a[2]/32d,a[3]/32d,a[4]/32d,a[5]/32d));
                    }
                    if(shape.isEmpty()) throw new IllegalArgumentException("Geometria vazia");
                    result.computeIfAbsent(fields[0],k->new ArrayList<>()).add(new Rule(Map.copyOf(conditions),shape));
                }
            }
            result.replaceAll((k,v)->List.copyOf(v));
            LOG.info("HTC: seleção de vegetação carregada para "+result.size()+" blocos.");
            return Map.copyOf(result);
        } catch(Exception e) {
            LOG.warning("HTC: vegetação vanilla (falha nos dados): "+e);
            return Map.of();
        }
    }
    private static <T extends Comparable<T>> String value(BlockState state,Property<T> prop) {
        return prop.getName(state.getValue(prop));
    }
    private static Optional<VoxelShape> lookup(BlockState state,List<Rule> rules) {
        Map<String,String> props=new HashMap<>();
        for(Property<?> p:state.getProperties()) props.put(p.getName(),value(state,p));
        VoxelShape shape=Shapes.empty();
        for(Rule rule:rules) if(rule.when().entrySet().stream().allMatch(e->e.getValue().equals(props.get(e.getKey()))))
            shape=Shapes.or(shape,rule.shape());
        return shape.isEmpty()?Optional.empty():Optional.of(shape);
    }
    public static VoxelShape refine(BlockState state,BlockPos pos,VoxelShape original) {
        if(DATA.isEmpty()||original.isEmpty()||Boolean.TRUE.equals(VANILLA_OUTLINE.get())) return original;
        var cached=CACHE.get(state);
        if(cached==null) {
            var id=BuiltInRegistries.BLOCK.getKey(state.getBlock());
            if(id==null) return original;
            List<Rule> rules=DATA.get(id.toString());
            cached=CACHE.computeIfAbsent(state,s->rules==null?Optional.empty():lookup(s,rules));
        }
        if(cached.isEmpty()) return original;
        var offset=state.getOffset(pos);
        return offset.x==0&&offset.y==0&&offset.z==0?cached.get():cached.get().move(offset.x,offset.y,offset.z);
    }
}
