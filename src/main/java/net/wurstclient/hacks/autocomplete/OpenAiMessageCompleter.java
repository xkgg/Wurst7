/*
 * Copyright (c) 2014-2026 Wurst-Imperium and contributors.
 *
 * This source code is subject to the terms of the GNU General Public
 * License, version 3. If a copy of the GPL was not distributed with this
 * file, You can obtain one at: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.wurstclient.hacks.autocomplete;

import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.wurstclient.util.json.JsonException;
import net.wurstclient.util.json.JsonUtils;
import net.wurstclient.util.json.WsonObject;

public final class OpenAiMessageCompleter extends MessageCompleter
{
	public OpenAiMessageCompleter(ModelSettings modelSettings)
	{
		super(modelSettings);
	}
	
	@Override
	protected JsonObject buildParams(String prompt, int maxSuggestions)
	{
		// build the request parameters
		JsonObject params = new JsonObject();
		params.addProperty("stop",
			modelSettings.stopSequence.getSelected().getSequence());
		if(usesModernParameters())
		{
			params.addProperty("reasoning_effort", "low");
			params.addProperty("max_completion_tokens",
				modelSettings.maxTokens.getValueI());
		}else
		{
			params.addProperty("max_tokens",
				modelSettings.maxTokens.getValueI());
			params.addProperty("temperature",
				modelSettings.temperature.getValue());
			params.addProperty("top_p", modelSettings.topP.getValue());
			params.addProperty("presence_penalty",
				modelSettings.presencePenalty.getValue());
			params.addProperty("frequency_penalty",
				modelSettings.frequencyPenalty.getValue());
		}
		params.addProperty("n", maxSuggestions);
		
		// determine model name and type
		boolean customModel = hasCustomModel();
		String modelName = customModel ? modelSettings.customModel.getValue()
			: modelSettings.openAiModel.getSelected().toString();
		boolean chatModel = isChatModel();
		
		// add the model name
		params.addProperty("model", modelName);
		
		// add the prompt, depending on model type
		if(chatModel)
		{
			JsonArray messages = new JsonArray();
			JsonObject systemMessage = new JsonObject();
			systemMessage.addProperty("role", "system");
			systemMessage.addProperty("content",
				"Complete the following text. Reply only with the completion."
					+ " You are not an assistant.");
			messages.add(systemMessage);
			JsonObject promptMessage = new JsonObject();
			promptMessage.addProperty("role", "user");
			promptMessage.addProperty("content", prompt);
			messages.add(promptMessage);
			params.add("messages", messages);
			
		}else
			params.addProperty("prompt", prompt);
		
		return params;
	}
	
	@Override
	protected WsonObject requestCompletions(JsonObject parameters)
		throws IOException, JsonException
	{
		// get the API URL
		URL url =
			isChatModel() ? new URL(modelSettings.openaiChatEndpoint.getValue())
				: new URL(modelSettings.openaiLegacyEndpoint.getValue());
		
		// set up the API request
		HttpURLConnection conn = (HttpURLConnection)url.openConnection();
		conn.setRequestMethod("POST");
		conn.setRequestProperty("Content-Type",
			"application/json; charset=UTF-8");
		String apiKey = System.getenv("WURST_OPENAI_KEY");
		if(apiKey != null && !apiKey.isBlank())
			conn.setRequestProperty("Authorization", "Bearer " + apiKey);
		
		// set the request body
		conn.setDoOutput(true);
		try(OutputStream os = conn.getOutputStream())
		{
			os.write(JsonUtils.GSON.toJson(parameters)
				.getBytes(StandardCharsets.UTF_8));
			os.flush();
		}
		
		// parse the response
		return JsonUtils.parseConnectionToObject(conn);
	}
	
	@Override
	protected String[] extractCompletions(WsonObject response)
		throws JsonException
	{
		ArrayList<String> completions = new ArrayList<>();
		
		// extract choices from response
		ArrayList<WsonObject> choices =
			response.getArray("choices").getAllObjects();
		
		// extract completions from choices
		if(isChatModel())
			for(WsonObject choice : choices)
			{
				WsonObject message = choice.getObject("message");
				String content = message.getString("content");
				completions.add(content);
			}
		else
			for(WsonObject choice : choices)
				completions.add(choice.getString("text"));
			
		// remove newlines
		for(int i = 0; i < completions.size(); i++)
			completions.set(i, completions.get(i).replace("\n", " "));
		
		return completions.toArray(new String[0]);
	}
	
	private boolean hasCustomModel()
	{
		return !modelSettings.customModel.getValue().isBlank();
	}
	
	private boolean isChatModel()
	{
		return hasCustomModel()
			? modelSettings.customModelType.getSelected().isChat()
			: modelSettings.openAiModel.getSelected().isChatModel();
	}
	
	private boolean usesModernParameters()
	{
		return hasCustomModel()
			? modelSettings.customModelType.getSelected().usesModernParameters()
			: modelSettings.openAiModel.getSelected().isReasoningModel();
	}
}
