/*
 * Copyright (c) 2014-2026 Wurst-Imperium and contributors.
 *
 * This source code is subject to the terms of the GNU General Public
 * License, version 3. If a copy of the GPL was not distributed with this
 * file, You can obtain one at: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.wurstclient.hacks.autocomplete;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

class ModelSettingsTest
{
	@Test
	void usesCurrentOpenAiModels()
	{
		ModelSettings settings = new ModelSettings();
		
		assertEquals(ModelSettings.OpenAiModel.GPT_6_3_ASTRA,
			settings.openAiModel.getSelected());
		assertArrayEquals(
			new String[]{"gpt-6.3-astra", "gpt-6.2-sol", "gpt-6.1-terra",
				"gpt-6-luna", "gpt-5.4", "gpt-5.4-mini"},
			Arrays.stream(settings.openAiModel.getValues())
				.map(Object::toString).toArray(String[]::new));
		assertTrue(settings.openAiModel.getSelected().isChatModel());
	}
}
