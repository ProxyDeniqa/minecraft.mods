package com.proxydeniqa.heaventails.client;

import com.proxydeniqa.heaventails.FlightTuning;
import com.proxydeniqa.heaventails.Hovering;
import com.proxydeniqa.heaventails.WingAbilities;
import com.proxydeniqa.heaventails.race.Race;
import com.proxydeniqa.heaventails.race.Races;
import com.proxydeniqa.heaventails.race.Rank;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** Плавное состояние крыльев одного игрока на клиенте. */
public class WingState {
    private float open;
    private float openOld;
    private float power;
    private float powerOld;
    private float hover;
    private float hoverOld;
    private int flapAge;
    private boolean flapping;
    private float beat;
    private float beatOld;
    private float climb;
    private float wrap;
    private float wrapOld;
    private float flash;
    private float flashOld;
    /** Идущее действие: -1 = нет, иначе номер тика. */
    private int actionTick = -1;
    private boolean actionIsWave;
    private boolean flourish;
    /** Насколько крылья выросли из спины, 0..1, и чьи они сейчас. */
    private float grown;
    private float grownOld;
    private Race kind = Race.HUMAN;
    private float size = 0.7F;
    private float sizeOld = 0.7F;

    /** Начинает новый взмах с верхней точки. */
    public void startFlap() {
        flapping = true;
        flapAge = -1; // ближайший tick() поставит 0
    }

    /** @param wave true = волна, false = взлёт */
    public void startAction(boolean wave) {
        actionIsWave = wave;
        flourish = false;
        actionTick = 0;
    }

    /** Торжественный взмах без прыжка. */
    public void startFlourish() {
        startAction(false);
        flourish = true;
    }

    public Race kind() {
        return kind;
    }

    /** Размер крыльев с учётом ранга и того, как далеко они выросли. */
    public float size(float partialTick) {
        float g = Mth.lerp(partialTick, grownOld, grown);
        float full = Mth.lerp(partialTick, sizeOld, size);
        // Сложенные крылья не длиннее роста, иначе кончики уйдут в землю.
        full = Mth.lerp(Mth.lerp(partialTick, openOld, open), Math.min(1, full), full);
        return g * g * (3 - 2 * g) * full;
    }

    /** Крылья ярко вспыхивают, приняв удар. */
    public void flash() {
        flash = 1;
        flashOld = 1;
    }

    /** @return true, если в парении начался новый взмах */
    public boolean tick(Player player) {
        openOld = open;
        powerOld = power;
        hoverOld = hover;
        beatOld = beat;
        boolean hovering = Hovering.isHovering(player);
        ClientRaces.Wish wish = ClientRaces.wish(player);
        grownOld = grown;
        sizeOld = size;
        // Чужие крылья сначала уходят в спину, потом растут новые.
        if (wish.race() != kind && grown == 0) {
            kind = wish.race();
        }
        boolean grow = wish.shown() && wish.race() == kind && kind != Race.HUMAN;
        grown = Mth.clamp(grown + (grow ? wish.cocoon() ? 0.03F : 0.09F : -0.11F), 0, 1);
        size += (Rank.wingSize(Races.rank(player)) - size) * 0.08F;
        boolean shielding = WingAbilities.isShielding(player) || wish.cocoon();
        wrapOld = wrap;
        wrap += ((shielding ? 1 : 0) - wrap) * 0.38F;
        flashOld = flash;
        flash *= 0.7F;
        if (actionTick >= 0) {
            if (++actionTick > WingPose.ACTION_TICKS) {
                actionTick = -1;
            } else {
                ClientAbilities.onActionTick(player, actionIsWave, flourish, actionTick);
            }
        }
        boolean busy = actionTick >= 0;
        open += ((busy ? 1 : targetOpen(player, hovering)) - open) * (busy ? 0.45F : 0.22F);
        hover += ((hovering ? 1 : 0) - hover) * 0.25F;
        if (flapping && ++flapAge >= FlightTuning.FLAP_TICKS) {
            flapping = false;
            flapAge = 0;
        }
        power += ((flapping ? 1 : 0) - power) * (flapping ? 0.45F : 0.2F);
        if (!hovering && hover < 0.02F) {
            beat = 0;
            beatOld = 0;
            return false;
        }
        // Вверх машем чаще, вниз реже.
        climb += ((float) (player.getY() - player.yo) - climb) * 0.2F;
        float tempo = 1 + Mth.clamp(climb * 2.2F, -0.3F, 0.45F);
        beat += tempo / FlightTuning.HOVER_FLAP_TICKS;
        if (beat >= 1) {
            beat -= 1;
            beatOld -= 1;
            return hovering;
        }
        return false;
    }

    private static float targetOpen(Player player, boolean hovering) {
        if (hovering) {
            return 1.0F;
        }
        if (player.isFallFlying()) {
            return player.getXRot() > 50 ? 0.7F : 1.0F; // в пике крылья прижимаются
        }
        if (player.getAbilities().flying) {
            return 0.9F;
        }
        if (!player.onGround() && !player.isInWater() && player.getY() - player.yo < -0.35) {
            return 0.75F;
        }
        return player.isSprinting() ? 0.15F : 0.0F;
    }

    /** Положение внутри взмаха в парении, 0..1. */
    public float beat(float partialTick) {
        float value = Mth.lerp(partialTick, beatOld, beat);
        return value < 0 ? value + 1 : value;
    }

    public float hover(float partialTick) {
        return Mth.lerp(partialTick, hoverOld, hover);
    }

    /** Сила света в кончиках перьев, 0..1: спокойно тлеют, при взмахе вспыхивают. */
    public float radiance(float partialTick) {
        float effort = Math.max(Mth.lerp(partialTick, powerOld, power), hover(partialTick) * 0.4F);
        return 0.55F + 0.45F * effort;
    }

    /** Вспышка всего крыла после удара по щиту, 0..1. */
    public float flash(float partialTick) {
        return Mth.lerp(partialTick, flashOld, flash);
    }

    public float wrap(float partialTick) {
        return Mth.lerp(partialTick, wrapOld, wrap);
    }

    /** Хлопок: 1 = крылья отведены назад, -1 = сведены впереди. */
    public float gust(float partialTick) {
        return actionTick >= 0 && actionIsWave ? WingPose.gust(actionTick + partialTick) : 0;
    }

    private float heave(float partialTick) {
        return actionTick >= 0 && !actionIsWave ? WingPose.heave(actionTick + partialTick) : 0;
    }

    public WingPose pose(float partialTick, float age) {
        float hovering = hover(partialTick);
        float phase = hovering > 0.02F && !flapping ? beat(partialTick)
                : flapping && flapAge >= 0 ? (flapAge + partialTick) / FlightTuning.FLAP_TICKS : 0;
        return WingPose.of(Mth.lerp(partialTick, openOld, open), Mth.lerp(partialTick, powerOld, power),
                phase, age, hovering, wrap(partialTick), gust(partialTick), heave(partialTick));
    }
}
