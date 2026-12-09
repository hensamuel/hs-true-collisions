package dev.hs.htc.geometry;

import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;

/** Fallback autoritativo aproximado. Nunca importa classes de renderização. */
public final class PlayerHitboxes {
    private PlayerHitboxes(){}
    public static final boolean ENABLED=MobHitboxes.ENABLED &&
        Boolean.parseBoolean(System.getProperty("htc.precisePlayers","true"));
    private static final boolean PROFILE=Boolean.parseBoolean(System.getProperty("htc.playerCombatProfile","true"));

    public static boolean eligible(Player player) {
        return ENABLED&&player.isAlive()&&!player.isSpectator();
    }
    public static MobHitboxes.Snapshot snapshot(Player player) {
        if(!eligible(player)||!PROFILE||player.isPassenger()||player.isUsingItem()||
            player.getSwingAnimation(1f)>0||player.getSwimAmount(1f)>0) return null;
        // As animações de uso de itens/poses de mãos ocupadas podem modificar
        // os braços. Mantém vanilla enquanto não há reprodução autoritativa.
        if(!player.getMainHandItem().isEmpty()||!player.getOffhandItem().isEmpty()) return null;
        Pose stance=player.getPose();
        if(stance!=Pose.STANDING&&stance!=Pose.CROUCHING) return null;
        double scale=player.getScale()*PlayerGeometry.MODEL_SCALE;
        if(!(scale>0)||!Double.isFinite(scale)) return null;
        var pose=new MobGeometry.Pose(Math.toRadians(player.getPreciseBodyRotation(1f)),
            Math.toRadians(player.getYHeadRot()),Math.toRadians(player.getXRot()),
            player.walkAnimation.position(),player.walkAnimation.speed(),false);
        // Não depende de skin, nem confia em uma escolha slim fornecida pelo cliente.
        // O servidor usa o perfil largo conservador; o renderer extrai o slim real.
        return new MobHitboxes.Snapshot(pose,RenderedMobGeometry.point(player.position()),scale,
            PlayerGeometry.parts(pose,false,stance==Pose.CROUCHING));
    }
}
