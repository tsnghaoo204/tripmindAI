package com.tripmind.domains.requests;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** Danh sách mẹo trích từ một bài viết, lưu trong một lần. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class KnowledgeBatchRequest {

    @NotEmpty(message = "Cần ít nhất một mẹo để lưu")
    @Size(max = 20, message = "Mỗi lần lưu tối đa 20 mẹo")
    private List<@NotNull @Valid KnowledgeRequest> items;
}
