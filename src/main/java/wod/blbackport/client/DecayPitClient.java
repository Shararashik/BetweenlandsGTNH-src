package wod.blbackport.client;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.block.DecayPitBlocks;

/**
 * Client side of the decay pit (called from the tiles only on the client): gear and chain sounds (1.12
 * DecayPitGearsSound, DecayPitChainSound), particles, the jump on the turning floor.
 */
@SideOnly(Side.CLIENT)
public final class DecayPitClient {

    private DecayPitClient() {}

    /** 1.12 spawnAmbientParticles (gas clouds rising out of the hole): here brown mob spell particles. */
    public static void ambientParticles(DecayPitBlocks.TileControl te) {
        World w = te.getWorldObj();
        Random r = w.rand;
        double x = te.xCoord + 0.5D + (r.nextFloat() - 0.5F) / 2.0F;
        double y = te.yCoord + 1.5D;
        double z = te.zCoord + 0.5D + (r.nextFloat() - 0.5F) / 2.0F;
        w.spawnParticle("mobSpell", x, y, z, 100 / 255.0D, 70 / 255.0D, 0.0D);
        if (r.nextInt(3) == 0) w.spawnParticle("largesmoke", x, y, z, (r.nextFloat() - 0.5F) * 0.08F, r.nextFloat() * 0.1F, (r.nextFloat() - 0.5F) * 0.08F);
    }

    public static void chainBreakParticles(World w, int x, int y, int z) {
        Random r = w.rand;
        String name = "blockcrack_" + Block.getIdFromBlock(DecayPitBlocks.hangingChain) + "_0";
        for (int i = 0; i < 10; i++) {
            w.spawnParticle(name, x + 0.5D + r.nextDouble() * 0.6D - 0.3D, y + 0.5D, z + 0.5D + r.nextDouble() * 0.6D - 0.3D,
                    r.nextDouble() * 0.4D - 0.2D, r.nextDouble() * 0.3D + 0.075D, r.nextDouble() * 0.4D - 0.2D);
        }
    }

    /** 1.12 checkJumpOnTopOfAABB: the floor is not solid where the rings turn, so the jump key is read directly. */
    public static void jumpIfKeyDown(Entity e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e == mc.thePlayer && mc.gameSettings.keyBindJump.getIsKeyPressed()) ((EntityPlayer) e).jump(); // keyBindJump.getIsKeyPressed, jump
    }

    public static void playGears(DecayPitBlocks.TileControl te) {
        Minecraft.getMinecraft().getSoundHandler().playSound(new Gears(te)); // getSoundHandler().playSound
    }

    public static void playChain(DecayPitBlocks.TileHangingChain te) {
        Minecraft.getMinecraft().getSoundHandler().playSound(new Chain(te));
    }

    static final class Gears extends MovingSound {
        private final DecayPitBlocks.TileControl te;

        Gears(DecayPitBlocks.TileControl te) {
            super(new ResourceLocation(WoDBetweenlandsBackport.MODID, "decayPit.gears"));
            this.te = te;
            this.repeat = true; // repeat
            this.field_147665_h = 0;
            this.volume = 1.0F; // volume
            this.xPosF = te.xCoord + 0.5F;
            this.yPosF = te.yCoord + 0.5F;
            this.zPosF = te.zCoord + 0.5F;
        }

        @Override
        public void update() {
            if (this.te.isInvalid() || this.te.isPlugged) this.donePlaying = true; // isInvalid -> donePlaying
        }
    }

    static final class Chain extends MovingSound {
        private final DecayPitBlocks.TileHangingChain te;

        Chain(DecayPitBlocks.TileHangingChain te) {
            super(new ResourceLocation(WoDBetweenlandsBackport.MODID, "decayPit.chain"));
            this.te = te;
            this.repeat = false;
            this.volume = 2.0F;
            this.field_147663_c = 1.2F; // pitch
            this.xPosF = te.xCoord + 0.5F;
            this.yPosF = te.yCoord + 0.5F;
            this.zPosF = te.zCoord + 0.5F;
        }

        @Override
        public void update() {
            if (this.te.isInvalid() || !this.te.slow) this.donePlaying = true;
        }
    }
}
