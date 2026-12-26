package org.example.schoolback.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import org.example.schoolback.entity.User;

@Schema(nullable = true)
public record PersonName(
        @JsonProperty(value = "first_name", required = true) String firstName,
        @JsonProperty(value = "last_name", required = true) String lastName,
        @JsonProperty(value = "middle_name", required = true) @Schema(nullable = true) String middleName
) {
    public static PersonName from(User user) {
        if (user == null) {
            return null;
        }
        return new PersonName(user.getFirstName(), user.getSecondName(), user.getPatronymicName());
    }
}
