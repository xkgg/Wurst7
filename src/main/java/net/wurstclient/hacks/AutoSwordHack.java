/*
 * Copyright (c) 2014-2026 Wurst-Imperium and contributors.
 *
 * This source code is subject to the terms of the GNU General Public
 * License, version 3. If a copy of the GPL was not distributed with this
 * file, You can obtain one at: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.wurstclient.hacks;

import java.util.OptionalDouble;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityGroup;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.AxeItem;
import net.minecraft.item.HoeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolItem;
import net.minecraft.item.TridentItem;
import net.minecraft.util.hit.EntityHitResult;
import net.wurstclient.Category;
import net.wurstclient.SearchTags;
import net.wurstclient.events.UpdateListener;
import net.wurstclient.hack.Hack;
import net.wurstclient.settings.CheckboxSetting;
import net.wurstclient.settings.EnumSetting;
import net.wurstclient.settings.SliderSetting;
import net.wurstclient.settings.SliderSetting.ValueDisplay;
import net.wurstclient.settings.filterlists.AutoSwordFilterList;
import net.wurstclient.settings.filterlists.EntityFilterList;
import net.wurstclient.util.EntityUtils;
import net.wurstclient.util.ItemUtils;

@SearchTags({"自动武器", "auto sword"})
public final class AutoSwordHack extends Hack implements UpdateListener
{
	private final EnumSetting<Priority> priority =
		new EnumSetting<>("优先级", Priority.values(), Priority.DPS);
	
	private final EnumSetting<WeaponType> preferredType = new EnumSetting<>(
		"偏好类型", "description.wurst.setting.autosword.preferred_type",
		WeaponType.values(), WeaponType.ANY);
	
	private final SliderSetting maxDpsLoss = new SliderSetting("最大 DPS 损失",
		"description.wurst.setting.autosword.max_dps_loss", 0.2, 0, 1, 0.01,
		ValueDisplay.PERCENTAGE);
	
	private final CheckboxSetting switchBack =
		new CheckboxSetting("切换回", "在\u00a7l释放时间\u00a7r过后切换回之前选择的物品栏。", true);
	
	private final SliderSetting releaseTime = new SliderSetting("释放时间",
		"自动剑从武器切换回之前选择的物品栏的时间。\n\n" + "仅在\u00a7l切换回\u00a7r被选中时生效。", 10, 1, 200,
		1, ValueDisplay.INTEGER.withSuffix(" 刻").withLabel(1, "1 刻"));
	
	private final EntityFilterList entityFilters = AutoSwordFilterList.create();
	
	private int oldSlot;
	private int timer;
	
	public AutoSwordHack()
	{
		super("自动武器");
		setCategory(Category.COMBAT);
		
		addSetting(priority);
		addSetting(preferredType);
		addSetting(maxDpsLoss);
		addSetting(switchBack);
		addSetting(releaseTime);
		entityFilters.forEach(this::addSetting);
	}
	
	@Override
	protected void onEnable()
	{
		oldSlot = -1;
		EVENTS.add(UpdateListener.class, this);
	}
	
	@Override
	protected void onDisable()
	{
		EVENTS.remove(UpdateListener.class, this);
		resetSlot();
	}
	
	@Override
	public void onUpdate()
	{
		if(MC.crosshairTarget instanceof EntityHitResult entityHitResult)
		{
			Entity entity = entityHitResult.getEntity();
			
			if(entity instanceof LivingEntity
				&& EntityUtils.IS_ATTACKABLE_MELEE.test(entity)
				&& entityFilters.testOne(entity))
				setSlot(entity);
		}
		
		// update timer
		if(timer > 0)
		{
			timer--;
			return;
		}
		
		resetSlot();
	}
	
	public void setSlot(Entity entity)
	{
		// check if active
		if(!isEnabled())
			return;
		
		// wait for AutoEat
		if(WURST.getHax().autoEatHack.isEating())
			return;
		
		// find best weapon
		PlayerInventory inventory = MC.player.getInventory();
		int heldSlot = inventory.selectedSlot;
		int hotbarSize = PlayerInventory.getHotbarSize();
		WeaponType preferred = preferredType.getSelected();
		double bestValue = Double.NEGATIVE_INFINITY;
		double preferredValue = Double.NEGATIVE_INFINITY;
		int bestSlot = -1;
		int preferredSlot = -1;
		for(int i = 0; i < hotbarSize; i++)
		{
			int slot = (heldSlot + i) % hotbarSize;
			ItemStack stack = inventory.getStack(slot);
			double value = getValue(stack, entity);
			
			if(value > bestValue)
			{
				bestValue = value;
				bestSlot = slot;
			}
			
			if(preferred.itemType != null && value > preferredValue
				&& preferred.itemType.isInstance(stack.getItem()))
			{
				preferredValue = value;
				preferredSlot = slot;
			}
		}
		
		if(bestSlot == -1)
			return;
		
		if(priority.getSelected() == Priority.DPS && preferredSlot != -1
			&& preferredValue >= bestValue * (1 - maxDpsLoss.getValue()))
			bestSlot = preferredSlot;
		
		// save old slot
		if(oldSlot == -1)
			oldSlot = heldSlot;
		
		inventory.selectedSlot = bestSlot;
		
		// start timer
		timer = releaseTime.getValueI();
	}
	
	private double getValue(ItemStack stack, Entity entity)
	{
		Item item = stack.getItem();
		if(stack.isEmpty()
			|| !(item instanceof ToolItem || item instanceof TridentItem))
			return Double.NEGATIVE_INFINITY;
		
		Priority mode = priority.getSelected();
		OptionalDouble speed = mode == Priority.DAMAGE ? OptionalDouble.empty()
			: ItemUtils.calculateModifiedAttribute(stack,
				EntityAttributes.GENERIC_ATTACK_SPEED, EquipmentSlot.MAINHAND);
		if(mode == Priority.SPEED)
			return speed.orElse(Double.NEGATIVE_INFINITY);
		
		OptionalDouble damage = ItemUtils.calculateModifiedAttribute(stack,
			EntityAttributes.GENERIC_ATTACK_DAMAGE, EquipmentSlot.MAINHAND);
		if(damage.isEmpty() && speed.isEmpty())
			return Double.NEGATIVE_INFINITY;
		
		EntityGroup group = entity instanceof LivingEntity le ? le.getGroup()
			: EntityGroup.DEFAULT;
		double hitDamage = damage
			.orElseGet(() -> MC.player
				.getAttributeBaseValue(EntityAttributes.GENERIC_ATTACK_DAMAGE))
			+ EnchantmentHelper.getAttackDamage(stack, group);
		
		if(mode == Priority.DAMAGE)
			return hitDamage;
		
		return hitDamage * speed.orElseGet(() -> MC.player
			.getAttributeBaseValue(EntityAttributes.GENERIC_ATTACK_SPEED));
	}
	
	private void resetSlot()
	{
		if(!switchBack.isChecked())
		{
			oldSlot = -1;
			return;
		}
		
		if(oldSlot != -1)
		{
			MC.player.getInventory().selectedSlot = oldSlot;
			oldSlot = -1;
		}
	}
	
	private enum Priority
	{
		SPEED("速度 (剑)"),
		DAMAGE("伤害 (斧)"),
		DPS("每秒伤害 (DPS)");
		
		private final String name;
		
		private Priority(String name)
		{
			this.name = name;
		}
		
		@Override
		public String toString()
		{
			return name;
		}
	}
	
	private enum WeaponType
	{
		ANY("任意", null),
		SWORD("剑", SwordItem.class),
		AXE("斧", AxeItem.class),
		TRIDENT("三叉戟", TridentItem.class),
		PICKAXE("镐", PickaxeItem.class),
		SHOVEL("锹", ShovelItem.class),
		HOE("锄", HoeItem.class);
		
		private final String name;
		private final Class<? extends Item> itemType;
		
		private WeaponType(String name, Class<? extends Item> itemType)
		{
			this.name = name;
			this.itemType = itemType;
		}
		
		@Override
		public String toString()
		{
			return name;
		}
	}
}
