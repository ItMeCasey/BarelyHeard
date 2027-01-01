package com.itmecasey.barelyheard.version;

import com.itmecasey.barelycore.api.client.Canvas;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The head of whatever made a sound: the creature itself is drawn with its own colors and textures, framed on its head.
 */
public final class Faces {
    /** Stand-ins for creatures that are gone by the time their sound plays, one of each kind per world. */
    private static final Map<String, LivingEntity> STAND_INS = new HashMap<>();
    private static ClientLevel standInLevel;
    /** Kinds of creature whose head could not be drawn; their markers go without one instead of crashing the game. */
    public static final java.util.Set<String> BROKEN = new java.util.HashSet<>();

    private Faces() {
    }

    private static String typeName(Entity entity) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
    }

    /** A creature to draw for a sound, or null if no creature made it. */
    public static Object find(String id, SoundSource source, double x, double y, double z) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return null;
        }
        int colon = id.indexOf(':');
        String[] parts = id.substring(colon + 1).split("\\.");
        String named = parts.length > 1 && parts[0].equals("entity") ? id.substring(0, colon + 1) + parts[1] : "";
        boolean creature = source == SoundSource.HOSTILE || source == SoundSource.NEUTRAL
                || source == SoundSource.PLAYERS;
        LivingEntity best = null;
        double bestDistance = 9;
        boolean bestNamed = false;
        for (Entity entity : level.entitiesForRendering()) {
            if (entity == minecraft.player || !(entity instanceof LivingEntity living)) {
                continue;
            }
            double distance = living.distanceToSqr(x, y, z);
            boolean matches = typeName(living).equals(named);
            // the named kind wins; otherwise a creature standing right where a creature's sound came from
            if (distance >= 9 || !matches && !(creature && distance < 1)) {
                continue;
            }
            if (best == null || matches && !bestNamed || matches == bestNamed && distance < bestDistance) {
                best = living;
                bestDistance = distance;
                bestNamed = matches;
            }
        }
        return best != null ? best : standIn(level, named);
    }

    private static LivingEntity standIn(ClientLevel level, String name) {
        if (name.isEmpty()) {
            return null;
        }
        if (standInLevel != level) {
            STAND_INS.clear();
            standInLevel = level;
        }
        return STAND_INS.computeIfAbsent(name, key -> {
            for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
                if (BuiltInRegistries.ENTITY_TYPE.getKey(type).toString().equals(key)) {
                    if (!(type.create(level, EntitySpawnReason.LOAD) instanceof LivingEntity living)) {
                        return null;
                    }
                    // never added to the world, so it gets no ID, and drawing one without an ID crashes the game;
                    // negative numbers are never used by the server
                    living.setId(-1 - STAND_INS.size());
                    return living;
                }
            }
            return null;
        });
    }

    /** What sets one face apart from another when markers are merged. */
    public static String name(Object face) {
        return face instanceof Entity entity ? typeName(entity) : "";
    }

    public static void draw(Canvas canvas, Object face, int x, int y, int size) {
        if (!(face instanceof LivingEntity entity) || BROKEN.contains(typeName(entity))) {
            return;
        }
        try {
            render(canvas, entity, x, y, size);
        } catch (RuntimeException e) {
            BROKEN.add(typeName(entity));
            System.out.println("Barely Heard cannot draw the head of " + typeName(entity) + ": " + e);
        }
    }

    private static void render(Canvas canvas, LivingEntity entity, int x, int y, int size) {
        EntityRenderer<? super LivingEntity, ?> renderer =
                Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
        EntityRenderState state = renderer.createRenderState(entity, 1.0F);
        state.shadowPieces.clear();
        state.outlineColor = 0;
        float eyes = entity.getEyeHeight();
        float width = entity.getBbWidth();
        if (state instanceof LivingEntityRenderState living) {
            living.bodyRot = 180.0F;
            living.yRot = 0.0F;
            living.xRot = 0.0F;
            living.boundingBoxWidth /= living.scale;
            living.boundingBoxHeight /= living.scale;
            eyes /= living.scale;
            width /= living.scale;
            living.scale = 1.0F;
        }
        // how many blocks across the picture shows
        float span = Math.max(0.55F, Math.min(4.0F, width * 0.95F));
        canvas.raw().entity(state, size / span, new Vector3f(0, eyes, 0), new Quaternionf().rotateZ((float) Math.PI),
                null, x, y, x + size, y + size);
    }
}
