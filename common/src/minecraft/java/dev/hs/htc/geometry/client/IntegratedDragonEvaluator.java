package dev.hs.htc.geometry.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.hs.htc.geometry.AffineVolume;
import dev.hs.htc.geometry.DragonHitboxes;
import dev.hs.htc.geometry.MobGeometry.Point;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.logging.Logger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.monster.dragon.EnderDragonModel;
import net.minecraft.client.renderer.entity.state.EnderDragonRenderState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import net.minecraft.world.level.levelgen.Heightmap;

/** Usa a animação vanilla com dados da entidade no próprio mundo.
 * Esta classe existe apenas no ambiente físico cliente (incluindo servidor integrado).
 * Não consulta o cache renderizado, não envia pacotes e não faz chamadas de desenho.
 */
public final class IntegratedDragonEvaluator implements DragonHitboxes.ModelEvaluator {
    private static final Logger LOG=Logger.getLogger("HTC");
    private final EnderDragonModel model;
    private final Map<EnderDragon,Sample> cache=new WeakHashMap<>();
    private boolean failed;
    private boolean loggedClient;
    private boolean loggedServer;
    private record Sample(int tick,List<AffineVolume> volumes) {}
    public IntegratedDragonEvaluator() {
        model=new EnderDragonModel(EnderDragonModel.createBodyLayer().bakeRoot());
    }
    @Override public synchronized List<AffineVolume> evaluate(EnderDragon dragon) {
        if(failed) return List.of();
        Minecraft mc=Minecraft.getInstance();
        if(mc==null||!mc.hasSingleplayerServer()) return List.of();
        // Somente a instância real do servidor integrado, ou seu mundo cliente local.
        // Não ativa o combate refinado em um servidor remoto sem negociação.
        if(dragon.level() instanceof ServerLevel level && level.getServer()!=mc.getSingleplayerServer())
            return List.of();
        if(dragon.level().isClientSide() && dragon.level()!=mc.level) return List.of();
        Sample previous=cache.get(dragon);
        if(previous!=null&&previous.tick()==dragon.tickCount) return previous.volumes();
        try {
            var state=new EnderDragonRenderState();
            state.partialTicks=1f;
            state.ageInTicks=dragon.tickCount;
            state.flapTime=dragon.flapTime;
            state.deathTime=dragon.dragonDeathTime;
            state.hasRedOverlay=dragon.hurtTime>0;
            state.flightHistory.copyFrom(dragon.flightHistory);
            var phase=dragon.getPhaseManager().getCurrentPhase();
            state.isLandingOrTakingOff=phase==EnderDragonPhase.LANDING||phase==EnderDragonPhase.TAKEOFF;
            state.isSitting=phase.isSitting();
            if(state.isLandingOrTakingOff) {
                var podium=EnderDragonFight.getPodiumLocation(dragon.getFightOrigin());
                var top=dragon.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,podium);
                state.distanceToEgg=top.distToCenterSqr(dragon.position());
            }
            // Transformação global do EnderDragonRenderer 26.3, sem câmera.
            var stack=new PoseStack();
            stack.rotateDegrees(Axis.YP,-state.getHistoricalPos(7).yRot());
            stack.rotateDegrees(Axis.XP,(float)(state.getHistoricalPos(5).y()-state.getHistoricalPos(10).y())*10f);
            stack.translate(0f,0f,1f);
            stack.scale(-1f,-1f,1f);
            stack.translate(0f,-1.501f,0f);
            List<AffineVolume> volumes=RenderedModelCapture.evaluate(model,state,stack,new Point(0,0,0),true);
            cache.put(dragon,new Sample(dragon.tickCount,volumes));
            if(!volumes.isEmpty()) {
                if(dragon.level().isClientSide()&&!loggedClient) {
                    loggedClient=true;
                    LOG.info("HTC: avaliador do dragão ativo no cliente local ("+volumes.size()+" volumes).");
                } else if(!dragon.level().isClientSide()&&!loggedServer) {
                    loggedServer=true;
                    LOG.info("HTC: avaliador de combate do dragão ativo no servidor integrado ("+volumes.size()+" volumes).");
                }
            }
            return volumes;
        } catch(RuntimeException | LinkageError e) {
            failed=true;
            cache.clear();
            LOG.warning("HTC: avaliação do dragão indisponível, mantendo combate vanilla: "+e);
            return List.of();
        }
    }
}
