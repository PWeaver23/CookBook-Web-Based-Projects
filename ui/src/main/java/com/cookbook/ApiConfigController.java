package com.cookbook;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// Serves /config.js, which tells the pages where the API is.
//
// The pages are plain files, so they can't read environment variables themselves. Every page loads
// config.js first, and this writes the API address into it from the cookbook.api-base-url setting:
//   on your computer -> http://localhost:8080 (the default)
//   in the cloud     -> whatever API_BASE_URL is set to, e.g. https://cookbook-api.<random>.azurecontainerapps.io
@RestController
public class ApiConfigController {

    private final String apiBaseUrl;

    public ApiConfigController(@Value("${cookbook.api-base-url}") String apiBaseUrl) {
        // "https://x.com/" and "https://x.com" should both work, so drop a trailing slash.
        this.apiBaseUrl = apiBaseUrl.trim().replaceAll("/+$", "");
    }

    @GetMapping(value = "/config.js", produces = "application/javascript")
    public ResponseEntity<String> configJs() {
        String js = "// Made by ApiConfigController from the API_BASE_URL setting.\n"
            + "window.COOKBOOK_API_BASE = \"" + escapeForJsString(apiBaseUrl) + "\";\n";
        return ResponseEntity.ok()
            .contentType(MediaType.valueOf("application/javascript"))
            .cacheControl(CacheControl.noCache())   // a changed setting shows up on the next page load
            .body(js);
    }

    // Keeps the value safely inside the JavaScript "..." string, whatever the setting contains.
    static String escapeForJsString(String text) {
        return text.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("<", "\\u003c")
            .replace("\n", "\\n")
            .replace("\r", "\\r");
    }
}
