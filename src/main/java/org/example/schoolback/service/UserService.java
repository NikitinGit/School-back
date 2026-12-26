package org.example.schoolback.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import org.apache.commons.lang3.StringUtils;
import org.example.schoolback.dto.UserDTO;
import org.example.schoolback.entity.Role;
import org.example.schoolback.entity.User;
import org.example.schoolback.exception.ResourceNotFoundException;
import org.example.schoolback.repository.RankRepository;
import org.example.schoolback.repository.UserRepository;
import org.example.schoolback.util.Updater;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.convert.converter.Converter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.Optional;

@Service
@Transactional
public class UserService {
    private static final int COINS_PER_EXP = 10;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EnrollmentHistoryService enrollmentHistoryService;

    @Autowired
    private RankRepository rankRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional(readOnly = true)
    public Optional<User> getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null && authentication.isAuthenticated()) {
            return userRepository.findByLogin(authentication.getName());
        }
        return Optional.empty();
    }

    @Transactional(readOnly = true)
    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public User requireTeacher(Long teacherId) {
        return userRepository.findByIdAndRole(teacherId, Role.TEACHER)
                .orElseThrow(() -> new ResourceNotFoundException("Преподаватель с идентификатором " + teacherId + " не найден"));
    }

    private User getUserForUpdate(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь с идентификатором " + id + " не найден"));
        // Профиль мог быть загружен до блокировки, например при получении текущего пользователя.
        entityManager.refresh(user, LockModeType.PESSIMISTIC_WRITE);
        return user;
    }

    private User getStudentForUpdate(Long studentId) {
        User student = userRepository.findForUpdateByIdAndRole(studentId, Role.STUDENT)
                .orElseThrow(() -> new ResourceNotFoundException("Ученик с идентификатором " + studentId + " не найден"));
        // Если ученик уже загружен в этой транзакции, перечитываем баланс под блокировкой.
        entityManager.refresh(student);
        return student;
    }

    public User createUser(UserDTO userDTO, Converter<UserDTO, User> converter) {
        final User newUser = Optional.ofNullable(converter.convert(userDTO))
                .orElseThrow(() -> new IllegalArgumentException(
                        "Не удалось создать пользователя: некорректные данные"
                ));

        validateCreate(newUser);

        return userRepository.save(newUser);
    }

    public Page<User> getByRole(Role role, Pageable pageable) {
        return userRepository.findByRole(role, pageable);
    }

    public User updateUser(Long userId, UserDTO userDTO, Updater<User, UserDTO> updater) {
        final User user = getUserForUpdate(userId);
        validateUpdate(user, userDTO);
        updater.update(user, userDTO);
        return user;
    }

    public void addCoins(Long studentId, Long amount, String description) {
        if (amount == null || amount <= 0) {
            throw new IllegalArgumentException("Количество коинов должно быть больше нуля");
        }
        final User teacher = getCurrentUser()
                .orElseThrow(() -> new IllegalArgumentException("Текущий преподаватель не найден"));
        grantReward(studentId, amount, 0L, teacher, description);
    }

    public void deleteUser(Long userId) {
        Optional<User> user = userRepository.findById(userId);
        if (user.isEmpty()) {
            throw new IllegalArgumentException(String.format("Пользователь с идентификатором %d не найден", userId));
        }
        userRepository.delete(user.get());
    }

    public void grantReward(Long studentId, long coins, long bonusExp, User author, String description) {
        if (coins < 0 || bonusExp < 0) {
            throw new IllegalArgumentException("Награда не может быть отрицательной");
        }

        final User student = getStudentForUpdate(studentId);
        final int remainingCoins = student.getCoinExpRemainder() + (int) (coins % COINS_PER_EXP);
        final long convertedExp = coins / COINS_PER_EXP + remainingCoins / COINS_PER_EXP;
        final long earnedExp;
        try {
            earnedExp = Math.addExact(bonusExp, convertedExp);
            student.setCoins(Math.addExact(student.getCoins(), coins));
            student.setExperience(Math.addExact(student.getExperience(), earnedExp));
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException("После начисления награды баланс превысит допустимый максимум", ex);
        }
        student.setCoinExpRemainder(remainingCoins % COINS_PER_EXP);
        if (earnedExp > 0) {
            int level = rankRepository.levelForExperience(student.getExperience());
            student.setRankLevel(Math.max(student.getRankLevel(), level));
        }
        enrollmentHistoryService.saveEnrollmentHistory(author, student, coins, earnedExp, description);
    }

    User changeCoinsForOrder(Long customerId, long delta) {
        User customer = getUserForUpdate(customerId);
        long balance = Math.addExact(customer.getCoins(), delta);
        if (balance < 0) {
            throw new IllegalStateException("Недостаточно коинов для покупки подарка");
        }
        customer.setCoins(balance);
        return customer;
    }

    /**
     * Поля проверяются аннотациями на объекте запроса, здесь остаётся только то,
     * для чего нужен поход в базу: не занят ли логин и не занята ли почта.
     */
    private void validateCreate(User user) {
        if (userRepository.findByLogin(user.getLogin()).isPresent()) {
            throw new IllegalArgumentException(String.format("Логин «%s» уже занят", user.getLogin()));
        }
        //почта необязательна: проверяем занятость только если она указана,
        //иначе второй пользователь без почты совпал бы с первым таким же
        if (!StringUtils.isBlank(user.getEmail()) && userRepository.findByEmail(user.getEmail()).isPresent()) {
            throw new IllegalArgumentException(String.format("Адрес электронной почты «%s» уже используется", user.getEmail()));
        }
    }

    private void validateUpdate(User existUser, UserDTO updatedUser) {
        //если в рамках обновления был изменён логин, то мы проверяем, есть ли в бд уже пользователь с таким логином
        if (!existUser.getLogin().equals(updatedUser.getLogin()) && userRepository.findByLogin(updatedUser.getLogin()).isPresent()) {
            throw new IllegalArgumentException(String.format("Логин «%s» уже занят", updatedUser.getLogin()));
        }
        //если в рамках обновления была изменена почта, то мы проверяем, есть ли в бд уже пользователь с такой почтой
        //Objects.equals, а не equals: у существующего пользователя почты может не быть
        if (!StringUtils.isBlank(updatedUser.getEmail())
                && !Objects.equals(existUser.getEmail(), updatedUser.getEmail())
                && userRepository.findByEmail(updatedUser.getEmail()).isPresent()) {
            throw new IllegalArgumentException(String.format("Адрес электронной почты «%s» уже используется", updatedUser.getEmail()));
        }
    }


}
