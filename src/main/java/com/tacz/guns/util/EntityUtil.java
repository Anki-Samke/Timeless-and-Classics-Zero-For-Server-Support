package com.tacz.guns.util;

import com.tacz.guns.config.common.AmmoConfig;
import com.tacz.guns.config.util.HeadShotAABBConfigRead;
import com.tacz.guns.entity.EntityKineticBullet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Team;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

public class EntityUtil {
    private static final Predicate<Entity> PROJECTILE_TARGETS = input -> input != null && input.isPickable() && !input.isSpectator();
    /**
     * hitscan 实体检索的分段长度，取一个区块宽度：既把小包围盒控制在个位数 section，
     * 又不会让远距离射线的循环次数过多。
     */
    private static final double RAY_SEGMENT_LENGTH = 16.0D;

    /**
     * 与 {@code getBoundingBox().expandTowards(delta).inflate(1.0)} 结果一致，
     * 但直接算出最终包围盒，省去两次中间 AABB 分配（每颗子弹每 tick 都会调用）。
     */
    @NotNull
    private static AABB getBulletSearchBox(Projectile bullet) {
        AABB box = bullet.getBoundingBox();
        Vec3 delta = bullet.getDeltaMovement();
        return new AABB(
                Math.min(box.minX, box.minX + delta.x) - 1.0,
                Math.min(box.minY, box.minY + delta.y) - 1.0,
                Math.min(box.minZ, box.minZ + delta.z) - 1.0,
                Math.max(box.maxX, box.maxX + delta.x) + 1.0,
                Math.max(box.maxY, box.maxY + delta.y) + 1.0,
                Math.max(box.maxZ, box.maxZ + delta.z) + 1.0);
    }

    @Nullable
    public static EntityKineticBullet.EntityResult findEntityOnPath(Projectile bulletEntity, Vec3 startVec, Vec3 endVec) {

        Vec3 hitVec = null;
        Entity hitEntity = null;
        boolean headshot = false;
        // 获取子弹 tick 路径上所有的实体
        List<Entity> entities = bulletEntity.level().getEntities(bulletEntity, getBulletSearchBox(bulletEntity), PROJECTILE_TARGETS);
        double closestDistance = Double.MAX_VALUE;
        Entity owner = bulletEntity.getOwner();
        for (Entity entity : entities) {
            // 禁止对自己造成伤害（如有需要可以增加 Config 开启对自己的伤害）
            if (!entity.equals(owner)) {
                // 射击无视自己的载具和该载具上的其他乘客
                if (owner != null && entity.isPassengerOfSameVehicle(owner)) {
                    continue;
                }
                EntityKineticBullet.EntityResult result = getHitResult(bulletEntity, entity, startVec, endVec);
                if (result == null) {
                    continue;
                }
                Vec3 hitPos = result.getHitPos();
                double distanceToHit = startVec.distanceTo(hitPos);
                if (entity.isAlive()) {
                    if (distanceToHit < closestDistance) {
                        hitVec = hitPos;
                        hitEntity = entity;
                        closestDistance = distanceToHit;
                        headshot = result.isHeadshot();
                    }
                }
            }
        }
        return hitEntity != null ? new EntityKineticBullet.EntityResult(hitEntity, hitVec, headshot) : null;
    }

    @NotNull
    public static List<EntityKineticBullet.EntityResult> findEntitiesOnPath(Projectile bulletEntity, Vec3 startVec, Vec3 endVec) {
        List<EntityKineticBullet.EntityResult> hitEntities = new ArrayList<>();
        List<Entity> entities = bulletEntity.level().getEntities(bulletEntity, getBulletSearchBox(bulletEntity), PROJECTILE_TARGETS);
        Entity owner = bulletEntity.getOwner();
        for (Entity entity : entities) {
            if (!entity.equals(owner)) {
                if (owner != null && entity.equals(owner.getVehicle())) {
                    continue;
                }
                EntityKineticBullet.EntityResult result = getHitResult(bulletEntity, entity, startVec, endVec);
                if (result == null) {
                    continue;
                }
                if (entity.isAlive()) {
                    hitEntities.add(result);
                }
            }
        }
        return hitEntities;
    }

    /**
     * hitscan 专用：一次性检索整条射线上的实体命中，并按距离升序返回。
     * <p>
     * 原实现按 tick 逐段推进，每段都做一次 {@code getEntities}；这里把整条射线放进一个包围盒里查一次，
     * 后续全部是纯几何求交。直线弹道下这是 1 次实体检索，而不是每位移一步一次。
     *
     * @param skipSameVehiclePassengers true 时按 {@link #findEntityOnPath} 的语义跳过射手所在载具及同车乘客，
     *                                  false 时按 {@link #findEntitiesOnPath} 的语义只跳过载具本身
     */
    @NotNull
    public static List<EntityKineticBullet.EntityResult> findEntitiesOnRay(Projectile bulletEntity, Vec3 startVec, Vec3 endVec,
                                                                          boolean skipSameVehiclePassengers) {
        List<EntityKineticBullet.EntityResult> hitEntities = new ArrayList<>();
        Entity owner = bulletEntity.getOwner();
        // 整条射线的最小包围盒，外扩 1.0 与逐段检索的判定范围保持一致
        AABB searchBox = new AABB(
                Math.min(startVec.x, endVec.x) - 1.0, Math.min(startVec.y, endVec.y) - 1.0, Math.min(startVec.z, endVec.z) - 1.0,
                Math.max(startVec.x, endVec.x) + 1.0, Math.max(startVec.y, endVec.y) + 1.0, Math.max(startVec.z, endVec.z) + 1.0);
        List<Entity> entities = bulletEntity.level().getEntities(bulletEntity, searchBox, PROJECTILE_TARGETS);
        if (entities.isEmpty()) {
            return hitEntities;
        }
        for (Entity entity : entities) {
            if (entity.equals(owner)) {
                continue;
            }
            if (owner != null) {
                if (skipSameVehiclePassengers) {
                    if (entity.isPassengerOfSameVehicle(owner)) {
                        continue;
                    }
                } else if (entity.equals(owner.getVehicle())) {
                    continue;
                }
            }
            if (!entity.isAlive()) {
                continue;
            }
            EntityKineticBullet.EntityResult result = getHitResult(bulletEntity, entity, startVec, endVec);
            if (result != null) {
                hitEntities.add(result);
            }
        }
        if (hitEntities.size() > 1) {
            // 命中顺序直接决定穿透结算顺序，必须按距离从近到远
            hitEntities.sort(Comparator.comparingDouble(result -> result.getHitPos().distanceToSqr(startVec)));
        }
        return hitEntities;
    }

