package com.elementalbending.client;

import com.elementalbending.common.AnimType;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.util.Mth;

import java.util.EnumMap;
import java.util.Map;

/**
 * Poses del jugador por fotogramas clave. Cada fila:
 * { t(0..1), brazoDer.x, brazoDer.z, brazoDer.y, brazoIzq.x, brazoIzq.z, brazoIzq.y,
 *   cuerpo.y(giro), cuerpo.x(inclinacion), piernaDer.x, piernaIzq.x, cabeza.x(extra) }
 * Angulos en radianes. brazo.x negativo = brazo hacia delante; z positivo (der) / negativo (izq) = hacia fuera.
 * Pierna.x negativo = pierna hacia delante. Retoca los numeros a tu gusto.
 */
public final class PlayerPoses {
    private static final Map<AnimType, float[][]> KEYS = new EnumMap<>(AnimType.class);

    private static float[] r(double... v) {
        float[] o = new float[v.length];
        for (int i = 0; i < v.length; i++) o[i] = (float) v[i];
        return o;
    }

    private static final float[] IDLE = r(0, 0, .1, 0, 0, -.1, 0, 0, 0, 0, 0, 0);

    static {
        KEYS.put(AnimType.PUSH, new float[][]{IDLE,
                r(.3, .6, .2, -.3, .6, -.2, .3, 0, .05, .3, -.4, 0),
                r(.5, -1.55, .05, 0, -1.55, -.05, 0, 0, .1, -.4, .3, 0),
                r(1, -1.55, .05, 0, -1.55, -.05, 0, 0, .1, -.4, .3, 0)});

        KEYS.put(AnimType.PUNCH, new float[][]{IDLE,
                r(.3, .9, .3, 0, -1.0, -.3, .4, .6, .05, .4, -.4, 0),
                r(.5, -1.57, .05, -.1, -.5, -.4, .2, -.5, .1, -.5, .4, 0),
                r(1, -1.57, .05, -.1, -.5, -.4, .2, -.5, .1, -.5, .4, 0)});

        KEYS.put(AnimType.THROW, new float[][]{IDLE,
                r(.35, 2.4, .2, 0, -1.2, -.3, .2, .4, -.15, .3, -.3, -.1),
                r(.6, -1.9, .1, 0, .3, -.2, 0, -.4, .2, -.4, .3, .1),
                r(1, -1.9, .1, 0, .3, -.2, 0, -.4, .2, -.4, .3, .1)});

        KEYS.put(AnimType.RAISE, new float[][]{IDLE,
                r(.3, .5, .3, 0, .5, -.3, 0, 0, .35, -.2, -.2, 0),
                r(.6, -1.3, .2, 0, -1.3, -.2, 0, 0, 0, 0, 0, -.1),
                r(1, -3.0, .25, 0, -3.0, -.25, 0, 0, -.1, 0, 0, -.25)});

        KEYS.put(AnimType.STOMP, new float[][]{IDLE,
                r(.3, -.6, .8, 0, -.6, -.8, 0, 0, 0, -1.3, 0, 0),
                r(.45, -.4, .9, 0, -.4, -.9, 0, 0, .1, .1, 0, 0),
                r(.7, .2, .5, 0, .2, -.5, 0, 0, .15, 0, 0, .1),
                r(1, .2, .5, 0, .2, -.5, 0, 0, .15, 0, 0, .1)});

        KEYS.put(AnimType.KICK, new float[][]{IDLE,
                r(.3, .3, .9, 0, .3, -.9, 0, 0, -.1, .6, 0, 0),
                r(.5, 0, 1.3, 0, 0, -1.3, 0, 0, -.25, -1.7, .2, 0),
                r(.8, 0, 1.3, 0, 0, -1.3, 0, 0, -.25, -1.7, .2, 0),
                r(1, 0, 1.3, 0, 0, -1.3, 0, 0, -.25, -1.7, .2, 0)});

        KEYS.put(AnimType.SWEEP, new float[][]{IDLE,
                r(.25, -1.45, .2, .9, -1.0, -.6, -.3, .5, 0, .2, -.2, 0),
                r(.6, -1.45, .2, -.9, -.6, -.8, 0, -.5, 0, -.2, .3, 0),
                r(1, -1.45, .2, -.9, -.6, -.8, 0, -.5, 0, -.2, .3, 0)});

        KEYS.put(AnimType.SPIN, new float[][]{IDLE,
                r(.2, 0, 1.5, 0, 0, -1.5, 0, 0, 0, 0, 0, 0),
                r(.8, 0, 1.5, 0, 0, -1.5, 0, 0, 0, 0, 0, 0),
                r(1, 0, 1.5, 0, 0, -1.5, 0, 0, 0, 0, 0, 0)});

        KEYS.put(AnimType.SPREAD, new float[][]{IDLE,
                r(.3, -1.2, .1, -1.0, -1.2, -.1, 1.0, 0, .05, -.1, .1, 0),
                r(.55, -.1, 1.6, 0, -.1, -1.6, 0, 0, -.1, .1, -.1, -.2),
                r(1, -.1, 1.6, 0, -.1, -1.6, 0, 0, -.1, .1, -.1, -.2)});

        KEYS.put(AnimType.WHIP, new float[][]{IDLE,
                r(.3, -2.7, .3, 0, 0, -.7, 0, .3, -.2, .2, -.2, -.15),
                r(.5, -1.5, .1, -.4, 0, -.8, 0, -.4, .15, -.3, .3, .1),
                r(1, -1.5, .1, -.4, 0, -.8, 0, -.4, .15, -.3, .3, .1)});

        KEYS.put(AnimType.SCOOP, new float[][]{IDLE,
                r(.3, .6, .2, 0, .6, -.2, 0, 0, .4, -.3, -.3, .1),
                r(.7, -1.7, .1, 0, -1.7, -.1, 0, 0, -.1, 0, 0, -.1),
                r(1, -1.7, .1, 0, -1.7, -.1, 0, 0, -.1, 0, 0, -.1)});

        KEYS.put(AnimType.CIRCLE, new float[][]{IDLE,
                r(.2, -1.1, .5, -.3, -1.1, -.5, .3, 0, 0, 0, 0, 0),
                r(.4, -1.3, 0, .3, -1.3, 0, -.3, .1, 0, 0, 0, 0),
                r(.6, -1.1, .5, -.3, -1.1, -.5, .3, -.1, 0, 0, 0, 0),
                r(.8, -1.3, 0, .3, -1.3, 0, -.3, .1, 0, 0, 0, 0),
                r(1, -1.1, .5, -.3, -1.1, -.5, .3, 0, 0, 0, 0, 0)});

        KEYS.put(AnimType.FLEX, new float[][]{IDLE,
                r(.3, 0, 1.1, 0, 0, -1.1, 0, 0, 0, -.1, .1, 0),
                r(.6, -1.4, .2, -1.1, -1.4, -.2, 1.1, 0, .1, -.2, .2, .1),
                r(1, -1.4, .2, -1.1, -1.4, -.2, 1.1, 0, .1, -.2, .2, .1)});

        KEYS.put(AnimType.LEAP, new float[][]{IDLE,
                r(.3, .7, .2, 0, .7, -.2, 0, 0, .45, -.3, -.3, .15),
                r(.55, -2.8, .3, 0, -2.8, -.3, 0, 0, -.15, -.2, .2, -.3),
                r(1, -2.8, .3, 0, -2.8, -.3, 0, 0, -.15, -.2, .2, -.3)});
    }

