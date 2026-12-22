package net.byws.selectiummod.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.WeakHashMap;
import java.util.concurrent.TimeUnit;

import net.byws.selectiummod.config.ConfigJsonObj;
import net.byws.selectiummod.config.ConfigManager;

@Mixin(ClientPacketListener.class)
abstract class CombatPacketMixin
{
    @Unique
    private static final long HIT_REGISTER_WINDOW = TimeUnit.SECONDS.toNanos(5);

    @Unique
    private final WeakHashMap<Player, Long> playersHit = new WeakHashMap<>();

    @Inject(method = "handleDamageEvent", at = @At("RETURN"))
    private void detectDamage(ClientboundDamageEventPacket packet, CallbackInfo ci)
    {
        if (!(((ClientPacketListener)(Object)this).getLevel().getEntity(packet.entityId()) instanceof Player victim)) return;

        var local = Minecraft.getInstance().player;
        if (local == null) return;

        int cause = packet.sourceCauseId();

        if (victim != local && cause == local.getId()) playersHit.put(victim, System.nanoTime());
        else if (cause != -1) playersHit.remove(victim);
    }

    @Inject(method = "handleEntityEvent", at = @At("RETURN"))
    private void detectDeath(ClientboundEntityEventPacket packet, CallbackInfo ci)
    {
        byte event = packet.getEventId();
        if ((event != EntityEvent.DEATH && event != EntityEvent.PROTECTED_FROM_DEATH) ||
                !(packet.getEntity(((ClientPacketListener)(Object)this).getLevel()) instanceof Player victim)) return;

        Long hit = playersHit.remove(victim);

        if ((event == EntityEvent.DEATH) && hit != null && System.nanoTime() - hit <= HIT_REGISTER_WINDOW)
        {
            ConfigManager configManager = ConfigManager.getInstance();

            ConfigJsonObj.PlayerData playerData = configManager.getPlayerData(victim.getUUID());
            if (playerData == null) return;

            if (playerData.personalCategory == ConfigJsonObj.Category.TARGET) configManager.addKills(1,true);
            if (playerData.sharedCategory == ConfigJsonObj.Category.TARGET) configManager.addKills(1,false);
        }
    }
}