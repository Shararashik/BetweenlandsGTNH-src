package wod.blbackport.content;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Facing;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import thebetweenlands.creativetabs.BLCreativeTabs;
import thebetweenlands.items.BLItemRegistry;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.EntityChiromawHatchling;
import wod.blbackport.entity.EntityChiromawTame;

/**
 * Stage 8 item 7a: chiromaw eggs and tame chiromaws (3.9.6 ItemChiromawEgg, ItemChiromawTame, both ItemMob 1.12).
 * The BL net (right click) picks up a chiromaw hatchling that is not wild (an egg in a matriarch nest, or one's own
 * hatchling with its progress) as an egg item, and one's own tame chiromaw as a tame chiromaw item; the item keeps the
 * whole entity (NBT "Entity"). Right click on a block releases it there, owned by the player (a fresh egg from the
 * creative tab: a new unhatched egg). Lightning variants are separate items with the glint, as 1.12.
 */
public final class ChiromawPets {

    public static Item chiromawEgg, chiromawEggLightning, chiromawTame, chiromawTameLightning;

    private ChiromawPets() {}

    /** /wodchiromaw hatch|feed: the hatchlings within 8 blocks hatch at once (feed: one meal left). */
    public static class Command extends net.minecraft.command.CommandBase {
        @Override
        public String getCommandName() { return "wodchiromaw"; }

        @Override
        public String getCommandUsage(net.minecraft.command.ICommandSender s) { return "/wodchiromaw <hatch|feed|grow>"; }

        @Override
        public int getRequiredPermissionLevel() { return 2; }

        @Override
        public int compareTo(Object o) { return this.getCommandName().compareTo(((net.minecraft.command.ICommand) o).getCommandName()); }

        @Override
        public void processCommand(net.minecraft.command.ICommandSender sender, String[] args) {
            net.minecraft.entity.player.EntityPlayerMP p = getCommandSenderAsPlayer(sender);
            boolean feed = args.length > 0 && args[0].equals("feed"), grow = args.length > 0 && args[0].equals("grow");
            int n = 0;
            for (Object o : p.worldObj.getEntitiesWithinAABB(EntityChiromawHatchling.class, p.boundingBox.copy().expand(8, 8, 8))) {
                EntityChiromawHatchling h = (EntityChiromawHatchling) o;
                if (h.getIsWild()) continue;
                if (h.getOwnerId().isEmpty()) h.setOwnerId(p.getUniqueID().toString());
                if (grow) h.forceGrow(); else if (feed) h.forceAlmostGrown(); else h.forceHatch();
                n++;
            }
            sender.addChatMessage(new net.minecraft.util.ChatComponentText(n + " chiromaw hatchling(s) " + (grow ? "grow up now." : feed ? "need one more meal." : "hatched and hungry.")));
        }
    }

    public static void register(int hatchlingId, int tameId) {
        EntityRegistry.registerModEntity(EntityChiromawHatchling.class, "chiromawHatchling", hatchlingId, WoDBetweenlandsBackport.instance, 64, 3, true);
        EntityRegistry.registerModEntity(EntityChiromawTame.class, "chiromawTame", tameId, WoDBetweenlandsBackport.instance, 64, 3, true);
        chiromawEgg = new MobItem(false, false, "chiromawEgg", "chiromaw/chiromaw_egg");
        chiromawEggLightning = new MobItem(false, true, "chiromawEggLightning", "chiromaw/chiromaw_egg");
        chiromawTame = new MobItem(true, false, "chiromawTame", "chiromaw/chiromaw_tame");
        chiromawTameLightning = new MobItem(true, true, "chiromawTameLightning", "chiromaw/chiromaw_tame_lightning");
        GameRegistry.registerItem(chiromawEgg, "chiromawEgg");
        GameRegistry.registerItem(chiromawEggLightning, "chiromawEggLightning");
        GameRegistry.registerItem(chiromawTame, "chiromawTame");
        GameRegistry.registerItem(chiromawTameLightning, "chiromawTameLightning");
        MinecraftForge.EVENT_BUS.register(new Capture());
    }

    public static class MobItem extends Item {
        private final boolean tame, electric;

        MobItem(boolean tame, boolean electric, String name, String texture) {
            this.tame = tame;
            this.electric = electric;
            this.setMaxStackSize(1);
            this.setUnlocalizedName(WoDBetweenlandsBackport.MODID + "." + name);
            this.setTextureName(WoDBetweenlandsBackport.MODID + ":" + texture);
            this.setCreativeTab(BLCreativeTabs.specials);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean hasEffect(ItemStack stack) { return this.electric; } // hasEffect

        @Override
        public EnumRarity getRarity(ItemStack stack) { return this.electric ? EnumRarity.rare : EnumRarity.uncommon; }

        @Override
        public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hx, float hy, float hz) { // onItemUse
            if (world.isRemote) return true;
            x += Facing.offsetsXForSide[side];
            y += Facing.offsetsYForSide[side];
            z += Facing.offsetsZForSide[side];
            Entity e = this.create(stack, world);
            if (e == null) return false;
            e.setLocationAndAngles(x + 0.5D, y, z + 0.5D, e.rotationYaw, 0.0F);
            if (e instanceof EntityChiromawHatchling) {
                EntityChiromawHatchling h = (EntityChiromawHatchling) e;
                h.setOwnerId(player.getUniqueID().toString());
                if (h.getHasHatched() && h.getFoodCraved() == null) h.setFoodCraved(h.chooseNewFood());
            } else if (e instanceof EntityChiromawTame) {
                ((EntityChiromawTame) e).setOwnerId(player.getUniqueID().toString());
                ((EntityChiromawTame) e).setSitting(false);
            }
            if (stack.hasDisplayName()) ((EntityLiving) e).setCustomNameTag(stack.getDisplayName()); // custom name from an anvil
            world.spawnEntityInWorld(e);
            if (!player.capabilities.isCreativeMode) --stack.stackSize;
            return true;
        }