    private PlayerPoses() {}

    private static float[] sample(float[][] keys, float t) {
        int i = 0;
        while (i < keys.length - 2 && t > keys[i + 1][0]) i++;
        float[] a = keys[i], b = keys[i + 1];
        float span = b[0] - a[0];
        float f = span <= 0 ? 1 : Mth.clamp((t - a[0]) / span, 0, 1);
        f = f * f * (3 - 2 * f);
        float[] out = new float[12];
        for (int c = 1; c < 12; c++) out[c] = Mth.lerp(f, a[c], b[c]);
        return out;
    }

    /** Mezcla la pose vanilla con la pose de la animacion (suave al entrar y al salir). */
    public static void apply(PlayerModel<?> m, AnimType type, float t) {
        t = Mth.clamp(t, 0, 1);
        float w = Mth.clamp(Math.min(t, 1 - t) / 0.18f, 0, 1);
        w = w * w * (3 - 2 * w);
        float[] k = sample(KEYS.get(type), t);

        m.rightArm.xRot = Mth.lerp(w, m.rightArm.xRot, k[1]);
        m.rightArm.zRot = Mth.lerp(w, m.rightArm.zRot, k[2]);
        m.rightArm.yRot = Mth.lerp(w, m.rightArm.yRot, k[3]);
        m.leftArm.xRot = Mth.lerp(w, m.leftArm.xRot, k[4]);
        m.leftArm.zRot = Mth.lerp(w, m.leftArm.zRot, k[5]);
        m.leftArm.yRot = Mth.lerp(w, m.leftArm.yRot, k[6]);
        m.body.yRot = Mth.lerp(w, m.body.yRot, k[7]);
        m.body.xRot = Mth.lerp(w, m.body.xRot, k[8]);
        m.rightLeg.xRot = Mth.lerp(w, m.rightLeg.xRot, k[9]);
        m.leftLeg.xRot = Mth.lerp(w, m.leftLeg.xRot, k[10]);
        m.head.xRot += k[11] * w;
    }
}
