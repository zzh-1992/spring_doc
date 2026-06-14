package com.example.springdoc.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WebPageFetcherTest {

    @Test
    void detectsWafChallengePage() {
        String challenge = """
                <html><head><script>$_ts=window['$_ts'];</script></head><body></body></html>
                """;
        assertTrue(WebPageFetcher.isWafChallengePage(challenge));
    }

    @Test
    void acceptsNormalHtml() {
        String html = """
                <html><head><title>政策文件</title></head>
                <body><div class="TRS_Editor"><p>正文内容超过普通页面识别阈值。</p></div></body></html>
                """;
        assertFalse(WebPageFetcher.isWafChallengePage(html));
    }

    @Test
    void buildsSiteReferer() {
        assertEquals(
                "https://www.nhc.gov.cn/",
                WebPageFetcher.refererFor(
                        "https://www.nhc.gov.cn/fzs/c100048/201909/cb43418df9f34278ab43c781c7c68eb2.shtml"
                )
        );
    }

    @Test
    void mapsHttp412ToBlockedSiteMessage() {
        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> WebPageFetcher.fetch(
                        "https://www.nhc.gov.cn/fzs/c100048/201909/cb43418df9f34278ab43c781c7c68eb2.shtml"
                )
        );

        assertTrue(
                error.getMessage().contains("412") || error.getMessage().contains("anti-bot"),
                error.getMessage()
        );
    }
}
