package com.exiledradio.gamedropsbackport.selftest;

import com.exiledradio.gamedropsbackport.ModConfig;
import com.exiledradio.gamedropsbackport.babies.client.BabyRenderers;
import com.exiledradio.gamedropsbackport.babies.client.model.RabbitModel;
import com.exiledradio.gamedropsbackport.babies.client.render.BabyWrapper;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityRabbit;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldServer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;

/**
 * 26.1's adult rabbit: every variant (brown, white, black, white splotched, gold, salt, the killer bunny and Toast)
 * in a row, drawn by this mod's wrapper with 26.3's textures, at rest ({@code rabbits_adult.png}), sitting up in the
 * idle head tilt ({@code rabbits_adult_sit_up.png}), mid-hop ({@code rabbits_adult_hop.png}) and, with
 * {@code babies.adultRabbit} off, as 1.12.2's ({@code rabbits_adult_off.png}). The idle timer is checked on a
 * client rabbit that has its AI: the tilt starts 180 to 219 ticks after it is first seen, and again 180 to 219 ticks
 * later, as {@code Rabbit.setupAnimationStates} does.
 */
final class AdultRabbitScene {

    /** {@code getRabbitType()} values, with Toast last (a brown rabbit named Toast). */
    private static final int[] TYPES = {0, 1, 2, 3, 4, 5, 99, 0};
    private static final String[] TEXTURES = {"brown", "white", "black", "white_splotched", "gold", "salt", "caerbannog", "toast"};
    private static final double Z = -10.5D;
    /** Three-quarters toward the camera (south of them, looking north): their left sides and faces. */
    private static final float YAW = 40.0F;

    private final ClientSelfTest t;
    private final Minecraft mc;
    private final List<Entity> spawned = new ArrayList<Entity>();

    AdultRabbitScene(ClientSelfTest t, Minecraft mc) {
        this.t = t;
        this.mc = mc;
    }

    private WorldServer server() {
        return this.mc.getIntegratedServer().worlds[0];
    }

    private EntityPlayerMP serverPlayer() {
        return this.mc.getIntegratedServer().getPlayerList().getPlayerByUUID(this.mc.player.getUniqueID());
    }

    private List<EntityRabbit> clientRabbits() {
        List<EntityRabbit> out = new ArrayList<EntityRabbit>();
        for (Entity e : this.mc.world.loadedEntityList) {
            if (e instanceof EntityRabbit && !((EntityRabbit) e).isChild() && Math.abs(e.posZ - Z) < 0.6D) {
                out.add((EntityRabbit) e);
            }
        }
        return out;
    }

