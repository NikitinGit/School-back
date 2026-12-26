package org.example.schoolback.service;

import org.apache.commons.lang3.StringUtils;
import org.example.schoolback.dto.StudentTaskDTO;
import org.example.schoolback.dto.TaskAnswerDTO;
import org.example.schoolback.dto.TaskDTO;
import org.example.schoolback.dto.request.CreateTaskRequest;
import org.example.schoolback.dto.request.ReviewAnswerRequest;
import org.example.schoolback.dto.request.SubmitAnswerRequest;
import org.example.schoolback.dto.request.TaskFilter;
import org.example.schoolback.dto.request.TaskUpdateRequest;
import org.example.schoolback.entity.AnswerStatus;
import org.example.schoolback.entity.Group;
import org.example.schoolback.entity.Role;
import org.example.schoolback.entity.Task;
import org.example.schoolback.entity.TaskAnswer;
import org.example.schoolback.entity.User;
import org.example.schoolback.exception.RequestValidationException;
import org.example.schoolback.exception.ResourceNotFoundException;
import org.example.schoolback.repository.GroupRepository;
import org.example.schoolback.repository.TaskAnswerRepository;
import org.example.schoolback.repository.TaskRepository;
import org.example.schoolback.util.assembler.impl.TaskAnswerAssembler;
import org.example.schoolback.util.assembler.impl.TaskAssembler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
//именно из Spring Security, а не одноимённый класс из java.nio.file
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Задачи, выдаваемые преподавателем группам, и сдача ответов учениками.
 *
 * <p>В отличие от служб, написанных раньше, здесь наружу отдаются уже готовые
 * объекты передачи данных, а не сущности. Причина: для списка задач ученика
 * и для ленты надо одним запросом подтянуть сведения о его последних сдачах,
 * а это знание о выборках из базы — место ему в службе, а не в обработчике запросов.
 */
@Service
@Transactional
public class TaskService {
    private static final int MAX_TITLE_AND_REWARD_NOTE_LENGTH = 255;

    @Autowired
    private TaskRepository taskRepository;
    @Autowired
    private TaskAnswerRepository taskAnswerRepository;
    @Autowired
    private GroupRepository groupRepository;
    @Autowired
    private UserService userService;
    @Autowired
    private NotificationService notificationService;
    @Autowired
    private TaskAssembler taskAssembler;
    @Autowired
    private TaskAnswerAssembler taskAnswerAssembler;

    /**
     * Задачи для преподавателя: администратор видит все, преподаватель — только свои.
     */
    @Transactional(readOnly = true)
    public Page<TaskDTO> getTasks(Pageable pageable) {
        final User current = currentUser();
        final Page<Task> tasks = current.getRole().equals(Role.ADMIN)
                ? taskRepository.findAll(pageable)
                : taskRepository.findByTeacherId(current.getId(), pageable);

        return tasks.map(taskAssembler::toDto);
    }

    /**
     * Задачи текущего ученика по всем его группам вместе с состоянием его последней сдачи.
     */
    @Transactional(readOnly = true)
    public Page<StudentTaskDTO> getMyTasks(TaskFilter filter, Pageable pageable) {
        final User student = currentUser();
        final LocalDate today = LocalDate.now();

        final Page<Task> tasks = switch (filter == null ? TaskFilter.ALL : filter) {
            case ACTIVE -> taskRepository.findActiveByStudentId(student.getId(), today, pageable);
            case OVERDUE -> taskRepository.findOverdueByStudentId(student.getId(), today, pageable);
            case ALL -> taskRepository.findAllByStudentId(student.getId(), pageable);
        };

        return withMyAnswers(tasks, student);
    }

    /** Одна задача глазами преподавателя или администратора. */
    @Transactional(readOnly = true)
    public TaskDTO getTaskForTeacher(Long taskId) {
        final Task task = requireTask(taskId);
        requireTaskManager(task, currentUser());

        return taskAssembler.toDto(task);
    }

