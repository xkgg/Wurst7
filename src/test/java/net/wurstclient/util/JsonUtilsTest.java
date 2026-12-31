/*
 * Copyright (c) 2014-2026 Wurst-Imperium and contributors.
 *
 * This source code is subject to the terms of the GNU General Public
 * License, version 3. If a copy of the GPL was not distributed with this
 * file, You can obtain one at: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.wurstclient.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayInputStream;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import net.wurstclient.util.json.JsonUtils;

class JsonUtilsTest
{
	@Test
	void parsesUtf8JsonResponses() throws Exception
	{
		byte[] json =
			"{\"content\":\"有人一起生存吗？\"}".getBytes(StandardCharsets.UTF_8);
		URLConnection connection =
			new URLConnection(new URL("http://localhost/utf8-test"))
			{
				@Override
				public void connect()
				{}
				
				@Override
				public ByteArrayInputStream getInputStream()
				{
					return new ByteArrayInputStream(json);
				}
			};
		
		assertEquals("有人一起生存吗？",
			JsonUtils.parseConnectionToObject(connection).getString("content"));
	}
}
