package org.example.schoolback.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import jakarta.validation.groups.Default;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.example.schoolback.entity.Role;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserDTO {

    public interface Update {}

    @NotBlank(message = "Логин не может быть пустым")
    @Pattern(regexp = "^[a-zA-Z0-9]+$",
            message = "Логин может состоять только из латинских букв и цифр")
    @JsonProperty("login")
    private String login;

    @NotBlank(message = "Пароль не может быть пустым")
    @Size(min = 8, groups = {Default.class, Update.class}, message = "Пароль должен быть не короче восьми символов")
    @JsonProperty(value = "password", access = JsonProperty.Access.WRITE_ONLY)
    @JsonSetter(nulls = Nulls.FAIL)
    private String password;

    @NotNull(message = "Роль обязательна")
    @JsonProperty("role")
    private Role role;

    @NotBlank(message = "Имя не может быть пустым")
    @JsonProperty("first_name")
    private String firstName;

    @NotBlank(message = "Фамилия не может быть пустой")
    @JsonProperty("last_name")
    private String secondName;

    @JsonProperty("middle_name")
    private String patronymicName;

    @NotBlank(message = "Электронная почта обязательна")
    @Email(message = "Неверный вид почтового адреса")
    @JsonProperty("email")
    private String email;

    @NotNull(message = "Дата рождения обязательна")
    @PastOrPresent(message = "Дата рождения не может быть в будущем")
    @JsonProperty("date_of_birth")
    private LocalDate birthDate;

}
