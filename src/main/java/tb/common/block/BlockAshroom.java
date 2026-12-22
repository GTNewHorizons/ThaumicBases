package tb.common.block;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.google.common.collect.ImmutableMap;

import cpw.mods.fml.common.network.NetworkRegistry;
import it.unimi.dsi.fastutil.objects.Object2IntArrayMap;
import tb.core.TBCore;
import tb.network.proxy.PacketFXPrimalShroom;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.wands.IWandable;
import thaumcraft.common.entities.EntityAspectOrb;
import thaumcraft.common.items.wands.ItemWandCasting;

public class BlockAshroom extends BlockTBPlant implements IWandable {

    public BlockAshroom(int stages, int delay, boolean isCrop) {
        super(stages, delay, isCrop);
    }

    @Override
    public void func_149853_b(World w, Random r, int x, int y, int z) {
        int meta = w.getBlockMetadata(x, y, z);
        w.setBlockMetadataWithNotify(x, y, z, Math.min(growthStages, meta + 1), 3);
    }

    public boolean canBlockStay(World w, int x, int y, int z) {
        // Only allow it to be placed on full Blocks
        return (w.getBlock(x, y - 1, z)).isNormalCube();
    }

    @Override
    public boolean onBlockActivated(World aWorld, int aX, int aY, int aZ, EntityPlayer aPlayer, int aSide, float pX,
        float pY, float pZ) {
        // Do nothing when right clicked
        return false;

    }

    protected boolean func_150109_e(World p_150109_1_, int p_150109_2_, int p_150109_3_, int p_150109_4_) {
        if (!this.canPlaceBlockAt(p_150109_1_, p_150109_2_, p_150109_3_, p_150109_4_)) {
            if (p_150109_1_.getBlock(p_150109_2_, p_150109_3_, p_150109_4_) == this) {
                this.dropBlockAsItem(
                    p_150109_1_,
                    p_150109_2_,
                    p_150109_3_,
                    p_150109_4_,
                    p_150109_1_.getBlockMetadata(p_150109_2_, p_150109_3_, p_150109_4_),
                    0);
                p_150109_1_.setBlockToAir(p_150109_2_, p_150109_3_, p_150109_4_);
            }

            return false;
        } else {
            return true;
        }
    }

    @Override
    public void onBlockHarvested(World world, int x, int y, int z, int metadata, EntityPlayer player) {
        if (metadata >= this.growthStages - 1) {
            getAspectDrops(world, Aspect.getPrimalAspects()).forEach((aspect, orbSize) -> {
                if (!world.isRemote) {
                    EntityAspectOrb orb = new EntityAspectOrb(world, x, y, z, aspect, orbSize);
                    world.spawnEntityInWorld(orb);
                }
            });
        }
        super.onBlockHarvested(world, x, y, z, metadata, player);
    }

    @Override
    public int onWandRightClick(final World world, final ItemStack wandStack, final EntityPlayer player, final int x, final int y, final int z, final int side, final int metadata) {
        if (wandStack.getItem() instanceof final ItemWandCasting wandItem && metadata >= this.growthStages - 1) {
            if (!world.isRemote) {
                final ArrayList<Aspect> availableAspects = new ArrayList<>();
                for (Aspect primal : Aspect.getPrimalAspects()) {
                    if (wandItem.addVis(wandStack, primal, 1, false) < 1) {
                        availableAspects.add(primal);
                    }
                }

                if (availableAspects.isEmpty()) {
                    return 0;
                }

                final Map<Aspect, Integer> aspects = getAspectDrops(world, availableAspects);
                for (Map.Entry<Aspect, Integer> entry : aspects.entrySet()) {
                    wandItem.addVis(wandStack, entry.getKey(), entry.getValue(), true);
                }

                world.playSoundEffect(x, y, z, "random.orb", 0.1F, 0.5F * ((world.rand.nextFloat() - world.rand.nextFloat()) * 0.7F + 1.8F));
                TBCore.network.sendToAllAround(new PacketFXPrimalShroom(aspects, x, y, z), new NetworkRegistry.TargetPoint(world.provider.dimensionId, x, y, z, 32));
                world.setBlockMetadataWithNotify(x, y, z, 0, 3);
                return 1;
            }
        }

        return 0;
    }

    @Override
    public ItemStack onWandRightClick(final World world, final ItemStack wandStack, final EntityPlayer player) {
        return wandStack;
    }

    @Override
    public void onUsingWandTick(final ItemStack var1, final EntityPlayer var2, final int var3) {}

    @Override
    public void onWandStoppedUsing(final ItemStack var1, final World var2, final EntityPlayer var3, final int var4) {}

    private Map<Aspect, Integer> getAspectDrops(World world, List<Aspect> allowedAspects) {
        if (allowedAspects.isEmpty()) {
            return ImmutableMap.of();
        }

        // should be close enough to the rate of the old logic.
        final int dropCount = 8 + (int) Math.round(world.rand.nextDouble() * 11.76742);
        final Map<Aspect, Integer> results = new Object2IntArrayMap<>();

        if (allowedAspects.size() == 1) {
            // noinspection SequencedCollectionMethodCanBeUsed
            results.put(allowedAspects.get(0), dropCount);
        } else {
            for (int i = 0; i < dropCount; i++) {
                final Aspect aspect = allowedAspects.get(world.rand.nextInt(allowedAspects.size()));
                results.merge(aspect, 1, Integer::sum);
            }
        }

        return results;
    }
}
