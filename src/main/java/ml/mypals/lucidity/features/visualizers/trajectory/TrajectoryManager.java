package ml.mypals.lucidity.features.visualizers.trajectory;

import fi.dy.masa.malilib.config.options.ConfigColor;
import ml.mypals.lucidity.LucidityModInfo;
import ml.mypals.lucidity.config.TrajectoryMode;
import ml.mypals.ryansrenderingkit.builders.shapeBuilders.ShapeGenerator;
import ml.mypals.ryansrenderingkit.shape.RenderHint;
import ml.mypals.ryansrenderingkit.shape.box.BoxShape;
import ml.mypals.ryansrenderingkit.shape.box.BoxWireframeShape;
import ml.mypals.ryansrenderingkit.shape.line.StripLineShape;
import ml.mypals.ryansrenderingkit.shapeManagers.ShapeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.hurtingprojectile.WitherSkull;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.AbstractWindCharge;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

import java.awt.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static ml.mypals.lucidity.LucidityModInfo.MOD_ID;
import static ml.mypals.lucidity.config.VisualizerColors.FAR_TRAJECTORY_COLOR;
import static ml.mypals.lucidity.config.VisualizerColors.LINER_TRAJECTORY_COLOR;
import static ml.mypals.lucidity.config.VisualizerColors.MOB_TRAJECTORY_COLOR;
import static ml.mypals.lucidity.config.VisualizerColors.NEAR_TRAJECTORY_COLOR;
import static ml.mypals.lucidity.config.VisualizerColors.PLAYER_TRAJECTORY_COLOR;
import static ml.mypals.lucidity.config.VisualizerColors.SELF_TRAJECTORY_COLOR;
import static ml.mypals.lucidity.utils.LucidityColorHelper.c4f2C;

public class TrajectoryManager {
    private static final int MAX_STEPS = 100;
    private static final int MAX_THROWABLE_STEPS = 300;
    private static final double PROJECTILE_RANGE_SQR = 128 * 128;
    private static final double HAND_OFFSET = 1.0;
    private static final double MARKER_RADIUS = 0.2;
    private static final float LINE_WIDTH = 2.0F;
    private static final float THROWABLE_LINE_WIDTH = 1.5F;
    private static final float THROW_POWER = 1.5F;
    private static final float BOW_POWER = 3.0F;
    private static final float CROSSBOW_POWER = 3.15F;
    private static final float SLOW_POWER = 1.6F;

    private static final Flight THROWN = new Flight(false, 0.03, 0.99F, 0.8F, 0.0);
    private static final Flight ARROW = new Flight(true, 0.05, 0.99F, 0.6F, 0.0);
    private static final Flight TRIDENT = new Flight(true, 0.05, 0.99F, 0.99F, 0.0);
    private static final Flight STRAIGHT = new Flight(true, 0.0, 1.0F, 1.0F, 0.0);

    private static final Map<UUID, Visual> VISUALS = new HashMap<>();

    private record Flight(boolean movesBeforeDrag, double gravity, float airInertia, float waterInertia, double acceleration) {
    }

    private record Launch(Flight flight, float power, boolean inheritsMovement) {
    }

    private record Path(List<Vec3> points, @Nullable AABB marker) {
    }

    private static final class Visual {
        private final StripLineShape line;
        private @Nullable BoxShape marker;

        private Visual(StripLineShape line) {
            this.line = line;
        }

        private void discard() {
            line.discard();
            if (marker != null) {
                marker.discard();
            }
        }
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        LocalPlayer player = minecraft.player;
        Set<UUID> shown = new HashSet<>();
        TrajectoryMode mode = TrajectoryMode.get();
        if (mode != TrajectoryMode.DISABLED && level != null && player != null) {
            for (Entity entity : level.entitiesForRendering()) {
                if (mode == TrajectoryMode.SELF && entity != player
                        && !(entity instanceof Projectile projectile && projectile.getOwner() == player)) {
                    continue;
                }
                Path path = null;
                ConfigColor color = null;
                HeldThrowable preview = null;
                if (entity instanceof LivingEntity living && living.isAlive()) {
                    ItemStack stack = heldLauncher(living);
                    if (living == player) {
                        preview = HeldThrowable.of(living, stack);
                        color = preview != null ? preview.color() : SELF_TRAJECTORY_COLOR;
                    } else {
                        color = living instanceof Player ? PLAYER_TRAJECTORY_COLOR : MOB_TRAJECTORY_COLOR;
                    }
                    path = predictHeld(level, living, stack, living == player, preview);
                } else if (entity instanceof Projectile projectile && projectile.distanceToSqr(player) <= PROJECTILE_RANGE_SQR) {
                    Flight flight = flightOf(projectile);
                    if (flight != null) {
                        path = simulate(level, projectile.position(), projectile.getDeltaMovement(), flight, null);
                        color = projectile instanceof ThrowableProjectile ? NEAR_TRAJECTORY_COLOR : projectile instanceof AbstractArrow ? FAR_TRAJECTORY_COLOR : LINER_TRAJECTORY_COLOR;
                    }
                }
                if (path != null) {
                    show(entity, path, c4f2C(color.getColor()), preview != null);
                    shown.add(entity.getUUID());
                }
            }
        }
        VISUALS.entrySet().removeIf(entry -> {
            if (shown.contains(entry.getKey())) {
                return false;
            }
            entry.getValue().discard();
            return true;
        });
    }