        private Entity create(ItemStack stack, World world) {
            if (stack.hasTagCompound() && stack.getTagCompound().hasKey("Entity")) {
                Entity e = EntityList.createEntityFromNBT(stack.getTagCompound().getCompoundTag("Entity"), world); // createEntityFromNBT
                if (e != null) return e;
            }
            if (this.tame) {
                EntityChiromawTame t = new EntityChiromawTame(world);
                t.setElectricBoogaloo(this.electric);
                return t;
            }
            EntityChiromawHatchling h = new EntityChiromawHatchling(world);
            h.setElectricBoogaloo(this.electric);
            return h;
        }

        @Override
        @SuppressWarnings({"rawtypes", "unchecked"})
        public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean adv) { // addInformation
            list.add(net.minecraft.util.StatCollector.translateToLocal(this.tame ? "tooltip.wodblbackport.chiromawTame" : "tooltip.wodblbackport.chiromawEgg"));
        }
    }

    /** The BL net picks the chiromaw up into its item. */
    public static class Capture {
        @SubscribeEvent
        public void onInteract(EntityInteractEvent event) {
            EntityPlayer p = event.entityPlayer;
            ItemStack held = p.getCurrentEquippedItem();
            boolean isNet = held != null && held.getItem() == BLItemRegistry.net;
            Entity t = event.target;
            // 0.114: only the net (the 0.113 pick-up by hand, sneaking, removed: author)
            if (!isNet) return;
            if (event.target instanceof wod.blbackport.entity.draeton.IPuller) return; // 0.116: pulling a Draeton
            Item out = null;
            if (t instanceof thebetweenlands.entities.mobs.EntityDragonFly) { // 0.120: the dragonfly into its item
                event.setCanceled(true);
                p.swingItem();
                if (p.worldObj.isRemote || t.isDead) return;
                ItemStack s = new ItemStack(wod.blbackport.content.DraetonItems.dragonfly);
                if (((EntityLiving) t).hasCustomNameTag()) s.setStackDisplayName(((EntityLiving) t).getCustomNameTag());
                t.setDead();
                net.minecraft.entity.item.EntityItem drop = new net.minecraft.entity.item.EntityItem(p.worldObj, p.posX, p.boundingBox.minY + 0.1D, p.posZ, s);
                drop.delayBeforeCanPickup = 0;
                p.worldObj.spawnEntityInWorld(drop);
                if (held.isItemStackDamageable()) held.damageItem(1, p);
                p.worldObj.playSoundAtEntity(p, "random.pop", 0.4F, 1.2F);
                return;
            }
            if (t instanceof EntityChiromawHatchling) {
                EntityChiromawHatchling h = (EntityChiromawHatchling) t;
                String own = h.getOwnerId();
                if (h.getIsWild() || h.getIsTransforming() || (!own.isEmpty() && !own.equals(p.getUniqueID().toString()))) {
                    if (!p.worldObj.isRemote) p.addChatMessage(new net.minecraft.util.ChatComponentTranslation(
                            h.getIsWild() ? "chat.wodblbackport.chiromawEgg.wild" : "chat.wodblbackport.chiromawEgg.notYours"));
                    event.setCanceled(true);
                    return;
                }
                out = h.getElectricBoogaloo() ? chiromawEggLightning : chiromawEgg;
            } else if (t instanceof EntityChiromawTame) {
                EntityChiromawTame c = (EntityChiromawTame) t;
                if (!c.isOwner(p) || c.isRiding()) return;
                out = c.getElectricBoogaloo() ? chiromawTameLightning : chiromawTame;
            } else {
                return;
            }
            event.setCanceled(true);
            p.swingItem();
            if (p.worldObj.isRemote) return;
            NBTTagCompound n = new NBTTagCompound();
            if (!t.writeMountToNBT(n)) return; // writeToNBTOptional (with the entity id)
            ItemStack s = new ItemStack(out);
            s.setTagCompound(new NBTTagCompound());
            s.getTagCompound().setTag("Entity", n);
            if (((EntityLiving) t).hasCustomNameTag()) s.setStackDisplayName(((EntityLiving) t).getCustomNameTag()); // setStackDisplayName
            t.setDead();
            // 0.114: as the BL net does: the item is dropped at the player's feet with no pick-up delay (put straight into the
            // inventory it was lost for the author)
            net.minecraft.entity.item.EntityItem drop = new net.minecraft.entity.item.EntityItem(p.worldObj, p.posX, p.boundingBox.minY + 0.1D, p.posZ, s);
            drop.delayBeforeCanPickup = 0; // delayBeforeCanPickup
            drop.motionX = drop.motionY = drop.motionZ = 0;
            p.worldObj.spawnEntityInWorld(drop);
            cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Net: %s picked up %s as %s", p.getCommandSenderName(), t.getCommandSenderName(), s.getDisplayName());
            if (held.isItemStackDamageable()) held.damageItem(1, p); // damageItem
            p.worldObj.playSoundAtEntity(p, "random.pop", 0.4F, 1.2F);
        }
    }
}