    /** Одна задача глазами ученика: вместе с его последней сдачей. */
    @Transactional(readOnly = true)
    public StudentTaskDTO getMyTask(Long taskId) {
        final User student = currentUser();
        final Task task = requireTask(taskId);
        requireVisibleToStudent(taskId, student);

        final TaskAnswer lastAnswer = taskAnswerRepository
                .findFirstByTaskIdAndStudentIdOrderByAttemptDesc(taskId, student.getId())
                .orElse(null);

        return taskAssembler.toStudentDto(task, lastAnswer);
    }

    /**
     * Задачи одной группы. Доступны администратору, преподавателю этой группы
     * и её ученикам — чтобы по номеру группы нельзя было посмотреть чужие задачи.
     */
    @Transactional(readOnly = true)
    public Page<TaskDTO> getGroupTasks(Long groupId, TaskFilter filter, Pageable pageable) {
        final Group group = requireGroup(groupId);
        requireGroupAccess(group, currentUser());

        final LocalDate today = LocalDate.now();
        final Page<Task> tasks = switch (filter == null ? TaskFilter.ALL : filter) {
            case ACTIVE -> taskRepository.findByGroupsIdAndDateToGreaterThanEqual(groupId, today, pageable);
            case OVERDUE -> taskRepository.findByGroupsIdAndDateToLessThan(groupId, today, pageable);
            case ALL -> taskRepository.findByGroupsId(groupId, pageable);
        };

        return tasks.map(taskAssembler::toDto);
    }

    public TaskDTO createTask(CreateTaskRequest request) {
        final User author = currentUser();
        requireTeacherOrAdmin(author);
        validateCreate(request);

        final Set<Group> groups = findGroups(request.groupIds(), author);
        final Task task = taskAssembler.toEntity(request, author, groups);

        return taskAssembler.toDto(taskRepository.save(task));
    }

    public TaskDTO updateTask(Long taskId, TaskUpdateRequest request) {
        final User author = currentUser();
        final Task task = requireTaskForUpdate(taskId);
        requireTaskManager(task, author);
        validateUpdate(task, request);

        //группы ищем только если их просят поменять: пустое поле означает «оставить как есть»
        final Set<Group> groups = request.groupIds() == null
                ? null
                : findGroups(request.groupIds(), author);
        taskAssembler.applyUpdate(task, request, groups);

        return taskAssembler.toDto(taskRepository.save(task));
    }

    public void deleteTask(Long taskId) {
        final User user = currentUser();
        requireTeacherOrAdmin(user);
        final boolean isAdmin = user.getRole() == Role.ADMIN;
        final int deleted = taskRepository.deleteIfAdminOrAuthor(taskId, user.getId(), isAdmin);
        if (deleted > 0) {
            return;
        }
        if (!isAdmin && taskRepository.existsById(taskId)) {
            throw new AccessDeniedException("Преподаватель может удалить только свою задачу");
        }
        throw taskNotFound(taskId);
    }

    /**
     * Ученик сдаёт ответ. Каждая сдача — отдельная попытка с номером по порядку:
     * прежние ответы и замечания преподавателя к ним остаются в базе.
     */
    public TaskAnswerDTO submitAnswer(Long taskId, SubmitAnswerRequest request) {
        final User student = currentUser();
        if (!student.getRole().equals(Role.STUDENT)) {
            throw new AccessDeniedException("Отправить ответ может только ученик");
        }
        final Task task = requireTask(taskId);
        if (request == null || StringUtils.isBlank(request.answerText())) {
            throw new IllegalArgumentException("Ответ не может быть пустым");
        }

        requireVisibleToStudent(taskId, student);

        if (task.getDateFrom() != null && task.getDateFrom().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Приём ответов на задачу ещё не начался");
        }
        if (task.isOverdue()) {
            throw new IllegalArgumentException("Срок сдачи задачи истёк");
        }

        final TaskAnswer lastAnswer = taskAnswerRepository
                .findFirstByTaskIdAndStudentIdOrderByAttemptDesc(taskId, student.getId())
                .orElse(null);
        if (lastAnswer != null && lastAnswer.getStatus().equals(AnswerStatus.ACCEPTED)) {
            throw new IllegalArgumentException("Ответ уже принят");
        }
        if (lastAnswer != null && lastAnswer.getStatus().equals(AnswerStatus.SUBMITTED)) {
            throw new IllegalArgumentException("Ответ уже отправлен и ожидает проверки");
        }

        final TaskAnswer answer = new TaskAnswer();
        answer.setTask(task);
        answer.setStudent(student);
        answer.setAttempt(lastAnswer == null ? 1 : lastAnswer.getAttempt() + 1);
        answer.setAnswerText(request.answerText());
        answer.setStatus(AnswerStatus.SUBMITTED);
        answer.setSubmittedAt(LocalDateTime.now());

        return taskAnswerAssembler.toDto(taskAnswerRepository.save(answer));
    }

