package com.jobquench.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class AiDtos {
    private AiDtos() { }

    public record AiMessage(@NotBlank @Pattern(regexp = "user|assistant", message = "role must be user or assistant") String role,
                            @NotBlank @Size(max = 4000) String content) { }

    public record ChatRequest(@NotEmpty @Size(max = 20) List<@Valid AiMessage> messages) { }

    public record ChatResponse(String reply) { }

    public record AiStatus(boolean enabled, String model, List<String> suggestions) { }
}
