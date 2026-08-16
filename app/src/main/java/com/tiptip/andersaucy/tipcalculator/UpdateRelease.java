package com.tiptip.andersaucy.tipcalculator;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Locale;

final class UpdateRelease {
    final int versionCode;
    final String tagName;
    final String releaseNotes;
    final String downloadUrl;
    final String assetName;
    final String digest;
    final long size;

    private UpdateRelease(int versionCode, String tagName, String releaseNotes,
                          String downloadUrl, String assetName, String digest, long size) {
        this.versionCode = versionCode;
        this.tagName = tagName;
        this.releaseNotes = releaseNotes;
        this.downloadUrl = downloadUrl;
        this.assetName = assetName;
        this.digest = digest;
        this.size = size;
    }

    static UpdateRelease fromJson(String json) throws JSONException {
        JSONObject release = new JSONObject(json);
        String tagName = release.getString("tag_name");
        int versionCode = parseVersionCode(tagName);
        JSONArray assets = release.getJSONArray("assets");

        for (int index = 0; index < assets.length(); index++) {
            JSONObject asset = assets.getJSONObject(index);
            String name = asset.optString("name");
            String url = asset.optString("browser_download_url");
            if (name.toLowerCase(Locale.US).endsWith(".apk") && isTrustedDownloadUrl(url)) {
                return new UpdateRelease(
                        versionCode,
                        tagName,
                        release.optString("body"),
                        url,
                        name,
                        asset.optString("digest"),
                        asset.optLong("size", -1));
            }
        }
        throw new JSONException("The latest release does not contain an APK asset");
    }

    static int parseVersionCode(String tagName) throws JSONException {
        if (tagName == null || !tagName.matches("v[1-9][0-9]*")) {
            throw new JSONException("Release tags must use the version-code format v8, v9, …");
        }
        try {
            return Integer.parseInt(tagName.substring(1));
        } catch (NumberFormatException exception) {
            throw new JSONException("Release version code is too large");
        }
    }

    static boolean isTrustedDownloadUrl(String url) {
        return url != null && url.startsWith("https://github.com/andersaucy/TipCalcApp/releases/download/");
    }
}
