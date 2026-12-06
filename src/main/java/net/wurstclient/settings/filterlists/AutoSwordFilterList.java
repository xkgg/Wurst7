/*
 * Copyright (c) 2014-2026 Wurst-Imperium and contributors.
 *
 * This source code is subject to the terms of the GNU General Public
 * License, version 3. If a copy of the GPL was not distributed with this
 * file, You can obtain one at: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.wurstclient.settings.filterlists;

import java.util.ArrayList;
import java.util.List;

import net.wurstclient.settings.filters.*;

public final class AutoSwordFilterList extends EntityFilterList
{
	private AutoSwordFilterList(List<EntityFilter> filters)
	{
		super(filters);
	}
	
	public static AutoSwordFilterList create()
	{
		ArrayList<EntityFilter> builder = new ArrayList<>();
		
		builder.add(FilterPlayersSetting.genericCombat(false));
		builder.add(FilterCreativeSetting.genericCombat(true));
		builder.add(FilterSleepingSetting.genericCombat(false));
		builder.add(FilterFlyingSetting.genericCombat(0));
		builder.add(FilterHostileSetting.genericCombat(false));
		builder.add(FilterNeutralSetting
			.genericCombat(AttackDetectingEntityFilter.Mode.OFF));
		builder.add(FilterPassiveSetting.genericCombat(false));
		builder.add(FilterPassiveWaterSetting.genericCombat(false));
		builder.add(FilterBabiesSetting.genericCombat(false));
		builder.add(FilterBatsSetting.genericCombat(false));
		builder.add(FilterSlimesSetting.genericCombat(false));
		builder.add(FilterPetsSetting.genericCombat(false));
		builder.add(FilterVillagersSetting.genericCombat(false));
		builder.add(FilterZombieVillagersSetting.genericCombat(false));
		builder.add(FilterGolemsSetting.genericCombat(false));
		builder.add(FilterPiglinsSetting
			.genericCombat(AttackDetectingEntityFilter.Mode.OFF));
		builder.add(FilterZombiePiglinsSetting
			.genericCombat(AttackDetectingEntityFilter.Mode.OFF));
		builder.add(FilterEndermenSetting
			.genericCombat(AttackDetectingEntityFilter.Mode.OFF));
		builder.add(FilterShulkersSetting.genericCombat(false));
		builder.add(FilterAllaysSetting.genericCombat(false));
		builder.add(FilterInvisibleSetting.genericCombat(false));
		builder.add(FilterNamedSetting.genericCombat(false));
		builder.add(FilterProjectilesSetting.genericCombat(true));
		builder.add(FilterArmorStandsSetting.genericCombat(true));
		builder.add(FilterCrystalsSetting.genericCombat(true));
		builder.add(FilterInteractionsSetting.genericCombat(true));
		
		return new AutoSwordFilterList(builder);
	}
}
