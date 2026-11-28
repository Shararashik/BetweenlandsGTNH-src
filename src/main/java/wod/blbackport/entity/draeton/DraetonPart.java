package wod.blbackport.entity.draeton;

import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.player.EntityPlayer;

/**
 * 1.12 EntityDraetonInteractionPart: a clickable part of the Draeton (EntityDragonPart, its ids are fixed up on the
 * client by FML like the dragon's). Right click goes to the carriage, hits too (EntityDragonPart -> attackEntityFromPart).
 * A disabled part can't be clicked.
 */
public class DraetonPart extends EntityDragonPart {

    public final EntityDraeton draeton;
    public final boolean balloon;
    public boolean enabled = true;

    public DraetonPart(EntityDraeton draeton, String name, float w, float h, boolean balloon) {
        super(draeton, name, w, h);
        this.draeton = draeton;
        this.balloon = balloon;
    }

    @Override
    public boolean canBeCollidedWith() { return this.enabled; } // canBeCollidedWith

    @Override
    public boolean interactFirst(EntityPlayer player) { // interactFirst
        return this.enabled && this.draeton.interactFromPart(this, player);
    }

    /** setPosition from the part's centre-bottom. */
    public void place(double x, double y, double z) {
        this.prevPosX = this.lastTickPosX = x;
        this.prevPosY = this.lastTickPosY = y;
        this.prevPosZ = this.lastTickPosZ = z;
        this.setPosition(x, y, z);
    }
}
