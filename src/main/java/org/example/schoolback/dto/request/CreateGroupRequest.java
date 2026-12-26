package org.example.schoolback.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.example.schoolback.exception.InvalidTeacherIdFormatException;

import java.io.IOException;

@Data
@NoArgsConstructor
public class CreateGroupRequest {
    private static final String GROUP_NAME_REQUIRED = "Название группы не может быть пустым";
    // Название должно содержать хотя бы один символ помимо разделителей Unicode и управляющих символов.
    private static final String GROUP_NAME_WITH_TEXT = ".*[^\\p{Z}\\p{Cc}].*";

    @JsonProperty("group_name")
    @NotNull(message = GROUP_NAME_REQUIRED)
    @Pattern(regexp = GROUP_NAME_WITH_TEXT, flags = Pattern.Flag.DOTALL, message = GROUP_NAME_REQUIRED)
    private String groupName;

    @JsonProperty("teacher_id")
    @NotNull(message = "Укажите идентификатор преподавателя")
    @Positive(message = "Идентификатор преподавателя должен быть положительным")
    @JsonDeserialize(using = TeacherIdDeserializer.class)
    private Long teacherId;

    // чтобы `3.7` сразу выкидывал 400
    static final class TeacherIdDeserializer extends JsonDeserializer<Long> {
        @Override
        public Long deserialize(JsonParser parser, DeserializationContext context) throws IOException {
            JsonNode value = context.readTree(parser);
            if (!value.isIntegralNumber() || !value.canConvertToLong()) {
                throw new InvalidTeacherIdFormatException(parser);
            }
            return value.longValue();
        }
    }
}
