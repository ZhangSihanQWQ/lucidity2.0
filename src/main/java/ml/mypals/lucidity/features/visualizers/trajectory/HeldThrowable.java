package ml.mypals.lucidity.features.visualizers.trajectory;

import fi.dy.masa.malilib.config.options.ConfigColor;
import ml.mypals.lucidity.LucidityModInfo;
import ml.mypals.lucidity.config.VisualizerColors;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

record HeldThrowable(LivingEntity owner, EntityDimensions dimensions, ConfigColor color) {
    static @Nullable HeldThrowable of(LivingEntity owner, ItemStack stack) {
        //? if <26.2 {
        if (LucidityModInfo.IS_26_1_2) {
            if (stack.is(Items.ENDER_PEARL)) {
                return new HeldThrowable(owner, EntityType.ENDER_PEARL.getDimensions(), VisualizerColors.PEARL_TRAJECTORY_COLOR);
            }
            if (stack.is(Items.SNOWBALL)) {
                return new HeldThrowable(owner, EntityType.SNOWBALL.getDimensions(), VisualizerColors.SNOWBALL_TRAJECTORY_COLOR);
            }
            if (stack.getItem() instanceof EggItem) {
                return new HeldThrowable(owner, EntityType.EGG.getDimensions(), VisualizerColors.EGG_TRAJECTORY_COLOR);
            }
        }
        //?}
        return null;
    }

    Vec3 direction() {
        // Projectile.shootFromRotation, before the server adds random spread.
        float yaw = owner.getYRot() * Mth.DEG_TO_RAD;
        float pitch = owner.getXRot() * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(yaw) * Mth.cos(pitch), -Mth.sin(pitch), Mth.cos(yaw) * Mth.cos(pitch)).normalize();
    }

    HitResult clip(ClipContext context, Vec3 velocity, int tick) {
        Vec3 from = context.getFrom();
        HitResult block = owner.level().clipIncludingBorder(context);
        AABB search = dimensions.makeBoundingBox(from).expandTowards(velocity).inflate(1.0);
        // ProjectileUtil.computeMargin uses the projectile's age, starting at tick 1.
        float margin = Mth.clamp((tick - 2) / 20.0F, 0.0F, 0.3F);
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(owner.level(), owner, from, block.getLocation(), search,
                target -> target.canBeHitByProjectile() && !owner.isPassengerOfSameVehicle(target), margin);
        return entity != null ? entity : block;
    }
}
