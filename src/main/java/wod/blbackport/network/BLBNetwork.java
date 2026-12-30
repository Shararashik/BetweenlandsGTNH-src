package wod.blbackport.network;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import wod.blbackport.entity.EntityChiromawTame;

/** Network channel of the submod (0.112). Messages: the tame chiromaw double jump (1.12 MessageChiromawDoubleJump). */
public final class BLBNetwork {

    public static SimpleNetworkWrapper channel;

    private BLBNetwork() {}

    public static void init() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel("wodblbackport");
        channel.registerMessage(DoubleJump.Handler.class, DoubleJump.class, 0, Side.SERVER);
        channel.registerMessage(DraetonLeaks.Handler.class, DraetonLeaks.class, 1, Side.CLIENT); // 0.116
        channel.registerMessage(DraetonPurge.Handler.class, DraetonPurge.class, 2, Side.SERVER);
        channel.registerMessage(DraetonInput.Handler.class, DraetonInput.class, 3, Side.SERVER);
        channel.registerMessage(DraetonSync.Handler.class, DraetonSync.class, 4, Side.CLIENT); // 0.117
        channel.registerMessage(LastKilled.Handler.class, LastKilled.class, 5, Side.CLIENT); // 0.127
        channel.registerMessage(SimulacrumState.Handler.class, SimulacrumState.class, 6, Side.CLIENT); // 0.132
        channel.registerMessage(ShieldStamina.Handler.class, ShieldStamina.class, 7, Side.CLIENT); // 1.25, Backhand
    }

    /** Server -> client: the shield stamina of the player himself (BackhandShields). */
    public static class ShieldStamina implements IMessage {
        public float value;
        public boolean exhausted;

        public ShieldStamina() {}

        public ShieldStamina(float value, boolean exhausted) {
            this.value = value;
            this.exhausted = exhausted;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.value = buf.readFloat();
            this.exhausted = buf.readBoolean();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeFloat(this.value);
            buf.writeBoolean(this.exhausted);
        }

        public static class Handler implements IMessageHandler<ShieldStamina, IMessage> {
            @Override
            public IMessage onMessage(ShieldStamina msg, MessageContext ctx) {
                wod.blbackport.shield.BackhandShields.received = new wod.blbackport.shield.BackhandShields.Stamina(msg.value, msg.exhausted); // taken on the next tick
                return null;
            }
        }
    }

    /** Client -> server: the player jumped in the air with a tame chiromaw on his head. */
    public static class DoubleJump implements IMessage {
        public int entityId;

        public DoubleJump() {}

        public DoubleJump(Entity chiromaw) {
            this.entityId = chiromaw.getEntityId(); // getEntityId
        }

        @Override
        public void fromBytes(ByteBuf buf) { this.entityId = buf.readInt(); }

        @Override
        public void toBytes(ByteBuf buf) { buf.writeInt(this.entityId); }

        public static class Handler implements IMessageHandler<DoubleJump, IMessage> {
            @Override
            public IMessage onMessage(DoubleJump msg, MessageContext ctx) {
                EntityPlayerMP player = ctx.getServerHandler().playerEntity; // playerEntity
                Entity e = player.worldObj.getEntityByID(msg.entityId); // getEntityByID
                // 1.7.10 handlers run on the network thread: the chiromaw does it on its next server tick
                if (e instanceof EntityChiromawTame && e.ridingEntity == player) ((EntityChiromawTame) e).pendingDoubleJump = true;
                return null;
            }
        }
    }

    /** Server -> client: the Draeton's leakages (1.12 MessageSyncDraetonLeakages). */
    public static class DraetonLeaks implements IMessage {
        public int entityId;
        public java.util.List<wod.blbackport.entity.draeton.EntityDraeton.Leak> leaks;

        public DraetonLeaks() {}

        public DraetonLeaks(wod.blbackport.entity.draeton.EntityDraeton d) {
            this.entityId = d.getEntityId();
            this.leaks = d.leaks;
        }

        public static void write(ByteBuf buf, java.util.List<wod.blbackport.entity.draeton.EntityDraeton.Leak> leaks) {
            buf.writeByte(leaks.size());
            for (wod.blbackport.entity.draeton.EntityDraeton.Leak l : leaks) {
                buf.writeFloat(l.px); buf.writeFloat(l.py); buf.writeFloat(l.pz);
                buf.writeFloat(l.dx); buf.writeFloat(l.dy); buf.writeFloat(l.dz);
            }
        }

        public static java.util.List<wod.blbackport.entity.draeton.EntityDraeton.Leak> read(ByteBuf buf) {
            int n = buf.readByte();
            java.util.List<wod.blbackport.entity.draeton.EntityDraeton.Leak> l = new java.util.ArrayList<wod.blbackport.entity.draeton.EntityDraeton.Leak>();
            for (int i = 0; i < n; i++) l.add(new wod.blbackport.entity.draeton.EntityDraeton.Leak(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), 0));
            return l;
        }

        @Override
        public void fromBytes(ByteBuf buf) { this.entityId = buf.readInt(); this.leaks = read(buf); }

        @Override
        public void toBytes(ByteBuf buf) { buf.writeInt(this.entityId); write(buf, this.leaks); }

        public static class Handler implements IMessageHandler<DraetonLeaks, IMessage> {
            @Override
            public IMessage onMessage(DraetonLeaks msg, MessageContext ctx) {
                wod.blbackport.client.DraetonClient.setLeaks(msg.entityId, msg.leaks); // picked up on the entity's next tick
                return null;
            }
        }
    }

    /**
     * Server -> client, every tick (0.117): exact carriage position and rotation and the puller points. The vanilla
     * tracker only sends moves of 4/32 block and turns of about 5.6 degrees, the Draeton and its pullers jerked.
     */
    public static class DraetonSync implements IMessage {
        public int entityId;
        public double[] state; // x y z yaw pitch roll
        public double[][] pullers; // per slot: x y z yaw pitch, or null
        public double[] anchor; // 0.124: anchor position or null

        public DraetonSync() {}

        public DraetonSync(wod.blbackport.entity.draeton.EntityDraeton d) {
            this.entityId = d.getEntityId();
            this.state = new double[]{d.posX, d.posY, d.posZ, d.rotationYaw, d.rotationPitch, d.rotationRoll, d.motionX, d.motionY, d.motionZ};
            this.pullers = new double[6][];
            for (wod.blbackport.entity.draeton.EntityDraeton.PhysicsPart p : d.parts) {
                if (p.entity == null) continue;
                this.pullers[p.slot] = new double[]{p.entity.posX, p.entity.posY, p.entity.posZ, p.entity.rotationYaw, p.entity.rotationPitch, p.x - p.prevX, p.y - p.prevY, p.z - p.prevZ};
            }
            if (d.up.anchor != null && d.up.hasAnchor()) this.anchor = new double[]{d.up.anchor.x, d.up.anchor.y, d.up.anchor.z};
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.entityId = buf.readInt();
            this.state = new double[]{buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat()};
            this.pullers = new double[6][];
            int mask = buf.readByte();
            for (int i = 0; i < 6; i++) if ((mask & (1 << i)) != 0) this.pullers[i] = new double[]{buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat()};
            if (buf.readBoolean()) this.anchor = new double[]{buf.readDouble(), buf.readDouble(), buf.readDouble()};
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(this.entityId);
            buf.writeDouble(this.state[0]); buf.writeDouble(this.state[1]); buf.writeDouble(this.state[2]);
            buf.writeFloat((float) this.state[3]); buf.writeFloat((float) this.state[4]); buf.writeFloat((float) this.state[5]);
            buf.writeFloat((float) this.state[6]); buf.writeFloat((float) this.state[7]); buf.writeFloat((float) this.state[8]);
            int mask = 0;
            for (int i = 0; i < 6; i++) if (this.pullers[i] != null) mask |= 1 << i;
            buf.writeByte(mask);
            for (int i = 0; i < 6; i++) {
                double[] p = this.pullers[i];
                if (p == null) continue;
                buf.writeDouble(p[0]); buf.writeDouble(p[1]); buf.writeDouble(p[2]);
                buf.writeFloat((float) p[3]); buf.writeFloat((float) p[4]);
                buf.writeFloat((float) p[5]); buf.writeFloat((float) p[6]); buf.writeFloat((float) p[7]);
            }
            buf.writeBoolean(this.anchor != null);
            if (this.anchor != null) { buf.writeDouble(this.anchor[0]); buf.writeDouble(this.anchor[1]); buf.writeDouble(this.anchor[2]); }
        }

        public static class Handler implements IMessageHandler<DraetonSync, IMessage> {
            @Override
            public IMessage onMessage(DraetonSync msg, MessageContext ctx) {
                wod.blbackport.client.DraetonClient.setSync(msg.entityId, msg); // picked up on the entity's next tick
                return null;
            }
        }
    }

    /** Client -> server: the burner GUI's purge button (1.12 MessagePurgeDraetonBurner). */
    public static class DraetonPurge implements IMessage {
        public int entityId;

        public DraetonPurge() {}

        public DraetonPurge(Entity d) { this.entityId = d.getEntityId(); }

        @Override
        public void fromBytes(ByteBuf buf) { this.entityId = buf.readInt(); }

        @Override
        public void toBytes(ByteBuf buf) { buf.writeInt(this.entityId); }

        public static class Handler implements IMessageHandler<DraetonPurge, IMessage> {
            @Override
            public IMessage onMessage(DraetonPurge msg, MessageContext ctx) {
                EntityPlayerMP player = ctx.getServerHandler().playerEntity;
                Entity e = player.worldObj.getEntityByID(msg.entityId);
                if (e instanceof wod.blbackport.entity.draeton.EntityDraeton && player.getDistanceSqToEntity(e) < 64.0D) ((wod.blbackport.entity.draeton.EntityDraeton) e).pendingPurge = true;
                return null;
            }
        }
    }

    /** Client -> server: the rider holds the sprint key (descend; 1.12 reads it on the controlling client). */
    public static class DraetonInput implements IMessage {
        public int entityId;
        public boolean descend;

        public DraetonInput() {}

        public DraetonInput(Entity d, boolean descend) { this.entityId = d.getEntityId(); this.descend = descend; }

        @Override
        public void fromBytes(ByteBuf buf) { this.entityId = buf.readInt(); this.descend = buf.readBoolean(); }

        @Override
        public void toBytes(ByteBuf buf) { buf.writeInt(this.entityId); buf.writeBoolean(this.descend); }

        public static class Handler implements IMessageHandler<DraetonInput, IMessage> {
            @Override
            public IMessage onMessage(DraetonInput msg, MessageContext ctx) {
                EntityPlayerMP player = ctx.getServerHandler().playerEntity;
                Entity e = player.worldObj.getEntityByID(msg.entityId);
                if (e instanceof wod.blbackport.entity.draeton.EntityDraeton && e.riddenByEntity == player) ((wod.blbackport.entity.draeton.EntityDraeton) e).descend = msg.descend;
                return null;
            }
        }
    }

    /** 0.127: the last mob the player killed (1.12 ILastKilledCapability), for the IMITATION simulacrum effect. */
    public static class LastKilled implements IMessage {
        public String name = "";

        public LastKilled() {}

        public LastKilled(String name) { this.name = name; }

        @Override
        public void fromBytes(ByteBuf b) { this.name = cpw.mods.fml.common.network.ByteBufUtils.readUTF8String(b); }

        @Override
        public void toBytes(ByteBuf b) { cpw.mods.fml.common.network.ByteBufUtils.writeUTF8String(b, this.name); }

        public static class Handler implements IMessageHandler<LastKilled, IMessage> {
            @Override
            public IMessage onMessage(LastKilled m, MessageContext ctx) {
                wod.blbackport.block.Simulacrum.Client.lastKilled = m.name;
                return null;
            }
        }
    }

    /** 0.132: state of a simulacrum for clients (working, offering, effects). */
    public static class SimulacrumState implements IMessage {
        int x, y, z, effect, secondary, flags;

        public SimulacrumState() {}

        public SimulacrumState(int x, int y, int z, int effect, int secondary, int flags) {
            this.x = x; this.y = y; this.z = z; this.effect = effect; this.secondary = secondary; this.flags = flags;
        }

        @Override
        public void fromBytes(ByteBuf b) {
            this.x = b.readInt(); this.y = b.readInt(); this.z = b.readInt();
            this.effect = b.readByte(); this.secondary = b.readByte(); this.flags = b.readByte();
        }

        @Override
        public void toBytes(ByteBuf b) {
            b.writeInt(this.x); b.writeInt(this.y); b.writeInt(this.z);
            b.writeByte(this.effect); b.writeByte(this.secondary); b.writeByte(this.flags);
        }

        public static class Handler implements IMessageHandler<SimulacrumState, IMessage> {
            @Override
            public IMessage onMessage(final SimulacrumState m, MessageContext ctx) {
                final net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
                mc.func_152344_a(new Runnable() { // addScheduledTask: on the client thread
                    @Override
                    public void run() {
                        if (mc.theWorld == null) return;
                        net.minecraft.tileentity.TileEntity te = mc.theWorld.getTileEntity(m.x, m.y, m.z);
                        if (te instanceof wod.blbackport.block.Simulacrum.Tile) ((wod.blbackport.block.Simulacrum.Tile) te).applyState(m.effect, m.secondary, m.flags);
                    }
                });
                return null;
            }
        }
    }
}
