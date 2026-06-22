package com.aikb.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateFileRequest {

    @NotBlank(message = "File name must not be blank")
    @Pattern(
        regexp = "^[a-zA-Z0-9_\\-]+(\\.txt)?$",
        message = "File name may only contain letters, numbers, '_' and '-' (optional .txt suffix)"
    )
    private String fileName;

    /**
     * Optional initial content for the file.
     */
    private String content;
}