    private static @Nullable Path predictHeld(Level level, LivingEntity entity, ItemStack stack,
                                              boolean offsetToHand, @Nullable HeldThrowable preview) {
        Launch launch = launchOf(entity, stack);
        if (launch == null) {
            return null;
        }
        Vec3 direction;
        if (preview != null) {
            direction = preview.direction();
        } else {
            direction = entity instanceof Player
                    ? Vec3.directionFromRotation(entity.getXRot(), entity.getYRot())
                    : entity.getViewVector(1.0F);
        }
        Vec3 velocity = direction.scale(launch.power());
        if (launch.inheritsMovement()) {
            Vec3 movement = entity.getKnownMovement();
            velocity = velocity.add(movement.x, entity.onGround() ? 0.0 : movement.y, movement.z);
        }
        Path path = simulate(level, new Vec3(entity.getX(), entity.getEyeY() - 0.1F, entity.getZ()), velocity, launch.flight(), preview);
        if (offsetToHand && path.points().size() > 1) {
            offsetToHand(path.points(), entity, stack, preview != null);
        }
        return path;
    }

    private static ItemStack heldLauncher(LivingEntity entity) {
        if (isLauncher(entity.getUseItem())) {
            return entity.getUseItem();
        }
        ItemStack main = entity.getMainHandItem();
        return isLauncher(main) ? main : entity.getOffhandItem();
    }

    private static boolean isLauncher(ItemStack stack) {
        return isThrowable(stack) || stack.is(Items.BOW) || stack.is(Items.TRIDENT) || stack.is(Items.CROSSBOW);
    }

    private static boolean isThrowable(ItemStack stack) {
        return stack.is(Items.SNOWBALL) || stack.is(Items.ENDER_PEARL)
                || (LucidityModInfo.IS_26_1_2 ? stack.getItem() instanceof EggItem : stack.is(Items.EGG));
    }

    private static @Nullable Launch launchOf(LivingEntity entity, ItemStack stack) {
        boolean player = entity instanceof Player;
        boolean inUse = entity.getUseItem() == stack;
        if (isThrowable(stack)) {
            return new Launch(THROWN, THROW_POWER, player);
        }
        if (stack.is(Items.BOW)) {
            float pull = BowItem.getPowerForTime(entity.getTicksUsingItem());
            return inUse && pull >= 0.1F ? new Launch(ARROW, player ? pull * BOW_POWER : SLOW_POWER, player) : null;
        }
        if (stack.is(Items.TRIDENT)) {
            if (!inUse || player && EnchantmentHelper.getTridentSpinAttackStrength(stack, entity) > 0.0F) {
                return null;
            }
            return new Launch(TRIDENT, player ? TridentItem.PROJECTILE_SHOOT_POWER : SLOW_POWER, player);
        }
        if (stack.is(Items.CROSSBOW)) {
            ChargedProjectiles charged = stack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
            if (charged.isEmpty()) {
                return null;
            }
            boolean firework = charged.contains(Items.FIREWORK_ROCKET);
            return new Launch(firework ? STRAIGHT : ARROW, firework || !player ? SLOW_POWER : CROSSBOW_POWER, false);
        }
        return null;
    }

    private static @Nullable Flight flightOf(Projectile projectile) {
        if (projectile instanceof ThrowableProjectile) {
            return new Flight(THROWN.movesBeforeDrag(), projectile.getGravity(), THROWN.airInertia(), THROWN.waterInertia(), 0.0);
        }
        if (projectile instanceof AbstractArrow arrow) {
            if (arrow.isInGround() || arrow.isNoPhysics()) {
                return null;
            }
            Flight base = arrow instanceof ThrownTrident ? TRIDENT : ARROW;
            return new Flight(base.movesBeforeDrag(), arrow.getGravity(), base.airInertia(), base.waterInertia(), 0.0);
        }
        if (projectile instanceof AbstractHurtingProjectile hurting) {
            if (hurting instanceof AbstractWindCharge) {
                return new Flight(false, 0.0, 1.0F, 1.0F, hurting.accelerationPower);
            }
            float inertia = hurting instanceof WitherSkull skull && skull.isDangerous() ? 0.73F : 0.95F;
            return new Flight(false, 0.0, inertia, 0.8F, hurting.accelerationPower);
        }
        return projectile instanceof ShulkerBullet ? STRAIGHT : null;
    }

