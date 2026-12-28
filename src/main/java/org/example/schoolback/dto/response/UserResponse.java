package org.example.schoolback.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.example.schoolback.dto.PersonName;
import org.example.schoolback.entity.Role;

import java.time.LocalDate;

/** Данные пользователя, возвращаемые клиенту. */
@Schema(allOf = PersonName.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {
    @JsonProperty("id")
    private Long id;
    @JsonProperty("login")
    private String login;
    @JsonProperty("role")
    private Role role;
    @JsonUnwrapped
    private PersonName name;
    @JsonProperty("email")
    private String email;
    @JsonProperty("date_of_birth")
    private LocalDate birthDate;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Баланс коинов. Поле возвращается только для роли STUDENT.")
    @JsonProperty("coins")
    private Long coins;
    @JsonProperty("exp")
    private Long experience;
    @JsonProperty("rank_level")
    private Integer rankLevel;
}
