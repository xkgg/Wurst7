/*
 * Copyright (c) 2014-2026 Wurst-Imperium and contributors.
 *
 * This source code is subject to the terms of the GNU General Public
 * License, version 3. If a copy of the GPL was not distributed with this
 * file, You can obtain one at: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.wurstclient.util;

import java.util.function.Predicate;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.dragon.EnderDragonPart;
import net.minecraft.entity.decoration.InteractionEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.vehicle.AbstractMinecartEntity;
import net.minecraft.entity.projectile.AbstractFireballEntity;
import net.minecraft.entity.projectile.ShulkerBulletEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.wurstclient.WurstClient;

public enum EntityUtils
{
	;
	
	protected static final WurstClient WURST = WurstClient.INSTANCE;
	protected static final MinecraftClient MC = WurstClient.MC;
	
	public static Stream<Entity> getFollowableEntities()
	{
		return StreamSupport.stream(MC.world.getEntities().spliterator(), false)
			.filter(e -> !e.isRemoved())
			.filter(e -> e instanceof LivingEntity
				&& ((LivingEntity)e).getHealth() > 0
				|| e instanceof AbstractMinecartEntity
				|| e instanceof InteractionEntity)
			.filter(e -> e != MC.player && !(e instanceof FakePlayerEntity));
	}
	
	public static Stream<Entity> getAttackableEntities()
	{
		return getMeleeAttackableEntities();
	}
	
	public static Stream<Entity> getMeleeAttackableEntities()
	{
		return StreamSupport.stream(MC.world.getEntities().spliterator(), true)
			.filter(IS_ATTACKABLE_MELEE);
	}
	
	public static Stream<Entity> getRangedAttackableEntities()
	{
		return StreamSupport.stream(MC.world.getEntities().spliterator(), true)
			.filter(IS_ATTACKABLE_RANGED);
	}
	
	public static final Predicate<Entity> IS_ATTACKABLE_MELEE = e -> e != null
		&& !e.isRemoved()
		&& (e instanceof LivingEntity && ((LivingEntity)e).getHealth() > 0
			|| e instanceof EndCrystalEntity || e instanceof EnderDragonPart
			|| e instanceof ShulkerBulletEntity
			|| e instanceof AbstractFireballEntity
			|| e instanceof InteractionEntity)
		&& e != MC.player && !(e instanceof FakePlayerEntity)
		&& !WURST.getFriends().isFriend(e);
	
	public static final Predicate<Entity> IS_ATTACKABLE_RANGED =
		IS_ATTACKABLE_MELEE.and(e -> !(e instanceof InteractionEntity));
	
	public static final Predicate<Entity> IS_ATTACKABLE = IS_ATTACKABLE_MELEE;
	
	public static Stream<AnimalEntity> getValidAnimals()
	{
		return StreamSupport.stream(MC.world.getEntities().spliterator(), true)
			.filter(AnimalEntity.class::isInstance).map(e -> (AnimalEntity)e)
			.filter(IS_VALID_ANIMAL);
	}
	
	public static final Predicate<AnimalEntity> IS_VALID_ANIMAL =
		a -> a != null && !a.isRemoved() && a.getHealth() > 0;
	
	public static double distanceToHitboxSq(Entity e)
	{
		Vec3d eyes = MC.player.getEyePos();
		Box box = e.getBoundingBox();
		double x = MathHelper.clamp(eyes.x, box.minX, box.maxX);
		double y = MathHelper.clamp(eyes.y, box.minY, box.maxY);
		double z = MathHelper.clamp(eyes.z, box.minZ, box.maxZ);
		return eyes.squaredDistanceTo(new Vec3d(x, y, z));
	}
	
	public static EntityHitResult createHitResult(Entity e)
	{
		return createHitResult(e, e.getBoundingBox().getCenter());
	}
	
	public static EntityHitResult createHitResult(Entity e, Vec3d aimPoint)
	{
		Box box = e.getBoundingBox();
		Vec3d start = MC.player.getEyePos();
		Vec3d hitVec = box.raycast(start, aimPoint).orElse(start);
		return new EntityHitResult(e, hitVec);
	}
	
	/**
	 * Interpolates (or "lerps") between the entity's position in the previous
	 * tick and its position in the current tick to get the exact position where
	 * the entity will be rendered in the next frame.
	 *
	 * <p>
	 * This interpolation is important for smooth animations. Using the entity's
	 * current tick position directly would cause animations to look choppy
	 * because that position is only updated 20 times per second.
	 */
	public static Vec3d getLerpedPos(Entity e, float partialTicks)
	{
		// When an entity is removed, it stops moving and its lastRenderX/Y/Z
		// values are no longer updated.
		if(e.isRemoved())
			return e.getPos();
		
		double x = MathHelper.lerp(partialTicks, e.lastRenderX, e.getX());
		double y = MathHelper.lerp(partialTicks, e.lastRenderY, e.getY());
		double z = MathHelper.lerp(partialTicks, e.lastRenderZ, e.getZ());
		return new Vec3d(x, y, z);
	}
	
	/**
	 * Interpolates (or "lerps") between the entity's bounding box in the
	 * previous tick and its bounding box in the current tick to get the exact
	 * bounding box that the entity will have in the next frame.
	 *
	 * <p>
	 * This interpolation is important for smooth animations. Using the entity's
	 * current tick bounding box directly would cause animations to look choppy
	 * because that box, just like the position, is only updated 20 times per
	 * second.
	 */
	public static Box getLerpedBox(Entity e, float partialTicks)
	{
		// When an entity is removed, it stops moving and its lastRenderX/Y/Z
		// values are no longer updated.
		if(e.isRemoved())
			return e.getBoundingBox();
		
		Vec3d offset = getLerpedPos(e, partialTicks).subtract(e.getPos());
		return e.getBoundingBox().offset(offset);
	}
}
