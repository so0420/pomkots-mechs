package grcmcs.minecraft.mods.pomkotsmechs.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import grcmcs.minecraft.mods.pomkotsmechs.platform.NetworkManager;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.PomkotsVehicle;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.PomkotsVehicleBase;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import grcmcs.minecraft.mods.pomkotsmechs.util.Utils;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.Arrays;

public class UserInteractionManager {
    public static final Logger LOGGER = LoggerFactory.getLogger(PomkotsMechs.MODID);

    /** Marks a default binding in {@link Keys} as a mouse button. */
    private static final boolean MOUSE = true;

    public enum Keys {
        // キーバインドに登録したくないやつは仮にDELETEキーにマップしとく（もっとかっこいい方法考える）
        FORWARD            ((short)0b0000000000000001, InputConstants.KEY_DELETE, "none"),
        BACK               ((short)0b0000000000000010, InputConstants.KEY_DELETE, "none"),
        LEFT               ((short)0b0000000000000100, InputConstants.KEY_DELETE, "none"),
        RIGHT              ((short)0b0000000000001000, InputConstants.KEY_DELETE, "none"),
        EVASION            ((short)0b0000000000010000, InputConstants.KEY_L, "evasion"),
        JUMP               ((short)0b0000000000100000, InputConstants.KEY_B, "jump"),
        // Defaults follow the usual mech-action layout: arm weapons on the mouse buttons, shoulders on Q/E. They share
        // keys with vanilla bindings (attack, use, pick block, drop, inventory, swap offhand, quick actions); while
        // piloting, MechKeyPriority gives the press to the mech key only.
        WEAPON_ARM_R       ((short)0b0000000001000000, MOUSE, InputConstants.MOUSE_BUTTON_RIGHT, "weapon_arm_r"),
        WEAPON_ARM_L       ((short)0b0000000010000000, MOUSE, InputConstants.MOUSE_BUTTON_LEFT, "weapon_arm_l"),
        WEAPON_SHOULDER_R  ((short)0b0000000100000000, InputConstants.KEY_E, "weapon_shld_r"),
        WEAPON_SHOULDER_L  ((short)0b0000001000000000, InputConstants.KEY_Q, "weapon_shld_l"),
        LOCK               ((short)0b0000010000000000, MOUSE, InputConstants.MOUSE_BUTTON_MIDDLE, "lock"),
        MODE               ((short)0b0000100000000000, InputConstants.KEY_Y, "mode"),
        EXT1               ((short)0b0001000000000000, InputConstants.KEY_F, "ext1"),
        EXT2               ((short)0b0010000000000000, InputConstants.KEY_G, "ext2"),
        RELOAD             ((short)0b0100000000000000, InputConstants.KEY_R, "reload"),
        REPAIR             ((short)0b1000000000000000, InputConstants.KEY_COMMA, "repair");

        private final short keyID;
        private final boolean mouse;
        private final int id;
        private final String confName;

        Keys(final short keyID, final int id, final String confName) {
            this(keyID, false, id, confName);
        }

        // The dedicated server loads this enum for the key bit masks, so it must not touch client classes: the
        // InputConstants ints are inlined constants, but InputConstants.Type would be a class load (server crash).
        Keys(final short keyID, final boolean mouse, final int id, final String confName) {
            this.keyID = keyID;
            this.mouse = mouse;
            this.id = id;
            this.confName = confName;
        }

        /** False for the movement entries, which have no key mapping of their own (DELETE placeholder). */
        public boolean hasKeyMapping() {
            return this.mouse || this.id != InputConstants.KEY_DELETE;
        }

        /** True when the default binding is a mouse button, false for a keyboard key. */
        public boolean isMouse() {
            return this.mouse;
        }

        public short getKeyID() {
            return this.keyID;
        }
        public int getId() {
            return this.id;
        }
        public String getConfName() {
            return this.confName;
        }
    }

    // PORT-NOTE(26.3): key mapping categories are registered ids now; the old literal category "Pomkots-Bots" is the
    // translation of key.category.pomkotsmechs.pomkots_bots.
    public static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(PomkotsMechs.id("pomkots_bots"));

    private final TargetLocker targetLocker = TargetLocker.getInstance();
    private short prevDriverInput = 0;
    private byte prevFlightEvasionDirection = 0;
    private final float[] lastSentAimPitch = {
            Float.NaN, Float.NaN, Float.NaN, Float.NaN
    };
    private long lastAimPitchSendTick;
    /** The mech the last aim pitch was sent for; null until the first send after boarding. */
    private Pmvc01Entity lastAimPitchMech;
    private static final int AIM_PITCH_SYNC_INTERVAL_TICKS = 3;
    private static final float AIM_PITCH_SYNC_THRESHOLD_DEGREES = 0.5F;

