package tb.common.block;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Map;
import java.util.Random;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import it.unimi.dsi.fastutil.objects.Object2IntArrayMap;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.wands.IWandable;
import thaumcraft.client.fx.ParticleEngine;
import thaumcraft.client.fx.particles.FXSparkle;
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
            getAspectDrops(world).forEach((aspect, orbSize) -> {
                EntityAspectOrb orb = new EntityAspectOrb(world, x, y, z, aspect, orbSize);
                if (!world.isRemote) world.spawnEntityInWorld(orb);
            });
        }
        super.onBlockHarvested(world, x, y, z, metadata, player);
    }

    @Override
    public int onWandRightClick(final World world, final ItemStack wandStack, final EntityPlayer player, final int x, final int y, final int z, final int side, final int metadata) {
        if (wandStack.getItem() instanceof final ItemWandCasting wandItem && metadata >= this.growthStages - 1) {
            if (!world.isRemote) {
                final Map<Aspect, Integer> aspects = getAspectDrops(world);
                boolean shouldRevert = false;

                for (Map.Entry<Aspect, Integer> entry : aspects.entrySet()) {
                    final Aspect aspect = entry.getKey();
                    final int amount = entry.getValue();

                    final int remainder = wandItem.addVis(wandStack, aspect, amount, true);
                    if (remainder < amount) {
                        shouldRevert = true;
                    }
                }

                if (shouldRevert) {
                    world.playSoundEffect(x, y, z, "random.orb", 0.1F, 0.5F * ((world.rand.nextFloat() - world.rand.nextFloat()) * 0.7F + 1.8F));

                    if (!aspects.isEmpty()) {
                        final int degreesPerParticle = 360 / aspects.size();

                        int i = 0;
                        for (Map.Entry<Aspect, Integer> entry : aspects.entrySet()) {
                            final Aspect aspect = entry.getKey();
                            final int magnitude = entry.getValue();
                            final Color color = new Color(aspect.getColor());

                            FXSparkle fx = new FXSparkle(
                                    world,
                                    x + 0.5 + 0.25 * Math.sin(Math.toRadians(i * degreesPerParticle + world.rand.nextInt(degreesPerParticle))),
                                    y + 0.5 + (-0.125 + world.rand.nextDouble() * 0.125),
                                    z + 0.5 + 0.25 * Math.cos(Math.toRadians(i * degreesPerParticle + world.rand.nextInt(degreesPerParticle))),
                                    (float)magnitude,
                                    color.getRed() / 255f,
                                    color.getGreen() / 255f,
                                    color.getBlue() / 255f,
                                    3
                            );
                            fx.noClip = true;
                            fx.setGravity(-0.125f);
                            ParticleEngine.instance.addEffect(world, fx);

                            i++;
                        }
                    }

                    world.setBlockMetadataWithNotify(x, y, z, 0, 3);
                    return 1;
                }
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

    private Map<Aspect, Integer> getAspectDrops(World world) {
        // should be close enough to the rate of the old logic.
        final int dropCount = 8 + (int) Math.round(world.rand.nextDouble() * 11.76742);
        final ArrayList<Aspect> primals = Aspect.getPrimalAspects();
        final Map<Aspect, Integer> results = new Object2IntArrayMap<>();

        for (int i = 0; i < dropCount; i++) {
            final Aspect aspect = primals.get(world.rand.nextInt(primals.size()));
            results.merge(aspect, 1, Integer::sum);
        }

        return results;
    }
}
