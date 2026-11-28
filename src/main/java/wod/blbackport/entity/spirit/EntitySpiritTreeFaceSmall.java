package wod.blbackport.entity.spirit;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.world.gen.SpiritTrees;

/**
 * Port of the 1.12 EntitySpiritTreeFaceSmall: small faces on the spirit tree branches (see the base class for models
 * and stats). Spit damage 3; tracks a target within 28 blocks; targets whoever hurt it, players; inactive in peaceful;
 * moves over the branch anchors of its tree. Loot as 1.12 spirit_tree_face_small.json: 1 in 3 a sap spit (+0..1
 * looting), 1 in 9 the small mask.
 */
public class EntitySpiritTreeFaceSmall extends EntitySpiritTreeFaceSmallBase implements IMob {

    public EntitySpiritTreeFaceSmall(World world) {
        super(world);
    }

    @Override
    protected void initAI() {
        this.targetTasks.addTask(0, new EntityAIHurtByTarget(this, true));
        this.targetTasks.addTask(1, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, false));
        this.tasks.addTask(0, new AITrackTarget(this, true, 28.0D));
        this.tasks.addTask(1, new AIAttackMelee(this));
        this.tasks.addTask(2, new AISpit(this, 3.0F));
    }

    @Override
    public boolean isActive() {
        return this.worldObj.difficultySetting != EnumDifficulty.PEACEFUL;
    }

    @Override
    public List<int[]> findNearbyBlocksForMovement() {
        SpiritTrees.Tree t = this.getTree();
        if (t != null && !t.smallFaces.isEmpty()) return new ArrayList<int[]>(t.smallFaces);
        return super.findNearbyBlocksForMovement();
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) { // spirit_tree_face_small.json
        if (this.noDrops || WoDBetweenlandsBackport.sapSpit == null) return;
        if (this.rand.nextInt(3) == 0) {
            int n = 1 + this.rand.nextInt(looting + 1);
            this.entityDropItem(new ItemStack(WoDBetweenlandsBackport.sapSpit, n), 0);
        }
        if (this.rand.nextInt(9) == 0) this.entityDropItem(new ItemStack(WoDBetweenlandsBackport.spiritTreeFaceSmallMask), 0);
    }
}
