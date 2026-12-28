package org.example.schoolback.util.assembler.impl;

import org.example.schoolback.dto.PersonName;
import org.example.schoolback.dto.UserDTO;
import org.example.schoolback.dto.response.StudentResponse;
import org.example.schoolback.dto.response.TeacherResponse;
import org.example.schoolback.dto.response.UserResponse;
import org.example.schoolback.entity.Role;
import org.example.schoolback.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;

@Component
public class UserResourceAssembler {
    private static final int VISIBLE_EMAIL_PREFIX_LENGTH = 3;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public UserResponse toModel(User user) {
        UserResponse resource = new UserResponse();
        resource.setId(user.getId());
        resource.setLogin(user.getLogin());
        resource.setRole(user.getRole());
        resource.setName(PersonName.from(user));
        resource.setEmail(user.getEmail());
        resource.setBirthDate(user.getBirthDate());
        if (user.getRole() == Role.STUDENT) {
            resource.setCoins(user.getCoins());
        }
        resource.setExperience(user.getExperience());
        resource.setRankLevel(user.getRankLevel());
        return resource;
    }

    public StudentResponse toStudentResponse(User student) {
        StudentResponse response = new StudentResponse();
        response.setId(student.getId());
        response.setName(PersonName.from(student));
        response.setLogin(student.getLogin());
        response.setEmail(maskEmail(student.getEmail()));
        response.setBirthDate(student.getBirthDate());
        response.setCoins(String.valueOf(student.getCoins()));
        return response;
    }

    public TeacherResponse toTeacherResponse(User teacher) {
        TeacherResponse response = new TeacherResponse();
        response.setId(teacher.getId());
        response.setName(PersonName.from(teacher));
        response.setLogin(teacher.getLogin());
        response.setEmail(maskEmail(teacher.getEmail()));
        return response;
    }

    private static String maskEmail(String email) {
        if (email == null) {
            return null;
        }
        int domainStart = email.lastIndexOf('@');
        if (domainStart <= 0 || domainStart == email.length() - 1) {
            return null;
        }
        int visibleLength = Math.min(VISIBLE_EMAIL_PREFIX_LENGTH, email.codePointCount(0, domainStart));
        int prefixEnd = email.offsetByCodePoints(0, visibleLength);
        return email.substring(0, prefixEnd) + "***" + email.substring(domainStart);
    }

    public User createEntity(UserDTO resource) {
        User user = new User();
        updateEntity(user, resource);
        return user;
    }

    public void updateEntity(User existEntity, UserDTO resource) {
        existEntity.setLogin(resource.getLogin());
        if (resource.getPassword() != null) {
            existEntity.setPassword(passwordEncoder.encode(resource.getPassword()));
        }
        existEntity.setRole(resource.getRole());
        existEntity.setEmail(resource.getEmail());
        existEntity.setFirstName(resource.getFirstName());
        existEntity.setSecondName(resource.getSecondName());
        existEntity.setPatronymicName(resource.getPatronymicName());
        existEntity.setBirthDate(resource.getBirthDate());
    }

    public List<UserResponse> toModels(Collection<User> users) {
        return users.stream().map(this::toModel).toList();
    }
}
