package com.tripmind.services;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BlogDraftPlaceholderTest {

    @Test
    void detectsUnfilledRecapPlaceholder() {
        assertThat(BlogService.hasUnfilledPlaceholder("Đến nơi lúc 15:00. [Cảm nhận của bạn về homestay].")).isTrue();
        assertThat(BlogService.hasUnfilledPlaceholder("[cảm nhận CỦA BẠN]")).isTrue();
    }

    @Test
    void allowsNormalBracketsAndFilledText() {
        assertThat(BlogService.hasUnfilledPlaceholder("Vé [50k] gửi xe, homestay rất ấm.")).isFalse();
        assertThat(BlogService.hasUnfilledPlaceholder("Bạn của bạn sẽ thích chỗ này")).isFalse();
        assertThat(BlogService.hasUnfilledPlaceholder(null)).isFalse();
    }
}
