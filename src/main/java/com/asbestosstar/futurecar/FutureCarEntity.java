package com.asbestosstar.futurecar;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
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
    private static final double FLY_THRESHOLD = 0.7D;   // velocidad horizontal para empezar a volar
    private static final double FLY_LIFT = 0.08D;
    private static final double GROUND_FRICTION = 0.86D;
    private static final double AIR_FRICTION = 0.99D;
    public int fuel=6000;

    public FutureCarEntity(EntityType<? extends Boat> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
        this.setMaxUpStep(1.1F); // <-- NEW: step up ~1-block ledges smoothly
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
    this.setNoGravity(false);
    // Solar/charger fuel logic
    if (this.level().dayTime() < 13000 || this.isNearCharger()) {
        charge();
    }

    // Make car yaw follow the driver's camera
    syncYawToDriver();

    // If a player is driving, ignore A/D steering keys from Boat input
    if (this.getControllingPassenger() instanceof Player) {
        this.inputLeft = false;
        this.inputRight = false;
    }

    // Boat-like damage timers
    if (this.getHurtTime() > 0) this.setHurtTime(this.getHurtTime() - 1);
    if (this.getDamage() > 0.0F) this.setDamage(this.getDamage() - 1.0F);

    float yaw = this.getYRot();
    Vec3 vel = this.getDeltaMovement();
    double horizSpeed = Math.hypot(vel.x, vel.z);

    // Speed-sensitive “boat-y” turning (kept as you had it)
    float turn = (float) (TURN_SPEED_BASE * (1.0D - Math.min(horizSpeed / MAX_SPEED, 0.9D)));
    if (this.inputLeft)  yaw -= turn;
    if (this.inputRight) yaw += turn;
    this.setYRot(yaw);

    // Throttle smoothing
    double target = 0.0D;
    if (this.inputForward) target += ACCEL;
    if (this.inputBack)    target -= REVERSE_ACC;

    this.throttle = Mth.clamp(
        (float) (this.throttle + (target - this.throttle) * 0.2F),
        (float) -REVERSE_ACC, (float) MAX_SPEED
    );

    double rad = Math.toRadians(this.getYRot());
    double ax = -Math.sin(rad) * this.throttle;
    double az =  Math.cos(rad) * this.throttle;

    // --- WATER SKIM ASSIST (prevents sinking; helps start flight over water) ---
    if (this.isInWater() && charged()) {
        if (this.inputForward) {
            // Nudge upward so we break the surface; tune 0.08–0.12 if needed
            vel = vel.add(0.0D, 0.08D, 0.0D);
        }
        // Reduce horizontal damping while wet so we can gain speed
        vel = new Vec3(vel.x * 0.97D, vel.y, vel.z * 0.97D);
    }
    // --- /WATER SKIM ASSIST ---

    // Predict flying condition based on next horizontal speed (easier if wet)
    double threshold = FLY_THRESHOLD;
    if (this.isInWater()) threshold *= 0.75D; // lower bar to lift off from water
    boolean flying = Math.hypot(vel.x + ax, vel.z + az) > threshold;

    if (flying && charged()) {
        if (this.level().dayTime() > 13000) {
            fuel = fuel - 1;
        }
        this.setNoGravity(true);

        // Height cap: 15 blocks above WORLD_SURFACE (land OR water)
        int gx = Mth.floor(this.getX());
        int gz = Mth.floor(this.getZ());
        int surfaceY = this.level().getHeight(
            net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, gx, gz
        );
        double maxY = surfaceY + 15.0D;

        double liftY = 0.0D;
        if (this.inputForward && this.getY() + 0.25D < maxY) liftY += FLY_LIFT;
        if (!this.inputForward) liftY -= 0.03D;
        if (this.getY() >= maxY) {
            if (vel.y > 0.0D) vel = new Vec3(vel.x, Math.min(vel.y, 0.0D), vel.z);
            liftY -= 0.04D;
        }

        // Apply forces & air drag
        vel = vel.add(ax, liftY, az);
        vel = vel.multiply(AIR_FRICTION, 1.0D, AIR_FRICTION);

    } else {
        this.setNoGravity(false);

        // ---- soft-obstacle trimming (grass/kelp/seagrass/lilypads) ----
        clearSoftObstacles();
        // ----------------------------------------------------------------

        // Ground movement
        vel = vel.add(ax, 0.0D, az);

        // Hill assist (lip hop)
        if (this.onGround() && this.inputForward) {
            double lookDist = 0.6D;
            double nx = this.getX() + (-Math.sin(rad)) * lookDist;
            double nz = this.getZ() + ( Math.cos(rad)) * lookDist;

            int gxHere  = Mth.floor(this.getX());
            int gzHere  = Mth.floor(this.getZ());
            int gxAhead = Mth.floor(nx);
            int gzAhead = Mth.floor(nz);

            int groundHere = this.level().getHeight(
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                gxHere, gzHere
            );
            int groundAhead = this.level().getHeight(
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                gxAhead, gzAhead
            );

            int rise = groundAhead - groundHere;
            if (rise > 0 && rise <= 2) {
                vel = vel.add(0.0D, 0.08D * rise, 0.0D);
                vel = vel.multiply(0.98D, 1.0D, 0.98D);
            }
        }

        // Takeoff assist from high ground: small hop when almost fast enough
        double predictedH = Math.hypot(vel.x, vel.z);
        if (this.inputForward && charged() && predictedH > (threshold * 0.85D)) {
            vel = vel.add(0.0D, 0.035D, 0.0D);
        }

        // Ground friction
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


private void clearSoftObstacles() {
    // Small box ahead of the car at about bumper height
    double ahead = 0.7D;     // how far to look forward
    double halfW = this.getBbWidth() * 0.55D;
    double yMid  = this.getY() + 0.3D; // tweak if your model is taller/shorter

    double rad = Math.toRadians(this.getYRot());
    double fx = -Math.sin(rad) * ahead;
    double fz =  Math.cos(rad) * ahead;

    double minX = Math.min(this.getX(), this.getX() + fx) - halfW;
    double maxX = Math.max(this.getX(), this.getX() + fx) + halfW;
    double minZ = Math.min(this.getZ(), this.getZ() + fz) - halfW;
    double maxZ = Math.max(this.getZ(), this.getZ() + fz) + halfW;

    int x0 = Mth.floor(minX);
    int x1 = Mth.floor(maxX);
    int z0 = Mth.floor(minZ);
    int z1 = Mth.floor(maxZ);
    int y0 = Mth.floor(yMid - 0.6D);
    int y1 = Mth.floor(yMid + 0.6D);

    for (int x = x0; x <= x1; x++) {
        for (int z = z0; z <= z1; z++) {
            for (int y = y0; y <= y1; y++) {
                BlockPos pos = new BlockPos(x, y, z);
                var state = this.level().getBlockState(pos);
                var b = state.getBlock();

                // Skip if air/empty
                if (state.isAir()) continue;

                // Whitelist of “soft” obstacles to clear
                if (b == net.minecraft.world.level.block.Blocks.GRASS
                 || b == net.minecraft.world.level.block.Blocks.FERN
                 || b == net.minecraft.world.level.block.Blocks.DEAD_BUSH
                 || b == net.minecraft.world.level.block.Blocks.SEAGRASS
                 || b == net.minecraft.world.level.block.Blocks.TALL_SEAGRASS
                 || b == net.minecraft.world.level.block.Blocks.KELP
                 || b == net.minecraft.world.level.block.Blocks.KELP_PLANT
                 || b == net.minecraft.world.level.block.Blocks.LILY_PAD) {

                    // remove without drops to keep it cheap
                    this.level().destroyBlock(pos, false, this);
                }
            }
        }
    }
}













private void syncYawToDriver() {
    LivingEntity driver = this.getControllingPassenger();
    if (driver instanceof Player p) {
        // Smoothly pull the car’s yaw toward the player’s camera yaw
        float target = p.getYRot();
        float current = this.getYRot();
        float newYaw = Mth.approachDegrees(current, target, 6.0F); // turn up/down for snappier/slower follow

        this.setYRot(newYaw);
        this.setYHeadRot(newYaw);
        this.setYBodyRot(newYaw);
        this.yRotO = newYaw;                // previous yaw for interpolation
        this.setRot(newYaw, this.getXRot()); // keep pitch as-is
    }
}




private void charge() {
	// TODO Auto-generated method stub
if(fuel<=6000) {	
	fuel++;
}
}

private boolean charged() {
	// TODO Auto-generated method stub
	return fuel> 0;
}

private boolean isNearCharger() {
    BlockPos pos = this.blockPosition();
    int range = 3; // 3 blocks radius
    for (int dx = -range; dx <= range; dx++) {
        for (int dy = -range; dy <= range; dy++) {
            for (int dz = -range; dz <= range; dz++) {
                BlockPos check = pos.offset(dx, dy, dz);
                Block block = this.level().getBlockState(check).getBlock();
                if (block == FutureCar.CHARGER_BLOCK.get()) {
                    return true;
                }
            }
        }
    }
    return false;
}

    @Override
    public Item getDropItem() {
        // Cambia por el item de tu mod
        return FutureCar.FUTURE_CAR_SUMMON.get();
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
        
        
        // Safety: never load with gravity disabled
        this.setNoGravity(false);

        // Optional gentle nudge down so we start descending immediately if airborne
        Vec3 v = this.getDeltaMovement();
        if (v.y >= 0.0D) this.setDeltaMovement(v.x, v.y - 0.08D, v.z);
        
    }
}