    private static Path simulate(Level level, Vec3 start, Vec3 startVelocity, Flight flight, @Nullable HeldThrowable preview) {
        List<Vec3> points = new ArrayList<>();
        points.add(start);
        Vec3 position = start;
        Vec3 velocity = startVelocity;
        int maxSteps = preview == null ? MAX_STEPS : MAX_THROWABLE_STEPS;
        for (int step = 0; step < maxSteps; step++) {
            if (preview != null && position.y < level.getMinY() && velocity.y < 0) {
                break;
            }
            boolean inWater = level.getFluidState(BlockPos.containing(position)).is(FluidTags.WATER);
            float inertia = inWater ? flight.waterInertia() : flight.airInertia();
            if (!flight.movesBeforeDrag()) {
                velocity = velocity.add(0.0, -flight.gravity(), 0.0);
                velocity = velocity.add(velocity.normalize().scale(flight.acceleration())).scale(inertia);
            } else if (inWater) {
                velocity = velocity.scale(inertia);
            }

            Vec3 next = position.add(velocity);
            ClipContext clip = new ClipContext(position, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty());
            HitResult hit = preview == null ? level.clip(clip) : preview.clip(clip, velocity, step + 1);
            if (hit.getType() != HitResult.Type.MISS) {
                Vec3 contact = hit.getLocation();
                points.add(contact);
                // ThrownEnderpearl.onHit teleports to oldPosition(), the start of this step.
                AABB marker = preview == null ? new AABB(contact, contact).inflate(MARKER_RADIUS)
                        : preview.dimensions().makeBoundingBox(position);
                return new Path(points, marker);
            }
            points.add(next);
            position = next;

            if (flight.movesBeforeDrag()) {
                if (!inWater) {
                    velocity = velocity.scale(inertia);
                }
                velocity = velocity.add(0.0, -flight.gravity(), 0.0);
            }
        }
        return new Path(points, null);
    }

    private static void offsetToHand(List<Vec3> points, LivingEntity owner, ItemStack stack, boolean throwable) {
        HumanoidArm arm = stack == owner.getOffhandItem() ? owner.getMainArm().getOpposite() : owner.getMainArm();
        double yaw = Math.toRadians(owner.getYRot());
        Vec3 side = new Vec3(-Math.cos(yaw), 0.0, -Math.sin(yaw)).scale(arm == HumanoidArm.RIGHT ? HAND_OFFSET : -HAND_OFFSET);
        int last = points.size() - 1;
        if (throwable) {
            // Bring the first vertex in front of the camera's near plane. Fade the hand
            // offset out before the final segment so both the box and contact stay exact.
            Vec3 origin = points.getFirst();
            points.set(0, origin.lerp(points.get(1), 0.2).add(side.scale(0.4)).add(0, -0.1, 0));
            last = Math.max(1, last - 1);
            for (int i = 1; i < last; i++) {
                double fade = 1.0 - (double) i / last;
                points.set(i, points.get(i).add(side.scale(0.4 * fade * fade)));
            }
            return;
        }
        for (int i = 0; i <= last; i++) {
            points.set(i, points.get(i).add(side.scale(1.0 - (double) i / last)));
        }
    }

    private static void show(Entity entity, Path path, Color color, boolean wireframe) {
        float width = wireframe ? THROWABLE_LINE_WIDTH : LINE_WIDTH;
        Visual visual = VISUALS.get(entity.getUUID());
        if (visual == null) {
            StripLineShape line = createLine(path.points(), width, color);
            ShapeRegistry.add(shapeId("trajectory_line_", entity), line);
            visual = new Visual(line);
            VISUALS.put(entity.getUUID(), visual);
        } else {
            visual.line.setVertexes(path.points());
            visual.line.setLineWidth(width);
            visual.line.setBaseColor(color);
        }
        visual.line.syncLastToTarget();

        AABB marker = path.marker();
        if (marker == null) {
            if (visual.marker != null) {
                visual.marker.enabled = false;
            }
            return;
        }
        if (visual.marker == null || wireframe != (visual.marker instanceof BoxWireframeShape)) {
            visual.marker = wireframe
                    ? ShapeGenerator.generateBoxWireframe().edgeWidth(width).color(color).build(RenderHint.DYNAMIC)
                    : ShapeGenerator.generateBoxFace().color(color).build(RenderHint.DYNAMIC);
            ShapeRegistry.add(shapeId("trajectory_hit_", entity), visual.marker);
        }
        visual.marker.enabled = true;
        visual.marker.setBaseColor(color);
        visual.marker.forceSetCorners(marker.getMinPosition(), marker.getMaxPosition());
        visual.marker.syncLastToTarget();
    }

    private static StripLineShape createLine(List<Vec3> points, float width, Color color) {
        //? if <26.2 {
        if (LucidityModInfo.IS_26_1_2) return new SmoothTrajectoryLine(points, width, color);
        //?}
        return ShapeGenerator.generateStripLine().vertexes(points).lineWidth(width).color(color).build(RenderHint.DYNAMIC);
    }

    private static Identifier shapeId(String prefix, Entity entity) {
        return Identifier.fromNamespaceAndPath(MOD_ID, prefix + entity.getStringUUID().toLowerCase());
    }
}