    void add(List<IntSupplier> steps) {
        // The idle timer, on a client rabbit outside the world (its AI on, never jumping).
        steps.add(() -> {
            EntityRabbit r = new EntityRabbit(this.mc.world);
            int first = -1;
            int second = -1;
            for (int tick = 1; tick <= 500 && second < 0; tick++) {
                r.ticksExisted = tick;
                RabbitModel.States s = RabbitModel.tick(r);
                if (s.idleHeadTilt.isStarted() && first < 0) {
                    first = tick;
                    s.idleHeadTilt.stop();
                } else if (s.idleHeadTilt.isStarted() && first > 0) {
                    second = tick;
                }
            }
            this.t.ok(first >= 181 && first <= 220, "adult rabbit: the first idle head tilt starts 180-219 ticks in, at " + first);
            this.t.ok(second - first >= 180 && second - first <= 220,
                    "adult rabbit: the next tilt 180-219 ticks after it, " + (second - first));
            EntityRabbit noAi = new EntityRabbit(this.mc.world);
            noAi.setNoAI(true);
            boolean tilted = false;
            for (int tick = 1; tick <= 300; tick++) {
                noAi.ticksExisted = tick;
                tilted |= RabbitModel.tick(noAi).idleHeadTilt.isStarted();
            }
            this.t.ok(!tilted, "adult rabbit: no idle head tilt without AI (Rabbit.isNoAi)");
            return 1;
        });
        steps.add(() -> {
            this.mc.getIntegratedServer().addScheduledTask(() -> {
                WorldServer w = server();
                for (int i = 0; i < TYPES.length; i++) {
                    EntityRabbit r = new EntityRabbit(w);
                    r.setRabbitType(TYPES[i]);
                    if (i == TYPES.length - 1) {
                        r.setCustomNameTag("Toast");
                    }
                    r.setLocationAndAngles(-3.5D + i, 4.0D, Z, YAW, 0.0F);
                    r.renderYawOffset = r.prevRenderYawOffset = r.rotationYawHead = r.prevRotationYawHead = YAW;
                    r.setNoAI(true);
                    r.enablePersistence();
                    w.spawnEntity(r);
                    this.spawned.add(r);
                }
                serverPlayer().connection.setPlayerLocation(0.5D, 4.0D, -5.5D, 180.0F, 18.0F);
            });
            return 40;
        });
        steps.add(() -> {
            List<EntityRabbit> rabbits = clientRabbits();
            this.t.ok(rabbits.size() == TYPES.length, "adult rabbit: " + TYPES.length + " adults on the client, " + rabbits.size());
            this.t.ok(BabyRenderers.adultRabbits(), "adult rabbit: 26.1's adult is on (babies.adultRabbit, Core's textures at 26.1+)");
            for (EntityRabbit r : rabbits) {
                Render<Entity> render = this.mc.getRenderManager().getEntityRenderObject(r);
                this.t.ok(render instanceof BabyWrapper, "adult rabbit: our renderer, " + (render == null ? null : render.getClass().getSimpleName()));
            }
            // Each variant's 26.3 texture is there.
            for (String tex : TEXTURES) {
                ResourceLocation loc = new ResourceLocation("gamedropsbackport", "textures/entity/rabbit/rabbit_" + tex + ".png");
                boolean found;
                try {
                    found = this.mc.getResourceManager().getResource(loc) != null;
                } catch (java.io.IOException e) {
                    found = false;
                }
                this.t.ok(found, "adult rabbit: texture " + loc);
            }
            this.t.shot("rabbits_adult.png");
            // Sitting up: 1.0 s into the 4 s tilt (the body at -57 degrees, from 0.33 s to 1.54 s).
            for (EntityRabbit r : rabbits) {
                RabbitModel.tick(r).idleHeadTilt.start(r.ticksExisted - 20);
            }
            return 2;
        });
        steps.add(() -> {
            for (EntityRabbit r : clientRabbits()) {
                this.t.ok(RabbitModel.states(r).idleHeadTilt.isStarted(), "adult rabbit: sitting up (idle head tilt)");
            }
            this.t.shot("rabbits_adult_sit_up.png");
            for (EntityRabbit r : clientRabbits()) {
                RabbitModel.states(r).idleHeadTilt.stop();
                // The jump 1.12.2's server sends (EntityRabbit.handleStatusUpdate(1)): 10 ticks of jumpTicks.
                r.handleStatusUpdate((byte) 1);
            }
            return 6;
        });
        steps.add(() -> {
            for (EntityRabbit r : clientRabbits()) {
                this.t.ok(RabbitModel.states(r).hop.isStarted(), "adult rabbit: hopping, jump " + r.getJumpCompletion(0.0F));
            }
            this.t.shot("rabbits_adult_hop.png");
            ModConfig.babies.adultRabbit = false;
            return 15;
        });
        steps.add(() -> {
            this.t.ok(!BabyRenderers.adultRabbits(), "adult rabbit: off, 1.12.2's adult");
            this.t.shot("rabbits_adult_off.png");
            ModConfig.babies.adultRabbit = true;
            this.mc.getIntegratedServer().addScheduledTask(() -> {
                for (Entity e : this.spawned) {
                    e.setDead();
                }
            });
            return 20;
        });
    }
}