    /**
     * 分段版射线实体检索：把长射线按 {@link #RAY_SEGMENT_LENGTH} 切成小段，逐段查询。
     * <p>
     * 一次性用整条射线做包围盒会让 {@code EntitySectionStorage} 遍历数万个 section 坐标，
     * 空旷环境下反而比逐 tick 推进更贵。分段后每段只覆盖个位数 section，且命中后立即返回。
     */
    @NotNull
    public static List<EntityKineticBullet.EntityResult> findEntitiesOnRaySegmented(Projectile bulletEntity, Vec3 startVec, Vec3 endVec,
                                                                                    boolean skipSameVehiclePassengers) {
        List<EntityKineticBullet.EntityResult> hits = new ArrayList<>();
        double total = startVec.distanceTo(endVec);
        if (total <= 1.0E-6D) {
            return hits;
        }
        Vec3 direction = endVec.subtract(startVec).scale(1.0D / total);
        Set<Entity> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (double offset = 0; offset < total; offset += RAY_SEGMENT_LENGTH) {
            double segmentEnd = Math.min(offset + RAY_SEGMENT_LENGTH, total);
            Vec3 segmentStart = startVec.add(direction.scale(offset));
            Vec3 segmentEndVec = startVec.add(direction.scale(segmentEnd));
            for (EntityKineticBullet.EntityResult result : findEntitiesOnRay(bulletEntity, segmentStart, segmentEndVec, skipSameVehiclePassengers)) {
                // 相邻段的外扩包围盒可能重复命中同一实体，按引用去重
                if (seen.add(result.getEntity())) {
                    hits.add(result);
                }
            }
            // 单目标模式：段按距离递增，当前段有结果即为答案
            if (!hits.isEmpty() && skipSameVehiclePassengers) {
                break;
            }
        }
        if (hits.size() > 1) {
            hits.sort(Comparator.comparingDouble(result -> result.getHitPos().distanceToSqr(startVec)));
        }
        return hits;
    }

    @Nullable
    protected static EntityKineticBullet.EntityResult getHitResult(Projectile bulletEntity, Entity entity, Vec3 startVec, Vec3 endVec) {
        if (isBulletDamageIgnored(entity)) {
            return null;
        }
        // Filter before picking the nearest hit, so an ignored ally cannot hide an enemy behind it.
        Entity owner = bulletEntity.getOwner();
        if (AmmoConfig.IGNORE_TEAM_FRIENDLY_FIRE.get() && owner != null) {
            Team team = owner.getTeam();
            if (team != null && team.isAlliedTo(entity.getTeam()) && !team.isAllowFriendlyFire()) {
                return null;
            }
        }
        AABB boundingBox = HitboxHelper.getFixedBoundingBox(entity, bulletEntity.getOwner());
        // 计算射线与实体 boundingBox 的交点
        Vec3 hitPos = boundingBox.clip(startVec, endVec).orElse(null);
        // 爆头判定
        if (hitPos == null) {
            return null;
        }
        Vec3 hitBoxPos = hitPos.subtract(entity.position());
        ResourceLocation entityId = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        // 有配置的调用配置
        if (entityId != null) {
            AABB aabb = HeadShotAABBConfigRead.getAABB(entityId);
            if (aabb != null) {
                return new EntityKineticBullet.EntityResult(entity, hitPos, aabb.contains(hitBoxPos));
            }
        }
        // 没有配置的默认给一个
        boolean headshot = false;
        float eyeHeight = entity.getEyeHeight();
        if ((eyeHeight - 0.25) < hitBoxPos.y && hitBoxPos.y < (eyeHeight + 0.25)) {
            headshot = true;
        }
        return new EntityKineticBullet.EntityResult(entity, hitPos, headshot);
    }

    public static boolean isBulletDamageIgnored(@Nullable Entity entity) {
        if (entity == null || !AmmoConfig.ENABLE_BULLET_DAMAGE_IGNORE_LIST.get()) {
            return false;
        }
        Entity core = entity instanceof PartEntity<?> part ? part.getParent() : entity;
        ResourceLocation entityId = ForgeRegistries.ENTITY_TYPES.getKey(core.getType());
        return entityId != null && AmmoConfig.BULLET_DAMAGE_IGNORE_LIST.get().contains(entityId.toString());
    }
}
