// SPDX-License-Identifier: LGPL-3.0-only
package com.aethelzero.entity;

// 三大 Boss 共用实体：阶段、血条与掉落由数据区分，模型暂借人形模型加原创贴图。

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnReason;
import java.util.UUID;

/** 三阶段 Boss 共用基类：血量阶段加速与增伤，Boss 血条同步。 */
public class CorridorBoss extends Monster {
    private final ServerBossEvent bossEvent;
    private int abilityCooldown;
    /** 二周目标记走实体标签持久化，区块重载不会重复叠加数值。 */
    private static final String NGPLUS_TAG = "aethelzero_ngplus";
    private boolean ngPlus;

    public CorridorBoss(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.bossEvent = new ServerBossEvent(UUID.randomUUID(), getDisplayName(), barColor(type),
                BossEvent.BossBarOverlay.NOTCHED_10);
        this.bossEvent.setDarkenScreen(true);
        this.xpReward = 200;
    }

    /** 每个 Boss 专属血条颜色，与贴图发光色对应。 */
    private static BossEvent.BossBarColor barColor(EntityType<?> type) {
        String id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
        return switch (id) {
            case "mechanical_sentry" -> BossEvent.BossBarColor.YELLOW;
            case "sporeglow_altar", "stillwood_ancient" -> BossEvent.BossBarColor.GREEN;
            case "refract_warden" -> BossEvent.BossBarColor.BLUE;
            default -> BossEvent.BossBarColor.PURPLE;
        };
    }

