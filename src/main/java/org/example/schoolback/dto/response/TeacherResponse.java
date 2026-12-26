package org.example.schoolback.dto.response;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.example.schoolback.dto.PersonName;

@Schema(allOf = PersonName.class)
@Data
@NoArgsConstructor
public class TeacherResponse {
    private Long id;
    @JsonUnwrapped
    private PersonName name;
    private String login;
    @Schema(description = "Маскированная электронная почта", example = "det***@gmail.com", nullable = true)
    private String email;
}
