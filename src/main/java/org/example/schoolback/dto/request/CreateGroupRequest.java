package org.example.schoolback.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.example.schoolback.exception.InvalidTeacherIdFormatException;

import java.io.IOException;

@Data
@NoArgsConstructor
public class CreateGroupRequest {
    @JsonProperty("group_name")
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
