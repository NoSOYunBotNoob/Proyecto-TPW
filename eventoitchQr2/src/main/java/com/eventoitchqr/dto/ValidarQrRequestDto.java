package com.eventoitchqr.dto;
import jakarta.validation.constraints.*;
import lombok.Data;
@Data
public class ValidarQrRequestDto {
 @NotBlank @Pattern(regexp="[A-Za-z0-9_-]{43}") private String token;
 @NotNull @Positive private Long estudianteId;
}
