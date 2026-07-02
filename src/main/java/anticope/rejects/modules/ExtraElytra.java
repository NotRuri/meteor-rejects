package anticope.rejects.modules;

import anticope.rejects.MeteorRejectsAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class ExtraElytra extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> instantFly = sgGeneral.add(new BoolSetting.Builder()
            .name("instant-fly")
            .description("Jump to fly, no weird double-jump needed!")
            .defaultValue(true)
            .build()
    );

    private final Setting<Boolean> speedCtrl = sgGeneral.add(new BoolSetting.Builder()
            .name("speed-ctrl")
            .description("""
                    Control your speed with the Forward and Back keys.
                    (default: W and S)
                    No fireworks needed!""")
            .defaultValue(true)
            .build()
    );

    private final Setting<Double> speedAcceleration = sgGeneral.add(new DoubleSetting.Builder()
            .name("speed-acceleration")
            .description("How much speed is added or removed each tick while using speed control.")
            .defaultValue(0.05)
            .min(0.0)
            .sliderRange(0.0, 0.2)
            .visible(speedCtrl::get)
            .build()
    );

    private final Setting<Double> speedMax = sgGeneral.add(new DoubleSetting.Builder()
            .name("speed-max")
            .description("Max elytra speed in blocks per second.")
            .defaultValue(33.5)
            .min(0.0)
            .sliderRange(0.0, 200.0)
            .build()
    );

    private final Setting<Boolean> heightCtrl = sgGeneral.add(new BoolSetting.Builder()
            .name("height-ctrl")
            .description("""
                    Control your height with the Jump and Sprint keys.
                    (default: Spacebar and Ctrl)
                    No fireworks needed!""")
            .defaultValue(false)
            .build()
    );

    private final Setting<Boolean> stopInWater = sgGeneral.add(new BoolSetting.Builder()
            .name("stop-in-water")
            .description("Stop flying in water")
            .defaultValue(true)
            .build()
    );

    private int jumpTimer;

    @Override
    public void onActivate() {
        jumpTimer = 0;
    }

    public ExtraElytra() {
        super(MeteorRejectsAddon.CATEGORY, "extra-elytra", "Easier elytra");
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (jumpTimer > 0)
            jumpTimer--;

        ItemStack chest = mc.player.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.getItem() != Items.ELYTRA)
            return;

        if (mc.player.isFallFlying()) {
            if (stopInWater.get() && mc.player.isInWater()) {
                sendStartStopPacket();
                return;
            }
            controlSpeed();
            controlHeight();
            return;
        }

        if (chest.getDamageValue() < chest.getMaxDamage() - 1 && mc.options.keyJump.isDown())
            doInstantFly();
    }

    private void sendStartStopPacket() {
        ServerboundPlayerCommandPacket packet = new ServerboundPlayerCommandPacket(mc.player,
                ServerboundPlayerCommandPacket.Action.START_FALL_FLYING);
        mc.player.connection.send(packet);
    }

    private void controlHeight() {
        if (!heightCtrl.get())
            return;

        Vec3 v = mc.player.getDeltaMovement();

        if (mc.options.keyJump.isDown())
            mc.player.setDeltaMovement(v.x, v.y + 0.08, v.z);
        else if (mc.options.keySprint.isDown())
            mc.player.setDeltaMovement(v.x, v.y - 0.04, v.z);
    }

    private void controlSpeed() {
        if (!speedCtrl.get())
            return;

        double acceleration = speedAcceleration.get();
        float yaw = (float) Math.toRadians(mc.player.getYRot());
        Vec3 forward = new Vec3(-Mth.sin(yaw) * acceleration, 0,
                Mth.cos(yaw) * acceleration);

        Vec3 vel = mc.player.getDeltaMovement();
        double maxSpeed = speedMax.get() / 20.0;

        if (mc.options.keyUp.isDown()) {
            vel = vel.add(forward);
        } else if (mc.options.keyDown.isDown()) {
            vel = vel.subtract(forward);
        }

        double horizontal = Math.hypot(vel.x, vel.z);
        if (horizontal > maxSpeed) {
            double scale = maxSpeed / horizontal;
            vel = new Vec3(vel.x * scale, vel.y, vel.z * scale);
        }

        mc.player.setDeltaMovement(vel);
    }

    private void doInstantFly() {
        if (!instantFly.get())
            return;

        if (jumpTimer <= 0) {
            jumpTimer = 20;
            mc.player.setJumping(false);
            mc.player.setSprinting(true);
            mc.player.jumpFromGround();
        }

        sendStartStopPacket();
    }
}