    public UserInteractionManager() {
    }

    public void registerClient() {
        // 左クリックでの攻撃抑制
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (Utils.isRidingPomkotsControllable(player)) {
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });

        Map<Keys, KeyMapping> kbMap = new HashMap<>();

        // Opens the mech menu while piloting. The vanilla inventory key does the same, but with default bindings it
        // shares E with the right shoulder weapon, and while piloting a shared key goes to the mech key only.
        KeyMapping menuKey = new KeyMapping("mech_menu", InputConstants.Type.KEYBOARD, InputConstants.KEY_I, CATEGORY);
        KeyMappingHelper.registerKeyMapping(menuKey);
        MechKeyPriority.register(menuKey);

        // Switches the piloted machine's terrain damage on or off.
        KeyMapping blockDestructionKey = new KeyMapping("mech_block_destruction", InputConstants.Type.KEYBOARD, InputConstants.KEY_N, CATEGORY);
        KeyMappingHelper.registerKeyMapping(blockDestructionKey);
        MechKeyPriority.register(blockDestructionKey);

        for (Keys key: Keys.values()) {
            if (key.hasKeyMapping()) {
                KeyMapping kb = new KeyMapping(
                    key.getConfName(),
                    key.isMouse() ? InputConstants.Type.MOUSE : InputConstants.Type.KEYBOARD,
                    key.getId(),
                    CATEGORY);
                kbMap.put(key, kb);
                KeyMappingHelper.registerKeyMapping(kb);
                MechKeyPriority.register(kb);
            }
        }

