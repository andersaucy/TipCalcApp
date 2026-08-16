package com.tiptip.andersaucy.tipcalculator;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class UpdateReleaseTest {
    @Test
    public void parsesVersionCodeTag() throws Exception {
        assertEquals(8, UpdateRelease.parseVersionCode("v8"));
        assertEquals(123, UpdateRelease.parseVersionCode("v123"));
    }

    @Test
    public void acceptsOnlyThisRepositoriesHttpsReleaseAssets() {
        assertTrue(UpdateRelease.isTrustedDownloadUrl(
                "https://github.com/andersaucy/TipCalcApp/releases/download/v8/TipCalcApp-v8.apk"));
        assertFalse(UpdateRelease.isTrustedDownloadUrl(
                "http://github.com/andersaucy/TipCalcApp/releases/download/v8/app.apk"));
        assertFalse(UpdateRelease.isTrustedDownloadUrl(
                "https://example.com/TipCalcApp-v8.apk"));
    }
}
