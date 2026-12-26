package org.example.schoolback.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.example.schoolback.dto.PersonName;

import java.time.LocalDate;

@Schema(allOf = PersonName.class)
@Data
@NoArgsConstructor
public class StudentResponse {
    private Long id;
    @JsonUnwrapped
    private PersonName name;
    private String login;
    @Schema(description = "Маскированная электронная почта", example = "det***@gmail.com", nullable = true)
    private String email;
    @JsonProperty("date_of_birth")
    private LocalDate birthDate;
    private String coins;
}
