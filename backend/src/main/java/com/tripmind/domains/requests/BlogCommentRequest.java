package com.tripmind.domains.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlogCommentRequest {

    @NotBlank(message = "Nội dung bình luận không được để trống")
    @Size(max = 2000, message = "Bình luận tối đa 2000 ký tự")
    private String content;

    /** Bình luận được trả lời (tùy chọn). Trả lời vào một câu trả lời sẽ gắn về bình luận gốc của nó. */
    @Size(max = 20, message = "Mã bình luận không hợp lệ")
    private String parentId;
}
