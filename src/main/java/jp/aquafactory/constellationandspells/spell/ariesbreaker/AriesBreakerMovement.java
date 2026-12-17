package jp.aquafactory.constellationandspells.spell.ariesbreaker;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class AriesBreakerMovement {
    public static final int DURATION = 8;
    public static final double STEP = 1.0;
    private static final double COLLISION_EPSILON_SQUARED = 1e-12;

    private AriesBreakerMovement() {}

    public static Vec3 clip(Entity entity, Vec3 requested) {
        var level = entity.level();
        var box = entity.getBoundingBox();
        var swept = box.expandTowards(requested);
        if (!level.hasChunksAt(BlockPos.containing(swept.minX, swept.minY, swept.minZ),
                BlockPos.containing(swept.maxX, swept.maxY, swept.maxZ))) return Vec3.ZERO;

        if (fits(entity, box, requested)) return requested;

        // 斜めから壁に触れたときも、発動時の直線からそれない位置で止める。
        double low = 0;
        double high = 1;
        for (int i = 0; i < 14; i++) {
            double middle = (low + high) * 0.5;
            if (fits(entity, box, requested.scale(middle))) low = middle;
            else high = middle;
        }
        return requested.scale(low);
    }

    private static boolean fits(Entity entity, AABB box, Vec3 movement) {
        Vec3 clipped = Entity.collideBoundingBox(entity, movement, box, entity.level(), List.of());
        return clipped.distanceToSqr(movement) < COLLISION_EPSILON_SQUARED;
    }

    public static void move(Entity entity, Vec3 movement) {
        entity.setDeltaMovement(Vec3.ZERO);
        entity.resetFallDistance();
        if (movement.lengthSqr() > COLLISION_EPSILON_SQUARED) entity.move(MoverType.SELF, movement);
        entity.setDeltaMovement(Vec3.ZERO);
    }
}