        // クライアントのTickの最終段に、キー押下を検出してクラサバ両方にメッセージを送る処理を追加
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            short keyPressStatus = 0;
            if (client.player != null) {
                if (Utils.isRidingPomkotsControllable(client.player)) {
                    boolean openMenu = false;
                    while (menuKey.consumeClick()) {
                        openMenu = true;
                    }
                    if (openMenu && client.gui.screen() == null) {
                        // same request as the inventory key: the server opens the vehicle's own screen
                        client.player.sendOpenInventory();
                    }

                    while (blockDestructionKey.consumeClick()) {
                        if (client.player.getVehicle() instanceof PomkotsVehicleBase vehicle) {
                            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
                            buf.writeUUID(vehicle.getUUID());
                            NetworkManager.sendToServer(PomkotsMechs.id(PomkotsMechs.PACKET_TOGGLE_BLOCK_DESTRUCTION), buf);
                        }
                    }

                    for (Map.Entry<Keys, KeyMapping> entry : kbMap.entrySet()) {
                        if (entry.getKey() == Keys.LOCK || entry.getKey() == Keys.MODE) {
                            if (entry.getValue().consumeClick()) {
                                keyPressStatus |= entry.getKey().keyID;
                            }
                        } else {
                            if (entry.getValue().isDown()) {
                                keyPressStatus |= entry.getKey().keyID;
                            }
                        }
                    }

                    if (client.player.input.keyPresses.forward()) {
                        keyPressStatus |= Keys.FORWARD.getKeyID();
                    }
                    if (client.player.input.keyPresses.backward()) {
                        keyPressStatus |= Keys.BACK.getKeyID();
                    }
                    if (client.player.input.keyPresses.right()) {
                        keyPressStatus |= Keys.RIGHT.getKeyID();
                    }
                    if (client.player.input.keyPresses.left()) {
                        keyPressStatus |= Keys.LEFT.getKeyID();
                    }
                    if (client.options.keyAttack.isDown()) {
                        keyPressStatus |= Keys.WEAPON_ARM_L.getKeyID();
                    }
                    if (client.options.keyUse.isDown()) {
                        keyPressStatus |= Keys.WEAPON_ARM_R.getKeyID();
                    }
                    if (client.options.keyJump.isDown()) {
                        keyPressStatus |= Keys.JUMP.getKeyID();
                    }
                    if (client.options.keySprint.isDown()) {
                        keyPressStatus |= Keys.EVASION.getKeyID();
                    }

                    byte flightEvasionDirection = 0;
                    if (client.player.getVehicle() instanceof Pmvc01Entity mech
                            && mech.isFlightMode()
                            && (keyPressStatus & Keys.EVASION.getKeyID()) != 0) {
                        flightEvasionDirection = selectFlightEvasionDirection(
                                keyPressStatus, client.player.input.getMoveVector().y,
                                client.player.input.getMoveVector().x, prevFlightEvasionDirection);
                    }
                    if (this.prevDriverInput != keyPressStatus
                            || this.prevFlightEvasionDirection != flightEvasionDirection) {
                        sendDriverInput2Server(keyPressStatus, flightEvasionDirection);
                        this.prevDriverInput = keyPressStatus;
                        this.prevFlightEvasionDirection = flightEvasionDirection;
                    }

                    if (client.player.getVehicle() instanceof PomkotsVehicle bot) {
                        var driverInput = new DriverInput(keyPressStatus);
                        targetLocker.tick(driverInput, bot);
                    }
                    if (client.player.getVehicle() instanceof Pmvc01Entity mech) {
                        sendAimPitchIfNeeded(mech);
                    }
                } else {
                    // LOCK and MODE act on clicks. Clicks made on foot (the default lock key is the pick-block button)
                    // must not pile up and fire as soon as the player boards.
                    while (kbMap.get(Keys.LOCK).consumeClick()) {
                    }
                    while (kbMap.get(Keys.MODE).consumeClick()) {
                    }
                    while (menuKey.consumeClick()) {
                    }
                    while (blockDestructionKey.consumeClick()) {
                    }
                    targetLocker.clearLockTargets();
                    prevDriverInput = 0;
                    prevFlightEvasionDirection = 0;
                    lastAimPitchMech = null;
                }
            } else {
                lastAimPitchMech = null;
            }
        });
    }

    private static byte selectFlightEvasionDirection(short keys, float forward, float left, byte previous) {
        int vertical = (keys & Keys.FORWARD.getKeyID()) != 0 ? 2
                : (keys & Keys.BACK.getKeyID()) != 0 ? -2 : 0;
        int horizontal = (keys & Keys.LEFT.getKeyID()) != 0 ? -1
                : (keys & Keys.RIGHT.getKeyID()) != 0 ? 1 : 0;
        if (vertical == 0) return (byte)(horizontal == 0 ? 3 : horizontal);
        if (horizontal == 0) return (byte)vertical;

        // Analog sticks often report both directions. Require a meaningful
        // difference before switching axes so small stick noise cannot flip a dodge.
        float difference = Math.abs(forward) - Math.abs(left);
        if (difference > 0.12F) return (byte)vertical;
        if (difference < -0.12F) return (byte)horizontal;
        if (previous == vertical || previous == horizontal) return previous;
        return (byte)vertical;
    }

    private void sendDriverInput2Server(short keyPressStatus, byte flightEvasionDirection) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeShort(keyPressStatus);
        buf.writeByte(flightEvasionDirection);
        NetworkManager.sendToServer(PomkotsMechs.id(PomkotsMechs.PACKET_DRIVER_INPUT), buf);

    }

    private void sendAimPitchIfNeeded(Pmvc01Entity mech) {
        long gameTime = mech.level().getGameTime();
        if (mech != lastAimPitchMech) {
            // a newly boarded mech always gets the first pitch at once, whatever was sent for another one or world
            Arrays.fill(lastSentAimPitch, Float.NaN);
        } else {
            long elapsed = gameTime - lastAimPitchSendTick;
            // negative after the world time was set back
            if (elapsed >= 0 && elapsed < AIM_PITCH_SYNC_INTERVAL_TICKS) return;
        }

        float[] pitches = new float[4];
        boolean changed = false;
        Pmvc01Entity.CameraTarget cameraTarget = new Pmvc01Entity.CameraTarget();
        for (int index = 0; index < pitches.length; index++) {
            int slot = Pmvc01Entity.INV_WEAPON_RIGHT_HAND + index;
            pitches[index] = mech.getWeaponAimPitch(slot, cameraTarget);
            if (!Float.isFinite(lastSentAimPitch[index])
                    || Math.abs(pitches[index] - lastSentAimPitch[index]) >= AIM_PITCH_SYNC_THRESHOLD_DEGREES) {
                changed = true;
            }
        }
        if (!changed) return;

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        for (float pitch : pitches) buf.writeFloat(pitch);
        NetworkManager.sendToServer(PomkotsMechs.id(PomkotsMechs.PACKET_MECH_AIM_PITCH), buf);
        System.arraycopy(pitches, 0, lastSentAimPitch, 0, pitches.length);
        lastAimPitchSendTick = gameTime;
        lastAimPitchMech = mech;
    }
}
