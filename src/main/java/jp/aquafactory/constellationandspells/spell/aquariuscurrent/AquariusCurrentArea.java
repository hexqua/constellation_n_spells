package jp.aquafactory.constellationandspells.spell.aquariuscurrent;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public record AquariusCurrentArea(Vec3 origin, Vec3 forward, float width, float length) {
    private static final double BELOW_ORIGIN = 2;
    private static final double ABOVE_ORIGIN = 4;

    public Vec3 point(double along, double across, double height) {
        return origin.add(forward.x * along - forward.z * across, height,
                forward.z * along + forward.x * across);
    }

    public AABB bounds() {
        var center = point(length / 2, 0, 0);
        double extentX = (Math.abs(forward.x) * length + Math.abs(forward.z) * width) / 2;
        double extentZ = (Math.abs(forward.z) * length + Math.abs(forward.x) * width) / 2;
        return new AABB(center.x - extentX, origin.y - BELOW_ORIGIN, center.z - extentZ,
                center.x + extentX, origin.y + ABOVE_ORIGIN, center.z + extentZ);
    }

    boolean intersects(AABB bounds, AABB target) {
        if (!bounds.intersects(target)) {
            return false;
        }
        // ワールド軸に加えて水路の両軸も判定し、外接矩形の隅での誤付与を防ぐ。
        var center = point(length / 2, 0, 0);
        double x = (target.minX + target.maxX) / 2 - center.x;
        double z = (target.minZ + target.maxZ) / 2 - center.z;
        double halfX = target.getXsize() / 2;
        double halfZ = target.getZsize() / 2;
        return Math.abs(x * forward.x + z * forward.z)
                < length / 2 + Math.abs(forward.x) * halfX + Math.abs(forward.z) * halfZ
                && Math.abs(-x * forward.z + z * forward.x)
                < width / 2 + Math.abs(forward.z) * halfX + Math.abs(forward.x) * halfZ;
    }
}
