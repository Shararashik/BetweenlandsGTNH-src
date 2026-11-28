package wod.blbackport.world.gen;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.world.BlockEvent;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.world.WorldProviderBetweenlands;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.spirit.EntitySpiritTreeFaceLarge;
import wod.blbackport.entity.spirit.EntityWallFace;

/**
 * Spirit tree runtime: faces and the location guard.
 * Faces (1.12 WorldGenSpiritTreeStructure.trySpawnFace: the large face on a trunk anchor, 8 small faces on branch
 * anchors) are spawned on the server tick, not during chunk generation, for every recorded tree that has none yet and
 * has a player within 96 blocks with its trunk loaded; this also gives faces to trees generated before 0.43.
 * Guard (1.12 LocationGuarded): while the tree is not defeated, players not in creative cannot break its logs, leaves,
 * root plants and the mossy bricks and walls of the circles inside its bounds, nor a wisp the large face has locked.
 */
public class SpiritTreeEvents {

    private int tick;

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote || !(event.world.provider instanceof WorldProviderBetweenlands)) return;
        if (++this.tick % 40 != 0) return;
        SpiritTrees data = SpiritTrees.get(event.world);
        for (SpiritTrees.Tree t : data.trees) {
            if (t.facesSpawned || t.defeated) continue;
            if (!event.world.blockExists(t.x, t.y, t.z) || event.world.getClosestPlayer(t.x + 1, t.y, t.z + 1, 96) == null) continue; // blockExists, getClosestPlayer
            spawnFaces(event.world, t);
            data.markDirty();
        }
    }

    /** 1.12 trySpawnFace for the large face and 8 small faces. */
    public static void spawnFaces(World world, SpiritTrees.Tree t) {
        t.facesSpawned = true;
        EntitySpiritTreeFaceLarge large = new EntitySpiritTreeFaceLarge(world);
        List<int[]> anchors = new ArrayList<int[]>(t.largeFaces);
        Collections.shuffle(anchors, world.rand);
        boolean placed = false;
        outer:
        for (int[] a : anchors) {
            List<Integer> facings = new ArrayList<Integer>();
            for (int f : EntityWallFace.HORIZONTALS) facings.add(f);
            Collections.shuffle(facings, world.rand);
            for (int f : facings) {
                if (large.checkAnchorAt(a, f, EntityWallFace.UP, EntityWallFace.CHECK_ALL) == 0) {
                    large.setPositionToAnchor(a, f, EntityWallFace.UP);
                    world.spawnEntityInWorld(large);
                    placed = true;
                    break outer;
                }
            }
        }
        int small = 0;
        for (int i = 0; i < 8; i++) if (EntitySpiritTreeFaceLarge.spawnSmallFace(world, t.smallFaces, world.rand)) small++;
        FMLLog.info("[WoDBLBackport] Spirit tree at %d %d %d: faces spawned (large %s, small %d)", t.x, t.y, t.z, placed ? "yes" : "no place", small);
    }

    @SubscribeEvent
    public void onBreak(BlockEvent.BreakEvent event) {
        if (event.world.isRemote || !(event.world.provider instanceof WorldProviderBetweenlands)) return;
        if (event.getPlayer() != null && event.getPlayer().capabilities.isCreativeMode) return;
        Block b = event.block;
        boolean wisp = b == BLBlockRegistry.wisp;
        if (!wisp && b != WoDBetweenlandsBackport.spiritTreeLog && b != WoDBetweenlandsBackport.spiritTreeLeavesTop && b != WoDBetweenlandsBackport.spiritTreeLeavesMiddle
                && b != WoDBetweenlandsBackport.spiritTreeLeavesBottom && b != BLBlockRegistry.root && b != BLBlockRegistry.betweenstoneBricksMossy
                && b != BLBlockRegistry.betweenstoneBrickWallMossy) return;
        SpiritTrees.Tree t = SpiritTrees.get(event.world).treeAt(event.x, event.y, event.z);
        if (t == null || t.defeated) return;
        if (wisp && !t.isLocked(new int[]{event.x, event.y, event.z})) return;
        event.setCanceled(true);
        if (event.getPlayer() != null && event.world.rand.nextInt(4) == 0) {
            event.getPlayer().addChatMessage(new ChatComponentText(wisp ? "§7The wisp is bound by the spirit tree." : "§7The spirit tree's power keeps this block in place."));
        }
    }

    /** /wodspirittree [faces]: generate a spirit tree structure at your feet (no space check) and spawn its faces; "faces" respawns the faces of the tree you stand in. */
    public static class Command extends CommandBase {
        @Override
        public String getCommandName() { return "wodspirittree"; }

        @Override
        public String getCommandUsage(ICommandSender sender) { return "/wodspirittree [faces]"; }

        @Override
        public int getRequiredPermissionLevel() { return 2; }

        @Override
        public int compareTo(Object o) {
            return this.getCommandName().compareTo(((net.minecraft.command.ICommand) o).getCommandName());
        }

        @Override
        public void processCommand(ICommandSender sender, String[] args) {
            EntityPlayerMP p = getCommandSenderAsPlayer(sender); // getCommandSenderAsPlayer
            World w = p.worldObj;
            int x = MathHelper.floor_double(p.posX), z = MathHelper.floor_double(p.posZ), y = MathHelper.floor_double(p.boundingBox.minY);
            if (args.length > 0 && args[0].equals("faces")) {
                SpiritTrees.Tree t = SpiritTrees.get(w).treeAt(x, y, z);
                if (t == null) {
                    sender.addChatMessage(new ChatComponentText("No spirit tree here."));
                    return;
                }
                t.defeated = false;
                t.lockedWisps.clear();
                spawnFaces(w, t);
                SpiritTrees.get(w).markDirty();
                sender.addChatMessage(new ChatComponentText("Spirit tree faces spawned at " + t.x + " " + t.y + " " + t.z + "."));
                return;
            }
            while (y > 1 && w.isAirBlock(x, y - 1, z)) y--;
            WorldGenSpiritTree gen = new WorldGenSpiritTree();
            gen.force = true;
            // the trunk 3 blocks off the player (+x, +z)
            if (gen.generateStructure(w, w.rand, x + 3, y, z + 3)) {
                spawnFaces(w, gen.lastTree);
                sender.addChatMessage(new ChatComponentText("Spirit tree generated at " + (x + 3) + " " + y + " " + (z + 3) + ", faces spawned. It fights in survival, not in peaceful."));
            } else {
                sender.addChatMessage(new ChatComponentText("Spirit tree generation failed here."));
            }
        }
    }
}
