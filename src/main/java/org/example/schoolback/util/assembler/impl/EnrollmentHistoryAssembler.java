package org.example.schoolback.util.assembler.impl;

import org.example.schoolback.dto.EnrollmentHistoryDTO;
import org.example.schoolback.dto.PersonName;
import org.example.schoolback.entity.EnrollmentHistory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class EnrollmentHistoryAssembler {

    public EnrollmentHistoryDTO toDto(EnrollmentHistory enrollmentHistory) {
        EnrollmentHistoryDTO dto = new EnrollmentHistoryDTO();
        dto.setId(enrollmentHistory.getId());
        dto.setTeacher(PersonName.from(enrollmentHistory.getTeacher()));
        dto.setStudent(PersonName.from(enrollmentHistory.getUser()));
        dto.setEnrolledCoins(enrollmentHistory.getEnrolledCoins());
        dto.setEnrolledExp(enrollmentHistory.getEnrolledExp());
        dto.setDate(enrollmentHistory.getEnrollmentDate());
        return dto;
    }

    public List<EnrollmentHistoryDTO> toDtoList(List<EnrollmentHistory> enrollmentHistories) {
        return enrollmentHistories.stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }
}
