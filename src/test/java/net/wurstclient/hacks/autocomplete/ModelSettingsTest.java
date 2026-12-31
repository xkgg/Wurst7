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

import com.google.gson.JsonPrimitive;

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
	
	@Test
	void customEndpointKeepsChatAndModernModesDistinct()
	{
		ModelSettings settings = new ModelSettings();
		OpenAiMessageCompleter completer = new OpenAiMessageCompleter(settings);
		
		var modernParams = completer.buildParams("hello", 1);
		assertTrue(modernParams.has("messages"));
		assertEquals("low", modernParams.get("reasoning_effort").getAsString());
		assertTrue(modernParams.has("max_completion_tokens"));
		assertTrue(!modernParams.has("temperature"));
		
		settings.customModel.fromJson(new JsonPrimitive("local-chat"));
		var chatParams = completer.buildParams("hello", 1);
		assertTrue(chatParams.has("messages"));
		assertTrue(chatParams.has("max_tokens"));
		assertTrue(!chatParams.has("max_completion_tokens"));
		
		settings.openaiChatEndpoint.fromJson(
			new JsonPrimitive("http://localhost:8080/v1/chat/completions"));
		assertTrue(settings.usesCustomEndpoint());
	}
}
