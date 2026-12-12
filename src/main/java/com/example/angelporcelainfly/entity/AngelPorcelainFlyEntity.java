package com.example.angelporcelainfly.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class AngelPorcelainFlyEntity extends PathfinderMob implements FlyingAnimal {

    private static final EntityDataAccessor<Boolean> STATUE_MODE =
            SynchedEntityData.defineId(AngelPorcelainFlyEntity.class, EntityDataSerializers.BOOLEAN);

    // 背後白金光核心粒子（白金高光 -> 暖金色）
    private static final DustColorTransitionOptions BACK_HALO_PARTICLE =
            new DustColorTransitionOptions(
                    new Vector3f(1.00F, 0.98F, 0.92F),
                    new Vector3f(0.95F, 0.80F, 0.38F),
                    0.95F
            );

    // 周身漂浮微塵粒子（較小粒徑、柔和金白光塵）
    private static final DustColorTransitionOptions FLOATING_MOTE_PARTICLE =
            new DustColorTransitionOptions(
                    new Vector3f(1.00F, 0.98F, 0.94F),
                    new Vector3f(0.92F, 0.74F, 0.34F),
                    0.68F
            );

    private float flightTilt = 0.0F;
    private float prevFlightTilt = 0.0F;
    private float wingFlapPhase = 0.0F;
    private float prevWingFlapPhase = 0.0F;

    public AngelPorcelainFlyEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.setNoGravity(true);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0D)
                .add(Attributes.FLYING_SPEED, 0.45D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATUE_MODE, false);
    }

    public boolean isStatueMode() {
        return this.entityData.get(STATUE_MODE);
    }

    public void setStatueMode(boolean statueMode) {
        this.entityData.set(STATUE_MODE, statueMode);
        this.setNoAi(statueMode);
        if (statueMode) {
            this.setDeltaMovement(Vec3.ZERO);
            this.flightTilt = 0.0F;
            this.prevFlightTilt = 0.0F;
        } else {
            this.setNoGravity(true);
        }
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new WaterAvoidingRandomFlyingGoal(this, 1.0D));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player.isShiftKeyDown()) {
            if (!this.level().isClientSide) {
                boolean next = !this.isStatueMode();
                this.setStatueMode(next);
                this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, next ? 0.85F : 1.2F);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void tick() {
        super.tick();
        this.prevFlightTilt = this.flightTilt;
        this.prevWingFlapPhase = this.wingFlapPhase;

        if (this.isStatueMode()) {
            this.flightTilt = 0.0F;
            return;
        }

        Vec3 delta = this.getDeltaMovement();
        double horizontalSpeed = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        float targetTilt = (float) Mth.clamp(horizontalSpeed * 2.2D, 0.0D, 0.32D);
        if (this.isFlying()) {
            targetTilt = Math.max(targetTilt, 0.10F);
        }
        this.flightTilt = Mth.lerp(0.15F, this.flightTilt, targetTilt);

        float speedFactor = Mth.clamp(this.flightTilt / 0.30F, 0.0F, 1.0F);
        float flapSpeed = Mth.lerp(speedFactor, 0.24F, 0.46F);
        this.wingFlapPhase += flapSpeed;

        if (this.level().isClientSide) {
            this.spawnFloatingPlatinumParticles(horizontalSpeed, flapSpeed);
        }
    }

    /**
     * 三層白金光與周身漂浮粒子：
     * 1. 背後白金光核心光暈與飛行拖尾
     * 2. 周身無重力緩慢螺旋上升的漂浮光塵（漂浮粒子）+ END_ROD 星芒點綴
     * 3. 隨振翅節奏從左右翼尖散落的微光粒子
     */
    private void spawnFloatingPlatinumParticles(double horizontalSpeed, float flapSpeed) {
        float yawRad = this.yBodyRot * Mth.DEG_TO_RAD;
        double backX = Math.sin(yawRad);
        double backZ = -Math.cos(yawRad);
        double rightX = Math.cos(yawRad);
        double rightZ = Math.sin(yawRad);

        // 1. 背後白金光核心粒子
        if (this.tickCount % 2 == 0 || horizontalSpeed > 0.05D) {
            double px = this.getX() + backX * 0.30D + (this.random.nextDouble() - 0.5D) * 0.32D;
            double py = this.getY() + 0.92D + (this.random.nextDouble() - 0.5D) * 0.34D;
            double pz = this.getZ() + backZ * 0.30D + (this.random.nextDouble() - 0.5D) * 0.32D;

            this.level().addParticle(
                    BACK_HALO_PARTICLE,
                    px, py, pz,
                    backX * 0.025D,
                    0.010D,
                    backZ * 0.025D
            );
        }

        // 2. 周身漂浮粒子（低速螺旋緩升，環繞天使周圍）
        if (this.tickCount % 2 == 0) {
            double angle = this.random.nextDouble() * Math.PI * 2.0D;
            double radius = 0.45D + this.random.nextDouble() * 0.80D;
            double px = this.getX() + Math.cos(angle) * radius;
            double py = this.getY() + 0.35D + this.random.nextDouble() * 1.40D;
            double pz = this.getZ() + Math.sin(angle) * radius;

            double driftX = -Math.sin(angle) * 0.008D + (this.random.nextDouble() - 0.5D) * 0.005D;
            double driftY = 0.012D + this.random.nextDouble() * 0.012D;
            double driftZ = Math.cos(angle) * 0.008D + (this.random.nextDouble() - 0.5D) * 0.005D;

            this.level().addParticle(FLOATING_MOTE_PARTICLE, px, py, pz, driftX, driftY, driftZ);
        }

        // 週期性柔和星芒點綴（END_ROD）
        if (this.tickCount % 8 == 0) {
            double angle = this.random.nextDouble() * Math.PI * 2.0D;
            double radius = 0.50D + this.random.nextDouble() * 0.70D;
            double px = this.getX() + Math.cos(angle) * radius;
            double py = this.getY() + 0.55D + this.random.nextDouble() * 1.15D;
            double pz = this.getZ() + Math.sin(angle) * radius;

            this.level().addParticle(
                    ParticleTypes.END_ROD,
                    px, py, pz,
                    (this.random.nextDouble() - 0.5D) * 0.006D,
                    0.015D,
                    (this.random.nextDouble() - 0.5D) * 0.006D
            );
        }

        // 3. 振翅下拍瞬間，從左右翼尖釋放漂浮微光
        float prevSin = Mth.sin(this.prevWingFlapPhase);
        float currSin = Mth.sin(this.wingFlapPhase);
        if (prevSin < 0.0F && currSin >= 0.0F) {
            for (int side : new int[]{-1, 1}) {
                double span = 0.68D * side;
                double wx = this.getX() + backX * 0.24D + rightX * span;
                double wy = this.getY() + 1.05D;
                double wz = this.getZ() + backZ * 0.24D + rightZ * span;

                this.level().addParticle(
                        FLOATING_MOTE_PARTICLE,
                        wx, wy, wz,
                        rightX * side * 0.016D,
                        -0.005D,
                        rightZ * side * 0.016D
                );
            }
        }
    }

    public float getFlightTilt(float partialTick) {
        if (this.isStatueMode()) {
            return 0.0F;
        }
        return Mth.lerp(partialTick, this.prevFlightTilt, this.flightTilt);
    }

    @Override
    public boolean isFlying() {
        return !this.isStatueMode() && !this.onGround();
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("StatueMode", this.isStatueMode());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("StatueMode")) {
            this.setStatueMode(tag.getBoolean("StatueMode"));
        }
    }
}
