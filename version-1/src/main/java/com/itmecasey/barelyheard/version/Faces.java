package com.itmecasey.barelyheard.version;

import com.itmecasey.barelycore.api.client.Canvas;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;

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
                    return type.create(level) instanceof LivingEntity living ? living : null;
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

    @SuppressWarnings("deprecation") // runAsFancy: Minecraft's own inventory screen draws its entity with it, there is no other
    private static void render(Canvas canvas, LivingEntity entity, int x, int y, int size) {
        float scale = Math.max(0.01F, entity.getScale());
        // how many blocks across the picture shows
        float span = Math.max(0.55F, Math.min(4.0F, entity.getBbWidth() / scale * 0.95F)) * scale;
        float body = entity.yBodyRot;
        float yaw = entity.getYRot();
        float pitch = entity.getXRot();
        float head = entity.yHeadRot;
        float headBefore = entity.yHeadRotO;
        entity.yBodyRot = 180.0F;
        entity.setYRot(180.0F);
        entity.setXRot(0.0F);
        entity.yHeadRot = 180.0F;
        entity.yHeadRotO = 180.0F;
        GuiGraphics graphics = canvas.raw();
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        graphics.enableScissor(x, y, x + size, y + size);
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(x + size / 2.0F, y + size / 2.0F, 50.0F);
        pose.scale(size / span, size / span, -size / span);
        pose.translate(0.0F, entity.getEyeHeight(), 0.0F);
        pose.mulPose(new Quaternionf().rotateZ((float) Math.PI));
        Lighting.setupForEntityInInventory();
        dispatcher.setRenderShadow(false);
        RenderSystem.runAsFancy(() -> dispatcher.render(entity, 0.0, 0.0, 0.0, 0.0F, 1.0F, pose,
                graphics.bufferSource(), 15728880));
        graphics.flush();
        dispatcher.setRenderShadow(true);
        pose.popPose();
        Lighting.setupFor3DItems();
        graphics.disableScissor();
        entity.yBodyRot = body;
        entity.setYRot(yaw);
        entity.setXRot(pitch);
        entity.yHeadRot = head;
        entity.yHeadRotO = headBefore;
    }
}
