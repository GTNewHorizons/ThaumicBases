package tb.network.proxy;

import java.awt.Color;
import java.util.Map;

import net.minecraft.world.World;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;
import it.unimi.dsi.fastutil.objects.Object2IntArrayMap;
import tb.core.TBCore;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.client.fx.ParticleEngine;
import thaumcraft.client.fx.particles.FXSparkle;

public class PacketFXPrimalShroom implements IMessage, IMessageHandler<PacketFXPrimalShroom, IMessage> {

    private Map<Aspect, Integer> aspects;
    private int x;
    private int y;
    private int z;

    public PacketFXPrimalShroom(final Map<Aspect, Integer> aspects, final int x, final int y, final int z) {
        this.aspects = aspects;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public PacketFXPrimalShroom() {}

    @Override
    public void fromBytes(final ByteBuf buf) {
        aspects = new Object2IntArrayMap<>();
        x = buf.readInt();
        y = buf.readInt();
        z = buf.readInt();
        final int aspectSize = Math.min(
            buf.readInt(),
            Aspect.getPrimalAspects()
                .size());
        for (int i = 0; i < aspectSize; i++) {
            final Aspect aspect = Aspect.getAspect(ByteBufUtils.readUTF8String(buf));
            final int amount = buf.readInt();

            if (aspect != null) {
                aspects.put(aspect, amount);
            }
        }
    }

    @Override
    public void toBytes(final ByteBuf buf) {
        buf.writeInt(x);
        buf.writeInt(y);
        buf.writeInt(z);
        buf.writeInt(
            Math.min(
                aspects.size(),
                Aspect.getPrimalAspects()
                    .size()));
        for (Map.Entry<Aspect, Integer> entry : aspects.entrySet()) {
            ByteBufUtils.writeUTF8String(
                buf,
                entry.getKey()
                    .getTag());
            buf.writeInt(entry.getValue());
        }
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IMessage onMessage(final PacketFXPrimalShroom message, final MessageContext ctx) {
        if (!message.aspects.isEmpty()) {
            final World world = TBCore.proxy.clientWorld();
            final int degreesPerParticle = 360 / message.aspects.size();

            int i = 0;
            for (Map.Entry<Aspect, Integer> entry : message.aspects.entrySet()) {
                final Aspect aspect = entry.getKey();
                final int magnitude = entry.getValue();
                final Color color = new Color(aspect.getColor());

                FXSparkle fx = new FXSparkle(
                    world,
                    message.x + 0.5
                        + 0.25
                            * Math.sin(Math.toRadians(i * degreesPerParticle + world.rand.nextInt(degreesPerParticle))),
                    message.y + 0.5 + (-0.125 + world.rand.nextDouble() * 0.125),
                    message.z + 0.5
                        + 0.25
                            * Math.cos(Math.toRadians(i * degreesPerParticle + world.rand.nextInt(degreesPerParticle))),
                    (float) magnitude,
                    color.getRed() / 255f,
                    color.getGreen() / 255f,
                    color.getBlue() / 255f,
                    3);
                fx.noClip = true;
                fx.setGravity(-0.125f);
                ParticleEngine.instance.addEffect(world, fx);

                i++;
            }
        }
        return null;
    }
}