    public static AttributeSupplier.Builder createAttributes(double health, double damage, double speed) {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, health)
                .add(Attributes.ATTACK_DAMAGE, damage)
                .add(Attributes.MOVEMENT_SPEED, speed)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false));
        goalSelector.addGoal(7, new RandomStrollGoal(this, 0.8));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 12.0f));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** 阶段：1 为满血，2 为半血以下，3 为四分之一以下。 */
    public int phase() {
        float ratio = getHealth() / getMaxHealth();
        return ratio > 0.5f ? 1 : (ratio > 0.25f ? 2 : 3);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        maybeApplyNgPlus();
        bossEvent.setProgress(getHealth() / getMaxHealth());
        int phase = phase();
        bossEvent.setName(getDisplayName().copy().append(
                Component.literal(" · " + new String[]{"I", "II", "III"}[phase - 1]
                        + (ngPlus ? " · NG+" : ""))));
        if (phase == 3) bossEvent.setColor(BossEvent.BossBarColor.RED);
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.setBaseValue(0.28 + phase * 0.04);
        if (!(level() instanceof ServerLevel serverLevel) || getTarget() == null) return;
        if (--abilityCooldown > 0) return;
        // 阶段技能：二阶段召小怪，三阶段冲击波。冷却防刷屏，联机只在服务端判定。
        if (phase == 2) {
            abilityCooldown = ngPlus ? 110 : 160;
            summonMinions(serverLevel);
        } else if (phase == 3) {
            abilityCooldown = ngPlus ? 75 : 110;
            shockwave(serverLevel);
        } else {
            abilityCooldown = 20;
        }
    }

    /**
     * 二周目强化：Boss 满血时，32 格内有玩家带着回廊典籍（通关证明）就进入 NG+：
     * 生命 ×1.6、攻击 ×1.3、经验 200→600、阶段技能冷却缩短，死亡额外掉 2 枚时序碎片。
     * 只在满血触发，打到一半典籍玩家才到场不会把 Boss 回满；标签持久化防重载重复叠加。
     */
    private void maybeApplyNgPlus() {
        if (ngPlus) return;
        if (ngPlusApplied()) {
            ngPlus = true;
            this.xpReward = 600;
            return;
        }
        if (!(level() instanceof ServerLevel serverLevel) || tickCount % 20 != 0) return;
        if (getHealth() < getMaxHealth() * 0.99f) return;
        for (ServerPlayer player : serverLevel.getEntitiesOfClass(
                ServerPlayer.class, getBoundingBox().inflate(32))) {
            if (!hasCodex(player)) continue;
            var health = getAttribute(Attributes.MAX_HEALTH);
            var damage = getAttribute(Attributes.ATTACK_DAMAGE);
            if (health != null) health.setBaseValue(health.getBaseValue() * 1.6);
            if (damage != null) damage.setBaseValue(damage.getBaseValue() * 1.3);
            setHealth(getMaxHealth());
            this.xpReward = 600;
            addTag(NGPLUS_TAG);
            ngPlus = true;
            serverLevel.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.5, getZ(),
                    40, 1.0, 0.8, 1.0, 0.05);
            serverLevel.playSound(null, blockPosition(), SoundEvents.EVOKER_CAST_SPELL,
                    SoundSource.HOSTILE, 1.0f, 0.6f);
            player.sendOverlayMessage(Component.translatable("message.aethelzero.boss_ngplus"));
            return;
        }
    }


    /** 26.x 无 getTags：用生命上限是否已被放大判断 NG+ 是否已应用（属性随实体存档）。 */
    private boolean ngPlusApplied() {
        var health = getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return false;
        String id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath();
        double base = switch (id) {
            case "sporeglow_altar" -> 320;
            case "corridor_sovereign" -> 500;
            case "stillwood_ancient" -> 260;
            case "refract_warden" -> 300;
            default -> 200;
        };
        return health.getBaseValue() > base * 1.3;
    }

    private static boolean hasCodex(ServerPlayer player) {
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;
            var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (id != null && "aethelzero".equals(id.getNamespace())
                    && "corridor_codex".equals(id.getPath())) return true;
        }
        return false;
    }

    @Override
    public void die(DamageSource source) {
        if ((ngPlus || ngPlusApplied()) && !level().isClientSide()) {
            net.minecraft.world.item.Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(
                        net.minecraft.resources.Identifier.fromNamespaceAndPath("aethelzero", "chrono_shard"));
                if (item != null) {
                    level().addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(
                            level(), getX(), getY() + 0.5, getZ(),
                            new net.minecraft.world.item.ItemStack(item, 2)));
                }
        }
        super.die(source);
    }

    private void summonMinions(ServerLevel level) {
        long nearby = level.getEntitiesOfClass(Monster.class, getBoundingBox().inflate(18),
                mob -> mob != this && !(mob instanceof CorridorBoss)).size();
        if (nearby >= 6) return;
        String id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath();
        EntityType<? extends Monster> minion = switch (id) {
            case "sporeglow_altar" -> (EntityType<? extends Monster>) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("spider"));
            case "stillwood_ancient" -> (EntityType<? extends Monster>) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("zombie"));
            case "refract_warden" -> (EntityType<? extends Monster>) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("drowned"));
            case "corridor_sovereign" -> (EntityType<? extends Monster>) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("endermite"));
            default -> (EntityType<? extends Monster>) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("skeleton"));
        };
        for (int i = 0; i < 2; i++) {
            Monster mob = minion.create(level, null, blockPosition(), EntitySpawnReason.EVENT, false, false);
            if (mob == null) continue;
            mob.snapTo(getX() + (random.nextDouble() - 0.5) * 6,
                    getY() + 1, getZ() + (random.nextDouble() - 0.5) * 6,
                    random.nextFloat() * 360, 0);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(blockPosition()),
                    EntitySpawnReason.EVENT, null);
            mob.setTarget(getTarget());
            level.addFreshEntity(mob);
        }
        level.sendParticles(ParticleTypes.SOUL, getX(), getY() + 1.5, getZ(),
                30, 1.2, 0.8, 1.2, 0.03);
        level.playSound(null, blockPosition(), SoundEvents.EVOKER_CAST_SPELL,
                SoundSource.HOSTILE, 1.0f, 0.8f);
    }

    private void shockwave(ServerLevel level) {
        for (Player player : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(7))) {
            if (player.isSpectator() || player.isCreative()) continue;
            double dx = player.getX() - getX();
            double dz = player.getZ() - getZ();
            double dist = Math.max(0.5, Math.sqrt(dx * dx + dz * dz));
            player.hurtServer(level, damageSources().mobAttack(this), 4.0f);
            player.setDeltaMovement(dx / dist * 1.1, 0.55, dz / dist * 1.1);
            if (player instanceof ServerPlayer serverPlayer) serverPlayer.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(serverPlayer));
        }
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.5, getZ(),
                18, 2.5, 0.4, 2.5, 0.02);
        level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(),
                SoundSource.HOSTILE, 0.8f, 1.2f);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossEvent.removePlayer(player);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public Component getDisplayName() {
        return super.getDisplayName();
    }
}
