package com.asbestosstar.futurecar;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class FutureCarEntity extends Boat {

    // controles (los llenamos desde setInput)
    private boolean inputLeft, inputRight, inputForward, inputBack;
    private double throttle = 0.0D;

    // parámetros tunables
    private static final double MAX_SPEED = 1.8D;
    private static final double ACCEL = 0.14D;
    private static final double REVERSE_ACC = 0.06D;
    private static final double TURN_SPEED_BASE = 4.0D; // grados/tick
    private static final double FLY_THRESHOLD = 0.9D;   // velocidad horizontal para empezar a volar
    private static final double FLY_LIFT = 0.08D;
    private static final double GROUND_FRICTION = 0.86D;
    private static final double AIR_FRICTION = 0.99D;

    public FutureCarEntity(EntityType<? extends Boat> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    // Capturamos inputs que envía el cliente (Boat usa este método)
    @Override
    public void setInput(boolean pLeft, boolean pRight, boolean pUp, boolean pDown) {
        this.inputLeft = pLeft;
        this.inputRight = pRight;
        this.inputForward = pUp;
        this.inputBack = pDown;
    }

@Override
public void tick() {
    super.baseTick();

    // Optional: keep Boat-like damage logic
    if (this.getHurtTime() > 0) this.setHurtTime(this.getHurtTime() - 1);
    if (this.getDamage() > 0.0F) this.setDamage(this.getDamage() - 1.0F);

    // Steering slower at high speed
    float yaw = this.getYRot();
    Vec3 vel = this.getDeltaMovement();
    double horizSpeed = Math.hypot(vel.x, vel.z);

    float turn = (float)(TURN_SPEED_BASE * (1.0D - Math.min(horizSpeed / MAX_SPEED, 0.9D)));
    if (this.inputLeft)  yaw -= turn;
    if (this.inputRight) yaw += turn;
    this.setYRot(yaw);

    // Throttle target
    double target = 0.0D;
    if (this.inputForward) target += ACCEL;
    if (this.inputBack)    target -= REVERSE_ACC;

    // Smooth throttle
    this.throttle = Mth.clamp(
        (float)(this.throttle + (target - this.throttle) * 0.2F),
        (float)-REVERSE_ACC, (float)MAX_SPEED
    );

    double rad = Math.toRadians(this.getYRot());
    double ax = -Math.sin(rad) * this.throttle;
    double az =  Math.cos(rad) * this.throttle;

    // Predict flying condition based on next horizontal speed
    boolean flying = Math.hypot(vel.x + ax, vel.z + az) > FLY_THRESHOLD;

    if (flying) {
        this.setNoGravity(true);

        // --- Cap height to ground + 15 ---
        int gx = Mth.floor(this.getX());
        int gz = Mth.floor(this.getZ());
        // Use MOTION_BLOCKING_NO_LEAVES so we consider solid ground / fluids like Boat does
        int groundY = this.level().getHeight(
            net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz
        );
        double maxY = groundY + 15.0D;

        // Vertical control:
        // Only add lift when holding forward AND we’re under the cap
        double liftY = 0.0D;
        if (this.inputForward && this.getY() + 0.25D < maxY) {
            liftY += FLY_LIFT; // climb only while pressing forward
        }

        // If not pressing forward, gently descend
        if (!this.inputForward) {
            liftY -= 0.03D; // gentle sink when coasting in air
        }

        // If we are at/above the cap, prevent further ascent and bias downward a bit
        if (this.getY() >= maxY) {
            // Cancel upward velocity and nudge down to stick near the cap
            if (vel.y > 0.0D) {
                vel = new Vec3(vel.x, Math.min(vel.y, 0.0D), vel.z);
            }
            liftY -= 0.04D; // stronger downward bias at/above cap
        }

        // Apply forces & air drag
        vel = vel.add(ax, liftY, az);
        vel = vel.multiply(AIR_FRICTION, 1.0D, AIR_FRICTION);
    } else {
        this.setNoGravity(false);
        // Ground movement & friction
        vel = vel.add(ax, 0.0D, az);
        vel = vel.multiply(GROUND_FRICTION, 1.0D, GROUND_FRICTION);
    }

    // Clamp horizontal speed
    double newH = Math.hypot(vel.x, vel.z);
    if (newH > MAX_SPEED) {
        double scale = MAX_SPEED / newH;
        vel = new Vec3(vel.x * scale, vel.y, vel.z * scale);
    }

    this.setDeltaMovement(vel);
    this.move(MoverType.SELF, this.getDeltaMovement());
}




    @Override
    public Item getDropItem() {
        // Cambia por el item de tu mod
        return Items.MINECART;
    }

    // Persistencia simple del throttle
    @Override
    protected void addAdditionalSaveData(CompoundTag nbt) {
        super.addAdditionalSaveData(nbt);
        nbt.putDouble("FutureCarThrottle", this.throttle);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag nbt) {
        super.readAdditionalSaveData(nbt);
        if (nbt.contains("FutureCarThrottle")) this.throttle = nbt.getDouble("FutureCarThrottle");
    }
}