    /** Сдачи по задаче — преподавателю на проверку. */
    @Transactional(readOnly = true)
    public Page<TaskAnswerDTO> getAnswers(Long taskId, Pageable pageable) {
        final Task task = requireTask(taskId);
        requireTaskManager(task, currentUser());

        return taskAnswerRepository.findByTaskId(taskId, pageable).map(taskAnswerAssembler::toDto);
    }

    /** Все попытки одного ученика по задаче, свежие первыми. */
    @Transactional(readOnly = true)
    public List<TaskAnswerDTO> getStudentAnswers(Long taskId, Long studentId) {
        final Task task = requireTask(taskId);
        final User current = currentUser();
        //свои попытки ученик смотреть может, чужие — нет
        if (!current.getId().equals(studentId)) {
            requireTaskManager(task, current);
        } else {
            requireVisibleToStudent(taskId, current);
        }

        return taskAnswerAssembler.toDtoList(
                taskAnswerRepository.findByTaskIdAndStudentIdOrderByAttemptDesc(taskId, studentId));
    }

    /**
     * Преподаватель принимает ответ или возвращает его на доработку.
     * Проверяется последняя попытка ученика: именно она ждёт проверки.
     */
    public TaskAnswerDTO reviewAnswer(Long taskId, Long studentId, ReviewAnswerRequest request) {
        final User teacher = currentUser();
        final Task task = requireTaskForUpdate(taskId);
        requireTaskManager(task, teacher);

        if (request == null || request.status() == null
                || (!request.status().equals(AnswerStatus.ACCEPTED) && !request.status().equals(AnswerStatus.REVISION))) {
            throw new IllegalArgumentException("Укажите статус ACCEPTED (принять ответ) или REVISION (вернуть на доработку)");
        }

        final TaskAnswer answer = taskAnswerRepository
                .findFirstByTaskIdAndStudentIdOrderByAttemptDesc(taskId, studentId)
                .orElseThrow(() -> new IllegalArgumentException(
                        String.format("Ученик с идентификатором %d ещё не отправил ответ на задачу с идентификатором %d", studentId, taskId)));

        if (answer.getStatus().equals(AnswerStatus.ACCEPTED)) {
            throw new IllegalArgumentException("Ответ уже принят");
        }
        if (answer.getStatus().equals(AnswerStatus.REVISION)) {
            throw new IllegalArgumentException("Ответ уже возвращён на доработку. Дождитесь новой попытки ученика");
        }

        //сколько учеников уже получили «принято», считаем до того, как примем этот ответ,
        //иначе текущий ученик занял бы своё же место среди первых сдавших
        final long acceptedBefore = taskAnswerRepository.countStudentsWithStatus(taskId, AnswerStatus.ACCEPTED);

        answer.setStatus(request.status());
        answer.setTeacherComment(request.comment());
        answer.setReviewedAt(LocalDateTime.now());
        final TaskAnswer reviewed = taskAnswerRepository.save(answer);

        if (request.status().equals(AnswerStatus.ACCEPTED)) {
            giveReward(task, reviewed.getStudent().getId(), teacher, acceptedBefore);
            notificationService.answerAccepted(reviewed);
        }

        return taskAnswerAssembler.toDto(reviewed);
    }

