package net.byws.selectiummod.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.byws.selectiummod.ui.FormattingUtils;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = PlayerInfo.class, priority = 1)
public abstract class PlayerInfoMixin
{
    @ModifyReturnValue(method = "getTabListDisplayName", at = @At("RETURN"))
    private Component overrideNameColor(Component original)
    {
        return FormattingUtils.getConfiguredName(original, ((PlayerInfo)(Object)this).getProfile().name());
    }
}
