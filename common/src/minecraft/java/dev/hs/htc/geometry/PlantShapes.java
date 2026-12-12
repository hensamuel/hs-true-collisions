package dev.hs.htc.geometry;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.WeakHashMap;
import dev.hs.htc.geometry.MobGeometry.Point;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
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
    private record Rule(Map<String,String> when,VoxelShape shape,List<BlockSurface> surfaces){}
    private record Selection(VoxelShape shape,List<BlockSurface> surfaces){}
    public record Exact(List<BlockSurface> surfaces,Vec3 offset,Point viewer){}
    private static final Map<VoxelShape,Exact> EXACT=Collections.synchronizedMap(new WeakHashMap<>());
    private static final boolean EXACT_ENABLED=Boolean.parseBoolean(System.getProperty("htc.exactBlockRay","true"));
    private static final Map<String,List<Rule>> DATA=load();
    private static final Map<BlockState,Optional<Selection>> CACHE=new ConcurrentHashMap<>();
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
            var invalid=new java.util.HashSet<String>();
            try(var reader=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8))) {
                String line;
                while((line=reader.readLine())!=null) {
                    if(line.isBlank()||line.startsWith("#")) continue;
                    String[] fields=line.split("\\|",-1);
                    String block=fields[0];
                    if(invalid.contains(block)) continue;
                    try {
                    if(fields.length!=4||!fields[0].startsWith("minecraft:")||fields[0].endsWith("_leaves"))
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
                    List<BlockSurface> surfaces=new ArrayList<>();
                    if(!fields[3].equals("-")) {
                        String[] faces=fields[3].split(";");
                        if(faces.length>384) throw new IllegalArgumentException("Limite de faces");
                        for(String face:faces) surfaces.add(BlockSurface.parse(face));
                    }
                    result.computeIfAbsent(fields[0],k->new ArrayList<>()).add(new Rule(Map.copyOf(conditions),shape,List.copyOf(surfaces)));
                    } catch(RuntimeException malformed) {
                        // Uma regra inválida não desativa os demais blocos.
                        invalid.add(block);
                        result.remove(block);
                        LOG.warning("HTC: seleção vanilla para "+block+" (dados inválidos): "+malformed);
                    }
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
    private static Optional<Selection> lookup(BlockState state,List<Rule> rules) {
        Map<String,String> props=new HashMap<>();
        for(Property<?> p:state.getProperties()) props.put(p.getName(),value(state,p));
        VoxelShape shape=Shapes.empty();
        List<BlockSurface> surfaces=new ArrayList<>();
        boolean exact=true;
        for(Rule rule:rules) if(rule.when().entrySet().stream().allMatch(e->e.getValue().equals(props.get(e.getKey())))) {
            shape=Shapes.or(shape,rule.shape());
            if(rule.surfaces().isEmpty()) exact=false;
            else surfaces.addAll(rule.surfaces());
        }
        return shape.isEmpty()?Optional.empty():Optional.of(new Selection(shape,exact?BlockSurface.merge(surfaces):List.of()));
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
        Selection selection=cached.get();
        boolean exact=EXACT_ENABLED&&!selection.surfaces().isEmpty();
        // A forma exata pertence a uma consulta, inclusive quando offset=0.
        // Não reutilizar a forma do cache entre servidor, raycast e contorno.
        VoxelShape shape=exact||offset.x!=0||offset.y!=0||offset.z!=0
            ?selection.shape().move(offset.x,offset.y,offset.z):selection.shape();
        if(exact && shape!=selection.shape() && shape!=Shapes.block())
            EXACT.put(shape,new Exact(selection.surfaces(),offset,null));
        return shape;
    }
    public static Exact exact(VoxelShape shape) {return EXACT_ENABLED?EXACT.get(shape):null;}
    /** Chamado apenas durante a extração do contorno cliente, com a câmera real. */
    public static void outlineViewer(VoxelShape shape,BlockPos pos,Vec3 camera) {
        Exact exact=exact(shape);
        if(exact==null) return;
        Vec3 offset=exact.offset();
        Point viewer=new Point(camera.x-pos.getX()-offset.x,camera.y-pos.getY()-offset.y,camera.z-pos.getZ()-offset.z);
        EXACT.put(shape,new Exact(exact.surfaces(),offset,viewer));
    }
    private record Vertex(long x,long y,long z) implements Comparable<Vertex> {
        static Vertex of(Point p){return new Vertex(Math.round(p.x()*1e7),Math.round(p.y()*1e7),Math.round(p.z()*1e7));}
        public int compareTo(Vertex b) {
            int c=Long.compare(x,b.x);if(c!=0)return c;
            c=Long.compare(y,b.y);return c!=0?c:Long.compare(z,b.z);
        }
    }
    private record Edge(Vertex a,Vertex b) {
        static Edge of(Point a,Point b) {
            Vertex x=Vertex.of(a),y=Vertex.of(b);
            return x.compareTo(y)<=0?new Edge(x,y):new Edge(y,x);
        }
    }
    public static void edges(Exact exact,Shapes.DoubleLineConsumer consumer) {
        Vec3 offset=exact.offset();
        var seen=new java.util.HashSet<Edge>();
        for(BlockSurface face:exact.surfaces()) {
            if(!face.outlineVisible(exact.viewer())) continue;
            face.edges((a,b)->{
                if(seen.add(Edge.of(a,b))) consumer.consume(
                    a.x()+offset.x,a.y()+offset.y,a.z()+offset.z,b.x()+offset.x,b.y()+offset.y,b.z()+offset.z);
            });
        }
    }
    public static BlockHitResult clip(Exact exact,Vec3 from,Vec3 to,BlockPos pos) {
        Vec3 offset=exact.offset();
        Point a=new Point(from.x-pos.getX()-offset.x,from.y-pos.getY()-offset.y,from.z-pos.getZ()-offset.z);
        Point b=new Point(to.x-pos.getX()-offset.x,to.y-pos.getY()-offset.y,to.z-pos.getZ()-offset.z);
        BlockSurface.Hit best=null;
        for(BlockSurface face:exact.surfaces()) {
            BlockSurface.Hit hit=face.intersect(a,b);
            if(hit!=null&&(best==null||hit.fraction()<best.fraction())) best=hit;
        }
        if(best==null) return null;
        Direction side=switch(best.side()) {
            case 0 -> Direction.WEST; case 1 -> Direction.EAST;
            case 2 -> Direction.DOWN; case 3 -> Direction.UP;
            case 4 -> Direction.NORTH; default -> Direction.SOUTH;
        };
        return new BlockHitResult(from.add(to.subtract(from).scale(best.fraction())),side,pos,false);
    }
}
