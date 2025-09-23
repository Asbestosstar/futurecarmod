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

    // Opcional: mantener lógica simple de daño/hurt similar al Boat original
    if (this.getHurtTime() > 0) this.setHurtTime(this.getHurtTime() - 1);
    if (this.getDamage() > 0.0F) this.setDamage(this.getDamage() - 1.0F);

    // Control de giro (más lento si vamos rápido)
    float yaw = this.getYRot();
    Vec3 vel = this.getDeltaMovement();
    double horizSpeed = Math.hypot(vel.x, vel.z);

    float turn = (float)(TURN_SPEED_BASE * (1.0D - Math.min(horizSpeed / MAX_SPEED, 0.9D)));
    if (this.inputLeft)  yaw -= turn;
    if (this.inputRight) yaw += turn;
    this.setYRot(yaw);

    // Aceleración / marcha atrás
    double target = 0.0D;
    if (this.inputForward) target += ACCEL;
    if (this.inputBack)    target -= REVERSE_ACC;

    // Suavizado del throttle
    this.throttle = Mth.clamp((float)(this.throttle + (target - this.throttle) * 0.2F), (float)-REVERSE_ACC, (float)MAX_SPEED);

    double rad = Math.toRadians(this.getYRot());
    double ax = -Math.sin(rad) * this.throttle;
    double az =  Math.cos(rad) * this.throttle;

    // Detectar "vuelo" si la velocidad horizontal es alta
    boolean flying = Math.hypot(vel.x + ax, vel.z + az) > FLY_THRESHOLD;
    if (flying) {
        this.setNoGravity(true);  // No gravity when flying
        vel = vel.add(ax, FLY_LIFT, az);
        vel = vel.multiply(AIR_FRICTION, 1.0D, AIR_FRICTION);

        // If not moving forward, apply a slight downward force to simulate descent
        if (!this.inputForward) {
            vel = vel.add(0.0D, -0.02D, 0.0D);  // Apply gentle downward force when not moving forward
        }

        // Limit the maximum height to 15 blocks
        if (this.getY() > 15.0D) {  // Max height cap set to 15 blocks
            vel = vel.add(0.0D, -0.05D, 0.0D);  // Apply downward force if altitude exceeds 15 blocks
        }
        
    } else {
        this.setNoGravity(false);  // Gravity is re-enabled when not flying
        vel = vel.add(ax, 0.0D, az);
        vel = vel.multiply(GROUND_FRICTION, 1.0D, GROUND_FRICTION);
    }

    // Limitar velocidad horizontal
    double newH = Math.hypot(vel.x, vel.z);
    if (newH > MAX_SPEED) {
        double scale = MAX_SPEED / newH;
        vel = new Vec3(vel.x * scale, vel.y, vel.z * scale);
    }

    this.setDeltaMovement(vel);
    this.move(MoverType.SELF, this.getDeltaMovement());

    // Los pasajeros serán posicionados por el motor; si quieres ajustes finos puedes llamar a positionRider(...)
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