    /**
     * Награда за принятый ответ: монеты достаются каждому, чей ответ приняли,
     * а дополнительный опыт — первым rewardExpSlots ученикам. Если ограничение не задано,
     * дополнительный опыт получают все.
     *
     * @param acceptedBefore сколько учеников получили «принято» до этого ответа
     */
    private void giveReward(Task task, Long studentId, User teacher, long acceptedBefore) {
        final long coins = task.getRewardCoins() == null ? 0L : task.getRewardCoins();
        final Integer slots = task.getRewardExpSlots();
        final boolean expEarned = slots == null || acceptedBefore < slots;
        final long experience = expEarned && task.getRewardExp() != null ? task.getRewardExp() : 0L;

        if (coins == 0L && experience == 0L) {
            return;
        }

        userService.grantReward(studentId, coins, experience, teacher,
                String.format("Задача: %s", task.getTitle()));
    }

    /**
     * Последние сдачи учеником сразу по всей странице задач — одним запросом,
     * чтобы не обращаться к базе отдельно по каждой задаче списка.
     */
    private Page<StudentTaskDTO> withMyAnswers(Page<Task> tasks, User student) {
        final List<Long> taskIds = tasks.getContent().stream()
                .map(Task::getId)
                .collect(Collectors.toList());

        final Map<Long, TaskAnswer> lastAnswers = taskIds.isEmpty()
                ? Map.of()
                : taskAnswerRepository.findLastAnswersForTasks(student.getId(), taskIds).stream()
                .collect(Collectors.toMap(answer -> answer.getTask().getId(), Function.identity()));

        return tasks.map(task -> taskAssembler.toStudentDto(task, lastAnswers.get(task.getId())));
    }

    /**
     * Преподаватель может выдать задачу только своим группам, администратор — любым.
     */
    private Set<Group> findGroups(List<Long> groupIds, User author) {
        if (groupIds == null || groupIds.isEmpty()) {
            throw new RequestValidationException("Выберите хотя бы одну группу для задачи");
        }
        final Set<Group> groups = new HashSet<>();
        for (Long groupId : groupIds) {
            if (groupId == null || groupId <= 0) {
                throw new RequestValidationException("Идентификатор группы должен быть положительным");
            }
            final Group group = groupRepository.findById(groupId)
                    .orElseThrow(() -> new RequestValidationException(
                            "Группа с идентификатором " + groupId + " не найдена"));
            if (!author.getRole().equals(Role.ADMIN)
                    && (group.getTeacher() == null || !group.getTeacher().getId().equals(author.getId()))) {
                throw new AccessDeniedException(
                        String.format("Группа с идентификатором %d закреплена за другим преподавателем", groupId));
            }
            groups.add(group);
        }
        return groups;
    }

    private void validateCreate(CreateTaskRequest request) {
        validateTitle(request.title());
        validatePeriod(request.dateFrom(), request.dateTo());
        validateReward(request.rewardCoins(), request.rewardExp(), request.rewardExpSlots(), request.rewardNote());
    }

    private void validateUpdate(Task task, TaskUpdateRequest request) {
        if (request.title() != null) {
            validateTitle(request.title());
        }
        if (request.dateFrom() != null || request.dateTo() != null) {
            LocalDate dateFrom = request.dateFrom() != null ? request.dateFrom() : task.getDateFrom();
            LocalDate dateTo = request.dateTo() != null ? request.dateTo() : task.getDateTo();
            validatePeriod(dateFrom, dateTo);
        }
        validateReward(request.rewardCoins(), request.rewardExp(), request.rewardExpSlots(), request.rewardNote());
    }

    private void validateTitle(String title) {
        if (title == null || title.codePoints().allMatch(codePoint ->
                Character.isWhitespace(codePoint) || Character.isSpaceChar(codePoint))) {
            throw new RequestValidationException("Название задачи не может быть пустым");
        }
        validateTextLength(title, "Название задачи");
    }

