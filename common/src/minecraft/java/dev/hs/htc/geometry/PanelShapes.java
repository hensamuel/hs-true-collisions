package dev.hs.htc.geometry;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Geometria pré-gerada: mesmos dados no cliente e no servidor dedicado. */
public final class PanelShapes {
    private static final Logger LOG = Logger.getLogger("HTC");
    private static final boolean DOORS = Boolean.parseBoolean(System.getProperty("htc.preciseDoors","true"));
    private static final boolean TRAPDOORS = Boolean.parseBoolean(System.getProperty("htc.preciseTrapdoors","true"));
    private record Entry(AABB envelope,VoxelShape shape) {}
    private static final Map<String,Entry> DATA = load();
    private static final Map<BlockState,Entry> CACHE = new ConcurrentHashMap<>();
    private PanelShapes() {}

    private static VoxelShape box(String value) {
        String[] parts=value.split(",",-1);
        if(parts.length!=6) throw new IllegalArgumentException("Caixa inválida");
        int[] a=new int[6];
        for(int i=0;i<6;i++) {
            a[i]=Integer.parseInt(parts[i]);
            if(a[i]<0 || a[i]>16) throw new IllegalArgumentException("Limite inválido");
        }
        if(a[0]>=a[3] || a[1]>=a[4] || a[2]>=a[5]) throw new IllegalArgumentException("Caixa vazia");
        return Shapes.box(a[0]/16d,a[1]/16d,a[2]/16d,a[3]/16d,a[4]/16d,a[5]/16d);
    }

    private static Map<String,Entry> load() {
        var stream=PanelShapes.class.getResourceAsStream("/htc/panel-shapes.txt");
        if(stream==null) {
            LOG.warning("HTC: geometria de painéis ausente; portas e alçapões vanilla.");
            return Map.of();
        }
        Map<String,Entry> result=new HashMap<>();
        try(var reader=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8))) {
            String line;
            while((line=reader.readLine())!=null) {
                if(line.isBlank() || line.startsWith("#")) continue;
                String[] fields=line.split("\\|",-1);
                if(fields.length!=4 || !fields[0].startsWith("minecraft:"))
                    throw new IllegalArgumentException("Linha de geometria inválida");
                AABB envelope=box(fields[2]).bounds();
                VoxelShape shape=Shapes.empty();
                for(String value:fields[3].split(";")) {
                    VoxelShape piece=box(value);
                    AABB p=piece.bounds();
                    if(p.minX<envelope.minX || p.minY<envelope.minY || p.minZ<envelope.minZ ||
                       p.maxX>envelope.maxX || p.maxY>envelope.maxY || p.maxZ>envelope.maxZ)
                        throw new IllegalArgumentException("Parte fora do painel");
                    shape=Shapes.or(shape,piece);
                }
                if(shape.isEmpty() || result.put(fields[0]+"|"+fields[1],new Entry(envelope,shape))!=null)
                    throw new IllegalArgumentException("Painel vazio ou duplicado");
            }
            LOG.info("HTC: "+result.size()+" formas de painéis carregadas.");
            return Map.copyOf(result);
        } catch(Exception e) {
            LOG.warning("HTC: falha na geometria de painéis; fallback vanilla: "+e);
            return Map.of();
        }
    }

    private static <T extends Comparable<T>> String propertyValue(BlockState state,Property<T> property) {
        return property.getName(state.getValue(property));
    }

    private static Entry lookup(BlockState state) {
        var id=BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if(id==null || !id.toString().startsWith("minecraft:")) return null;
        Map<String,String> props=new TreeMap<>();
        for(Property<?> p:state.getProperties()) {
            String name=p.getName();
            if(!name.equals("powered") && !name.equals("waterlogged"))
                props.put(name,propertyValue(state,p));
        }
        String key=String.join(",",props.entrySet().stream().map(e->e.getKey()+"="+e.getValue()).toList());
        return DATA.get(id.toString()+"|"+key);
    }

    public static VoxelShape refine(BlockState state,VoxelShape original) {
        Class<?> type=state.getBlock().getClass();
        if(DATA.isEmpty() || original.isEmpty() ||
            !((DOORS && type==DoorBlock.class)||(TRAPDOORS && type==TrapDoorBlock.class))) return original;
        Entry entry=CACHE.computeIfAbsent(state,PanelShapes::lookup);
        // Verifica posição e espessura do painel contra o contorno do jogo.
        // Se um modelo divergir, nunca substitui a colisão por uma forma deslocada.
        if(entry==null || !entry.envelope().equals(original.bounds())) return original;
        return entry.shape();
    }
}
