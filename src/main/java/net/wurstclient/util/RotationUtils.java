/*
 * Copyright (c) 2014-2026 Wurst-Imperium and contributors.
 *
 * This source code is subject to the terms of the GNU General Public
 * License, version 3. If a copy of the GPL was not distributed with this
 * file, You can obtain one at: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.wurstclient.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.wurstclient.RotationFaker;
import net.wurstclient.WurstClient;

public enum RotationUtils
{
	;
	
	private static final MinecraftClient MC = WurstClient.MC;
	
	public static Vec3d getClientLookVec(float partialTicks)
	{
		float yaw = MC.player.getYaw(partialTicks);
		float pitch = MC.player.getPitch(partialTicks);
		return new Rotation(yaw, pitch).toLookVec();
	}
	
	public static Vec3d getServerLookVec()
	{
		RotationFaker rf = WurstClient.INSTANCE.getRotationFaker();
		return new Rotation(rf.getServerYaw(), rf.getServerPitch()).toLookVec();
	}
	
	public static Rotation getNeededRotations(Vec3d vec)
	{
		Vec3d eyes = MC.player.getEyePos();
		
		double diffX = vec.x - eyes.x;
		double diffZ = vec.z - eyes.z;
		double yaw = Math.toDegrees(Math.atan2(diffZ, diffX)) - 90F;
		
		double diffY = vec.y - eyes.y;
		double diffXZ = Math.sqrt(diffX * diffX + diffZ * diffZ);
		double pitch = -Math.toDegrees(Math.atan2(diffY, diffXZ));
		
		return Rotation.wrapped((float)yaw, (float)pitch);
	}
	
	public static double getAngleToLookVec(Vec3d vec)
	{
		ClientPlayerEntity player = MC.player;
		Rotation current = new Rotation(player.getYaw(), player.getPitch());
		Rotation needed = getNeededRotations(vec);
		return current.getAngleTo(needed);
	}
	
	public static float getHorizontalAngleToLookVec(Vec3d vec)
	{
		float currentYaw = MathHelper.wrapDegrees(MC.player.getYaw());
		float neededYaw = getNeededRotations(vec).yaw();
		return MathHelper.wrapDegrees(currentYaw - neededYaw);
	}
	
	public static double getYawPitchDistanceToLookVec(Vec3d vec)
	{
		ClientPlayerEntity player = MC.player;
		Rotation current = new Rotation(player.getYaw(), player.getPitch());
		Rotation needed = getNeededRotations(vec);
		return current.getYawPitchDistanceTo(needed);
	}
	
	public static double getAngleToLastReportedLookVec(Vec3d vec)
	{
		Rotation needed = getNeededRotations(vec);
		return getLastReportedRotation().getAngleTo(needed);
	}
	
	public static Rotation getClientRotation()
	{
		ClientPlayerEntity player = MC.player;
		return new Rotation(player.getYaw(), player.getPitch());
	}
	
	public static Rotation getLastReportedRotation()
	{
		ClientPlayerEntity player = MC.player;
		
		// lastYaw/Pitch do not get updated when the player is in a vehicle
		return player.hasVehicle() ? getClientRotation()
			: new Rotation(player.lastYaw, player.lastPitch);
	}
	
	public static double getDegreesPerMouseUnit()
	{
		double sensitivity =
			MC.options.getMouseSensitivity().getValue() * 0.6F + 0.2F;
		return sensitivity * sensitivity * sensitivity * 8 * 0.15F;
	}
	
	/**
	 * Casts a ray from the player's eye position along the given rotation and
	 * returns the point where it first intersects the given box, the player's
	 * eye position if it is inside the box, or <code>null</code> if the ray
	 * misses.
	 */
	public static Vec3d raycastBox(Rotation rotation, Box box)
	{
		Vec3d start = MC.player.getEyePos();
		if(box.contains(start))
			return start;
		
		Vec3d center = box.getCenter();
		Vec3d maxCorner = new Vec3d(box.maxX, box.maxY, box.maxZ);
		double maxDist =
			start.distanceTo(center) + center.distanceTo(maxCorner) + 1;
		Vec3d end = start.add(rotation.toLookVec().multiply(maxDist));
		return box.raycast(start, end).orElse(null);
	}
	
	/**
	 * Returns the next rotation that the player should be facing in order to
	 * slowly turn towards the specified end rotation, at a rate of roughly
	 * <code>maxChange</code> degrees per tick.
	 */
	public static Rotation slowlyTurnTowards(Rotation end, float maxChange)
	{
		return getLastReportedRotation().slowlyTurnTowards(end, maxChange);
	}
	
	/**
	 * Limits the change in angle between the current and intended rotation to
	 * the specified maximum change. Useful for smoothing out rotations and
	 * making combat hacks harder to detect.
	 *
	 * <p>
	 * For best results, do not wrap the current angle before calling this
	 * method!
	 */
	public static float limitAngleChange(float current, float intended,
		float maxChange)
	{
		float currentWrapped = MathHelper.wrapDegrees(current);
		float intendedWrapped = MathHelper.wrapDegrees(intended);
		
		float change = MathHelper.wrapDegrees(intendedWrapped - currentWrapped);
		change = MathHelper.clamp(change, -maxChange, maxChange);
		
		return current + change;
	}
	
	/**
	 * Removes unnecessary changes in angle caused by wrapping. Useful for
	 * making combat hacks harder to detect.
	 *
	 * <p>
	 * For example, if the current angle is 179 degrees and the intended angle
	 * is -179 degrees, you only need to turn 2 degrees to face the intended
	 * angle, not 358 degrees.
	 *
	 * <p>
	 * DO NOT wrap the current angle before calling this method! You will get
	 * incorrect results if you do.
	 */
	public static float limitAngleChange(float current, float intended)
	{
		float currentWrapped = MathHelper.wrapDegrees(current);
		float intendedWrapped = MathHelper.wrapDegrees(intended);
		
		float change = MathHelper.wrapDegrees(intendedWrapped - currentWrapped);
		
		return current + change;
	}
}