    private void validatePeriod(LocalDate dateFrom, LocalDate dateTo) {
        if (dateFrom == null || dateTo == null) {
            throw new RequestValidationException("Укажите даты начала и окончания задачи");
        }
        if (dateTo.isBefore(dateFrom)) {
            throw new RequestValidationException("Дата окончания задачи не может быть раньше даты начала");
        }
    }

    private void validateReward(Long rewardCoins, Long rewardExp, Integer rewardExpSlots, String rewardNote) {
        if (rewardCoins != null && rewardCoins < 0) {
            throw new RequestValidationException("Награда в коинах не может быть отрицательной");
        }
        if (rewardExp != null && rewardExp < 0) {
            throw new RequestValidationException("Награда в EXP не может быть отрицательной");
        }
        if (rewardExpSlots != null && rewardExpSlots <= 0) {
            throw new RequestValidationException("Число учеников, получающих бонусный EXP, должно быть больше нуля");
        }
        validateTextLength(rewardNote, "Примечание к награде");
    }

    private void validateTextLength(String text, String fieldName) {
        if (text != null && text.codePointCount(0, text.length()) > MAX_TITLE_AND_REWARD_NOTE_LENGTH) {
            throw new RequestValidationException("Поле «%s» должно содержать не более %d символов"
                    .formatted(fieldName, MAX_TITLE_AND_REWARD_NOTE_LENGTH));
        }
    }

    /** Править задачу может выдавший её преподаватель или администратор. */
    private void requireTaskManager(Task task, User user) {
        if (user.getRole().equals(Role.ADMIN)) {
            return;
        }
        if (task.getTeacher() != null && task.getTeacher().getId().equals(user.getId())) {
            return;
        }
        throw new AccessDeniedException(
                String.format("Задачу с идентификатором %d выдал другой преподаватель", task.getId()));
    }

    private void requireVisibleToStudent(Long taskId, User student) {
        if (!taskRepository.isVisibleToStudent(taskId, student.getId())) {
            throw new AccessDeniedException(
                    String.format("Задача с идентификатором %d недоступна текущему пользователю", taskId));
        }
    }

    /**
     * Задачи группы доступны администратору, её преподавателю и её ученикам.
     * Участие проверяем запросом к базе, а не через список участников группы:
     * список загружается отложенно, и обращение к нему тянуло бы его целиком.
     */
    private void requireGroupAccess(Group group, User user) {
        if (user.getRole().equals(Role.ADMIN)) {
            return;
        }
        if (group.getTeacher() != null && group.getTeacher().getId().equals(user.getId())) {
            return;
        }
        final boolean participant = groupRepository.findAllGroupsByStudentId(user.getId()).stream()
                .anyMatch(studentGroup -> studentGroup.getId().equals(group.getId()));
        if (!participant) {
            throw new AccessDeniedException(
                    String.format("Группа с идентификатором %d недоступна текущему пользователю", group.getId()));
        }
    }

    private void requireTeacherOrAdmin(User user) {
        if (!user.getRole().equals(Role.TEACHER) && !user.getRole().equals(Role.ADMIN)) {
            throw new AccessDeniedException("Управлять задачами могут только преподаватели и администраторы");
        }
    }

    private Task requireTask(Long taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> taskNotFound(taskId));
    }

    private Task requireTaskForUpdate(Long taskId) {
        return taskRepository.findByIdForUpdate(taskId)
                .orElseThrow(() -> taskNotFound(taskId));
    }

    private static ResourceNotFoundException taskNotFound(Long taskId) {
        return new ResourceNotFoundException("Задача с идентификатором " + taskId + " не найдена");
    }

    private Group requireGroup(Long groupId) {
        return groupRepository.findById(groupId)
                .orElseThrow(() -> new IllegalArgumentException(
                        String.format("Группа с идентификатором %d не найдена", groupId)));
    }

    private User currentUser() {
        return userService.getCurrentUser()
                .orElseThrow(() -> new IllegalArgumentException("Текущий пользователь не найден"));
    }
}
