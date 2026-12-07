package com.cookbook;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests for /config.js, which tells the pages where the API is (from the API_BASE_URL setting).
 */
class ApiConfigControllerTest {

    // No API_BASE_URL set: running on your computer.
    @Nested
    @WebMvcTest(ApiConfigController.class)
    class OnYourComputer {

        @Autowired
        MockMvc mvc;

        @Test
        void pointsAtTheLocalApi() throws Exception {
            mvc.perform(get("/config.js"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("application/javascript")))
                .andExpect(header().string("Cache-Control", containsString("no-cache")))
                .andExpect(content().string(containsString(
                    "window.COOKBOOK_API_BASE = \"http://localhost:8080\";")));
        }
    }

    // API_BASE_URL set to the cloud API's address (with a trailing slash someone might type).
    @Nested
    @WebMvcTest(controllers = ApiConfigController.class,
                properties = "cookbook.api-base-url=https://cookbook-api.example.com/")
    class InTheCloud {

        @Autowired
        MockMvc mvc;

        @Test
        void pointsAtTheConfiguredApiWithoutTheTrailingSlash() throws Exception {
            mvc.perform(get("/config.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                    "window.COOKBOOK_API_BASE = \"https://cookbook-api.example.com\";")));
        }
    }

    @Test
    void oddCharactersCannotBreakOutOfTheJavaScriptString() {
        assertThat(ApiConfigController.escapeForJsString("a\"b\\c</script>\nd"))
            .isEqualTo("a\\\"b\\\\c\\u003c/script>\\nd");
    }
}
