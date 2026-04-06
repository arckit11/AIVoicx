package com.vnova.ai.llm.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SecretRedactionUtilTest {

    @Test
    void redactErrorMessage_masksBearerApiKeyAndPassword() {
        String raw = "Authorization=Bearer abc.def.ghi api_key=123456789 password=myPass";

        String redacted = SecretRedactionUtil.redactErrorMessage(raw);

        assertThat(redacted).doesNotContain("abc.def.ghi");
        assertThat(redacted).doesNotContain("123456789");
        assertThat(redacted).doesNotContain("myPass");
        assertThat(redacted).contains("[REDACTED]");
    }
}
