package com.shouyun.blockshotroulette.client;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import com.shouyun.blockshotroulette.block.RouletteTableBlockEntity;
import com.shouyun.blockshotroulette.game.GamePhase;
import com.shouyun.blockshotroulette.network.TableHudSyncPayload;
import com.shouyun.blockshotroulette.registry.ModDimensions;
import com.shouyun.blockshotroulette.registry.ModSounds;

/**
 * Adaptive Buckshot Roulette BGM manager strictly bound to SoundSource.MASTER (主音量),
 * completely independent of Minecraft's Music volume setting so players with Music=0% still hear full BGM:
 * - Track 1 (General Release): Venue atmosphere, lobby, pre-breach door, kick-door intro, waiver signing
 * - Track 2 (Before Every Load): Active roulette showdown
 * - Track 3 (Before Every Load - RuditheRaven Remix): Death Duel (Stimulant) or low-HP climax (<= 2 HP)
 */
public final class ClientBgmController {
    private enum Track {
        NONE,
        GENERAL_RELEASE,
        BEFORE_EVERY_LOAD,
        BEFORE_EVERY_LOAD_REMIX
    }

    private static final float NORMAL_TARGET_VOLUME = 0.58f;
    private static final float BLACKOUT_DUCK_VOLUME = 0.14f;

    @Nullable
    private static RouletteBgmSoundInstance currentInstance = null;
    private static Track currentTrack = Track.NONE;

    private ClientBgmController() {}

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || ClientCameraController.isReplayPlayback(mc)) {
            stopImmediately(mc);
            return;
        }

        Track desired = resolveDesiredTrack(mc, player);

        // Suppress vanilla Minecraft background music whenever our roulette soundtrack is active
        if (desired != Track.NONE || (currentInstance != null && !currentInstance.isStopped())) {
            mc.getMusicManager().stopPlaying();
        }

        // Clean up finished/stopped sound instance reference
        if (currentInstance != null && (currentInstance.isStopped() || !mc.getSoundManager().isActive(currentInstance))) {
            currentInstance = null;
            currentTrack = Track.NONE;
        }

        if (desired == currentTrack) {
            if (currentInstance != null) {
                currentInstance.setFadingOut(false);
                float blackout = ClientGameState.getBlackoutAlpha();
                float target = blackout > 0.10f ? BLACKOUT_DUCK_VOLUME : NORMAL_TARGET_VOLUME;
                currentInstance.setDesiredVolume(target);
            }
            return;
        }

        // Fade out the old track before switching to the new track (or silence)
        if (currentInstance != null) {
            currentInstance.setFadingOut(true);
            return;
        }

        if (desired != Track.NONE) {
            SoundEvent sound = soundForTrack(desired);
            if (sound != null) {
                RouletteBgmSoundInstance next = new RouletteBgmSoundInstance(sound, NORMAL_TARGET_VOLUME);
                currentInstance = next;
                currentTrack = desired;
                mc.getSoundManager().play(next);
            }
        }
    }

    private static Track resolveDesiredTrack(Minecraft mc, LocalPlayer player) {
        boolean inRouletteDim = ModDimensions.isRouletteDimension(mc.level);
        boolean inCinematic = ClientCameraController.isCinematicViewActive()
                || (mc.screen instanceof PreMatchStimulantScreen);
        TableHudSyncPayload hud = ClientGameState.getHud();
        boolean nearRealTable = hud != null
                && mc.level.getBlockEntity(hud.tablePos()) instanceof RouletteTableBlockEntity
                && player.blockPosition().distSqr(hud.tablePos()) <= 20.0 * 20.0;

        if (!inRouletteDim && !inCinematic && !nearRealTable) {
            return Track.NONE;
        }

        if (hud != null && (inCinematic || nearRealTable)) {
            GamePhase phase = GamePhase.byOrdinal(hud.phaseOrdinal());
            boolean activeMatch = phase != GamePhase.WAITING
                    && phase != GamePhase.INTRO_CUTSCENE
                    && phase != GamePhase.WAIVER_SIGNING
                    && phase != GamePhase.MATCH_OVER;
            if (activeMatch) {
                boolean climax = (hud.seat0Hp() > 0 && hud.seat0Hp() <= 2)
                        || (hud.seat1Hp() > 0 && hud.seat1Hp() <= 2);
                if (hud.deathDuel() || climax) {
                    return Track.BEFORE_EVERY_LOAD_REMIX;
                }
                return Track.BEFORE_EVERY_LOAD;
            }
        }

        return Track.GENERAL_RELEASE;
    }

    @Nullable
    private static SoundEvent soundForTrack(Track track) {
        return switch (track) {
            case GENERAL_RELEASE -> ModSounds.BGM_GENERAL_RELEASE.get();
            case BEFORE_EVERY_LOAD -> ModSounds.BGM_BEFORE_EVERY_LOAD.get();
            case BEFORE_EVERY_LOAD_REMIX -> ModSounds.BGM_BEFORE_EVERY_LOAD_REMIX.get();
            default -> null;
        };
    }

    private static void stopImmediately(Minecraft mc) {
        if (currentInstance != null) {
            mc.getSoundManager().stop(currentInstance);
            currentInstance.forceStop();
            currentInstance = null;
        }
        currentTrack = Track.NONE;
    }

    /**
     * Streaming looping BGM instance bound strictly to SoundSource.MASTER (主音量).
     */
    private static final class RouletteBgmSoundInstance extends AbstractTickableSoundInstance {
        private float desiredVolume;
        private boolean fadingOut = false;

        RouletteBgmSoundInstance(SoundEvent soundEvent, float targetVolume) {
            super(soundEvent, SoundSource.MASTER, SoundInstance.createUnseededRandom());
            this.desiredVolume = targetVolume;
            this.volume = 0.02f;
            this.pitch = 1.0f;
            this.looping = true;
            this.delay = 0;
            this.attenuation = Attenuation.NONE;
            this.relative = true;
            this.x = 0.0;
            this.y = 0.0;
            this.z = 0.0;
        }

        void setDesiredVolume(float targetVolume) {
            this.desiredVolume = Mth.clamp(targetVolume, 0.02f, 1.0f);
        }

        void setFadingOut(boolean fadingOut) {
            this.fadingOut = fadingOut;
        }

        void forceStop() {
            this.stop();
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            if (fadingOut) {
                this.volume -= 0.045f;
                if (this.volume <= 0.01f) {
                    this.volume = 0.0f;
                    this.stop();
                }
                return;
            }
            float diff = this.desiredVolume - this.volume;
            if (Math.abs(diff) <= 0.03f) {
                this.volume = this.desiredVolume;
            } else {
                this.volume += Math.signum(diff) * 0.035f;
            }
        }
    }
}
