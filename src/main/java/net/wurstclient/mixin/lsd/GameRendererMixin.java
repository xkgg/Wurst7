/*
 * Copyright (c) 2014-2026 Wurst-Imperium and contributors.
 *
 * This source code is subject to the terms of the GNU General Public
 * License, version 3. If a copy of the GPL was not distributed with this
 * file, You can obtain one at: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.wurstclient.mixin.lsd;

import java.io.IOException;

import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.google.gson.JsonSyntaxException;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.PostEffectProcessor;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.util.Identifier;
import net.wurstclient.WurstClient;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin
{
	@Shadow
	@Final
	private static Logger LOGGER;
	
	@Shadow
	@Final
	private MinecraftClient client;
	
	@Unique
	private PostEffectProcessor wurstLsdEffect;
	
	@Inject(method = "render", at = @At("HEAD"))
	private void releaseInactiveEffect(float tickDelta, long startTime,
		boolean tick, CallbackInfo ci)
	{
		if(wurstLsdEffect != null && (client.world == null
			|| !WurstClient.INSTANCE.getHax().lsdHack.isEnabled()))
			closeLsdEffect();
	}
	
	// Run after vanilla's post effect and before the HUD is drawn.
	@Inject(method = "render",
		at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gl/Framebuffer;beginWrite(Z)V",
			ordinal = 0),
		slice = @Slice(from = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/render/WorldRenderer;drawEntityOutlinesFramebuffer()V")))
	private void renderLsdEffect(float tickDelta, long startTime, boolean tick,
		CallbackInfo ci)
	{
		var hax = WurstClient.INSTANCE.getHax();
		if(hax == null || !hax.lsdHack.isEnabled())
			return;
		
		if(wurstLsdEffect == null)
			try
			{
				wurstLsdEffect =
					new PostEffectProcessor(client.getTextureManager(),
						client.getResourceManager(), client.getFramebuffer(),
						new Identifier("shaders/post/wobble.json"));
				wurstLsdEffect.setupDimensions(
					client.getWindow().getFramebufferWidth(),
					client.getWindow().getFramebufferHeight());
			}catch(IOException | JsonSyntaxException e)
			{
				LOGGER.warn("Failed to load the LSD shader", e);
				hax.lsdHack.setEnabled(false);
				return;
			}
		
		RenderSystem.disableBlend();
		RenderSystem.disableDepthTest();
		RenderSystem.resetTextureMatrix();
		wurstLsdEffect.render(tickDelta);
	}
	
	@Inject(method = "onResized", at = @At("RETURN"))
	private void resizeLsdEffect(int width, int height, CallbackInfo ci)
	{
		if(wurstLsdEffect != null)
			wurstLsdEffect.setupDimensions(width, height);
	}
	
	@Inject(method = {"close", "loadPrograms"}, at = @At("HEAD"))
	private void releaseLsdEffect(CallbackInfo ci)
	{
		closeLsdEffect();
	}
	
	@Unique
	private void closeLsdEffect()
	{
		if(wurstLsdEffect != null)
		{
			wurstLsdEffect.close();
			wurstLsdEffect = null;
		}
	}
}
