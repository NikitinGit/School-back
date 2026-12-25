package org.example.schoolback.controller;

import org.example.schoolback.config.SecurityConfig;
import org.example.schoolback.service.GroupService;
import org.example.schoolback.service.TaskService;
import org.example.schoolback.util.assembler.impl.GroupAssembler;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GroupController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "ADMIN")
@MockBean({TaskService.class, GroupAssembler.class})
class GroupControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private GroupService groupService;

    @ParameterizedTest(name = "{0} {1} отклоняет дробный teacher_id")
    @CsvSource({
            "POST, /api/groups",
            "PUT, /api/groups/55"
    })
    void rejectsFractionalTeacherId(String method, String path) throws Exception {
        mockMvc.perform(request(HttpMethod.valueOf(method), path)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"group_name": "Группа", "teacher_id": 3.7}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value("Идентификатор преподавателя должен быть целым числом"));

        verifyNoInteractions(groupService);
    }
}
