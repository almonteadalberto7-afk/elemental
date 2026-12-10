package com.elementalbending.client;

import com.mojang.logging.LogUtils;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.model.geom.ModelPart;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * Modelo de jugador que aplica las poses de bending despues de la animacion vanilla.
 * Se instala en los PlayerRenderer "default" y "slim" sustituyendo su campo "model" por reflexion
 * (asi no hace falta Mixin ni librerias externas).
 */
public class BendingPlayerModel extends PlayerModel<AbstractClientPlayer> {

    public BendingPlayerModel(ModelPart root, boolean slim) {
        super(root, slim);
    }

    @Override
    public void setupAnim(AbstractClientPlayer p, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(p, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        ClientAnimations.Active a = ClientAnimations.get(p);
        if (a == null) return;

        PlayerPoses.apply(this, a.type, a.progress(p));

        // re-sincronizar la capa exterior de la skin
        hat.copyFrom(head);
        jacket.copyFrom(body);
        leftSleeve.copyFrom(leftArm);
        rightSleeve.copyFrom(rightArm);
        leftPants.copyFrom(leftLeg);
        rightPants.copyFrom(rightLeg);
    }

    public static void install(LivingEntityRenderer<?, ?> renderer, EntityModel<?> model) {
        for (Field f : LivingEntityRenderer.class.getDeclaredFields()) {
            if (!Modifier.isStatic(f.getModifiers()) && EntityModel.class.isAssignableFrom(f.getType())) {
                try {
                    f.setAccessible(true);
                    f.set(renderer, model);
                    return;
                } catch (ReflectiveOperationException ex) {
                    LogUtils.getLogger().error("No se pudo instalar el modelo de bending", ex);
                }
            }
        }
    }
}
