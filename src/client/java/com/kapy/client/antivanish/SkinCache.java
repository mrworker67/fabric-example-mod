package com.kapy.client.antivanish;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kapy.Kapy;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import com.mojang.blaze3d.platform.NativeImage;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CompletionException;

/**
 * Resolves a player name to a 64x64 skin texture. Players who are still in the
 * client's player-info map (including unlisted/vanish entries) resolve locally;
 * everyone else is looked up through Mojang's public profile API.
 */
public final class SkinCache {
	private static final Map<String, Identifier> CACHE = new ConcurrentHashMap<>();
	private static final Set<String> PENDING = ConcurrentHashMap.newKeySet();
	private static final Map<String, Long> FAILED_AT = new ConcurrentHashMap<>();
	private static final long RETRY_AFTER_MS = 60_000L;

	private static HttpClient client;

	private SkinCache() {
	}

	public static Identifier get(String rawName) {
		String name = clean(rawName);
		if (name.isEmpty()) {
			return null;
		}

		String key = name.toLowerCase(Locale.ROOT);
		Identifier cached = CACHE.get(key);
		if (cached != null) {
			return cached;
		}

		Identifier local = localSkin(name);
		if (local != null) {
			CACHE.put(key, local);
			return local;
		}

		Long failedAt = FAILED_AT.get(key);
		if (failedAt != null && System.currentTimeMillis() - failedAt < RETRY_AFTER_MS) {
			return null;
		}

		if (PENDING.add(key)) {
			// A synchronous failure here used to leave the name pending forever and
			// could take the render thread down with it; fail soft instead.
			try {
				fetch(name, key);
			} catch (RuntimeException exception) {
				FAILED_AT.put(key, System.currentTimeMillis());
				PENDING.remove(key);
			}
		}
		return null;
	}

	public static Identifier fallback() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null || minecraft.player.getSkin() == null) {
			return null;
		}
		return minecraft.player.getSkin().body().texturePath();
	}

	private static Identifier localSkin(String name) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.getConnection() == null) {
			return null;
		}

		PlayerInfo info = minecraft.getConnection().getPlayerInfoIgnoreCase(name);
		if (info == null || info.getSkin() == null) {
			return null;
		}
		return info.getSkin().body().texturePath();
	}

	private static void fetch(String name, String key) {
		HttpClient http = httpClient();
		String encoded = URLEncoder.encode(name, StandardCharsets.UTF_8);

		http.sendAsync(request("https://api.mojang.com/users/profiles/minecraft/" + encoded), HttpResponse.BodyHandlers.ofString())
				.thenCompose(profileResponse -> {
					if (profileResponse.statusCode() != 200) {
						throw new CompletionException(new IOException("Profile lookup returned " + profileResponse.statusCode()));
					}
					JsonObject profile = JsonParser.parseString(profileResponse.body()).getAsJsonObject();
					String id = profile.get("id").getAsString();
					return http.sendAsync(
							request("https://sessionserver.mojang.com/session/minecraft/profile/" + id),
							HttpResponse.BodyHandlers.ofString());
				})
				.thenCompose(sessionResponse -> {
					if (sessionResponse.statusCode() != 200) {
						throw new CompletionException(new IOException("Session lookup returned " + sessionResponse.statusCode()));
					}
					String url = skinUrl(sessionResponse.body());
					if (url == null) {
						throw new CompletionException(new IOException("Profile has no skin"));
					}
					return http.sendAsync(request(url), HttpResponse.BodyHandlers.ofByteArray());
				})
				.thenAccept(imageResponse -> {
					if (imageResponse.statusCode() != 200) {
						throw new CompletionException(new IOException("Skin download returned " + imageResponse.statusCode()));
					}
					Minecraft.getInstance().execute(() -> register(key, imageResponse.body()));
				})
				.exceptionally(error -> {
					FAILED_AT.put(key, System.currentTimeMillis());
					PENDING.remove(key);
					return null;
				});
	}

	private static void register(String key, byte[] bytes) {
		try {
			NativeImage image = NativeImage.read(bytes);
			Identifier id = Kapy.id("skins/" + key.replaceAll("[^a-z0-9_]", "_"));
			DynamicTexture texture = new DynamicTexture(() -> "kapy skin " + key, image);
			texture.upload();
			Minecraft.getInstance().getTextureManager().register(id, texture);
			CACHE.put(key, id);
		} catch (IOException | RuntimeException exception) {
			FAILED_AT.put(key, System.currentTimeMillis());
		} finally {
			PENDING.remove(key);
		}
	}

	private static String skinUrl(String body) {
		JsonObject session = JsonParser.parseString(body).getAsJsonObject();
		JsonArray properties = session.getAsJsonArray("properties");
		if (properties == null) {
			return null;
		}

		for (JsonElement element : properties) {
			JsonObject property = element.getAsJsonObject();
			if (!property.has("name") || !"textures".equals(property.get("name").getAsString())) {
				continue;
			}

			String decoded = new String(Base64.getDecoder().decode(property.get("value").getAsString()), StandardCharsets.UTF_8);
			JsonObject textures = JsonParser.parseString(decoded).getAsJsonObject().getAsJsonObject("textures");
			if (textures == null || !textures.has("SKIN")) {
				continue;
			}
			return textures.getAsJsonObject("SKIN").get("url").getAsString();
		}
		return null;
	}

	private static HttpRequest request(String url) {
		return HttpRequest.newBuilder(URI.create(url))
				.timeout(Duration.ofSeconds(8))
				.header("User-Agent", "KapyClient/" + Kapy.version())
				.GET()
				.build();
	}

	private static HttpClient httpClient() {
		if (client == null) {
			client = HttpClient.newBuilder()
					.connectTimeout(Duration.ofSeconds(5))
					.followRedirects(HttpClient.Redirect.NORMAL)
					.build();
		}
		return client;
	}

	private static String clean(String name) {
		if (name == null) {
			return "";
		}
		String trimmed = name.trim();
		StringBuilder result = new StringBuilder(Math.min(16, trimmed.length()));
		for (int i = 0; i < trimmed.length() && result.length() < 16; i++) {
			char character = trimmed.charAt(i);
			if ((character >= 'a' && character <= 'z')
					|| (character >= 'A' && character <= 'Z')
					|| (character >= '0' && character <= '9')
					|| character == '_') {
				result.append(character);
			}
		}
		return result.toString();
	}
}
