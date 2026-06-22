package com.aikb.dto;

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
public class QuestionRequest {

    @NotBlank(message = "Question must not be blank")
    @Size(max = 2000, message = "Question is too long (max 2000 chars)")
    private String question;

    /**
     * Optional: restrict the answer to a single knowledge file.
     * When null/blank, all files are searched.
     */
    private String fileName;
}
