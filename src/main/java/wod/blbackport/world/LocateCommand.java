package wod.blbackport.world;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;

/**
 * /wodlocate [radius]: samples the biome layout around the player every 16 blocks (radius 2048 by default, up to 8192)
 * through the world's chunk manager (no chunks are generated) and reports the nearest Swamplands Clearing and Sludge
 * Plains Clearing, how many sample points each covers and the share of each Betweenlands biome. To check that the
 * clearing sub-biomes are generated at all and to find one for testing.
 */
public class LocateCommand extends CommandBase {

    @Override
    public String getCommandName() { return "wodlocate"; }

    @Override
    public String getCommandUsage(ICommandSender sender) { return "/wodlocate [radius]"; }

    @Override
    public int getRequiredPermissionLevel() { return 2; }

    @Override
    public int compareTo(Object o) {
        return this.getCommandName().compareTo(((net.minecraft.command.ICommand) o).getCommandName());
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        EntityPlayerMP p = getCommandSenderAsPlayer(sender);
        World w = p.worldObj;
        int r = args.length > 0 ? parseIntBounded(sender, args[0], 64, 8192) : 2048; // parseIntBounded
        int px = MathHelper.floor_double(p.posX), pz = MathHelper.floor_double(p.posZ);
        WorldChunkManager cm = w.getWorldChunkManager(); // getWorldChunkManager
        int step = 16;
        Map<String, Integer> counts = new HashMap<String, Integer>();
        int total = 0;
        int[] nearestSwamp = null, nearestSludge = null;
        long dSwamp = Long.MAX_VALUE, dSludge = Long.MAX_VALUE;
        for (int x = px - r; x <= px + r; x += step) {
            for (int z = pz - r; z <= pz + r; z += step) {
                BiomeGenBase b = cm.getBiomeGenAt(x, z); // getBiomeGenAt
                if (b == null) continue;
                total++;
                String n = b.biomeName + " (" + b.biomeID + ")";
                Integer c = counts.get(n);
                counts.put(n, c == null ? 1 : c + 1);
                long d = (long) (x - px) * (x - px) + (long) (z - pz) * (z - pz);
                if (BiomeClearings.isSwamplandsClearing(b) && d < dSwamp) { dSwamp = d; nearestSwamp = new int[]{x, z}; }
                if (BiomeClearings.isSludgePlainsClearing(b) && d < dSludge) { dSludge = d; nearestSludge = new int[]{x, z}; }
            }
        }
        sender.addChatMessage(new ChatComponentText("Biomes within " + r + " blocks (" + total + " points, every " + step + " blocks):"));
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            sender.addChatMessage(new ChatComponentText("  " + e.getKey() + ": " + String.format("%.1f", 100.0 * e.getValue() / total) + "%"));
        }
        sender.addChatMessage(new ChatComponentText(nearestSwamp == null ? "No Swamplands Clearing found."
                : "Nearest Swamplands Clearing: " + nearestSwamp[0] + " ~ " + nearestSwamp[1] + " (" + (int) Math.sqrt(dSwamp) + " blocks)"));
        sender.addChatMessage(new ChatComponentText(nearestSludge == null ? "No Sludge Plains Clearing found."
                : "Nearest Sludge Plains Clearing: " + nearestSludge[0] + " ~ " + nearestSludge[1] + " (" + (int) Math.sqrt(dSludge) + " blocks)"));
        cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] /wodlocate at %d %d radius %d: %s, swamp clearing %s, sludge clearing %s", px, pz, r, counts,
                nearestSwamp == null ? "none" : nearestSwamp[0] + " " + nearestSwamp[1], nearestSludge == null ? "none" : nearestSludge[0] + " " + nearestSludge[1]);
    }
}
