# Изменения API для веб-клиента

## Список групп (`GET /api/groups`)

Единственный параметр запроса `page` задаёт номер страницы, начиная с `0`. Запрос без параметров возвращает первую страницу. На странице до 5 групп, отсортированных по `id` по убыванию.

| Экран | Прежний запрос | Новый запрос |
| --- | --- | --- |
| Группы, первая страница | `GET /api/groups?page=0&size=1000` | `GET /api/groups?page=0` |
| История, вторая страница | `GET /api/groups?page=1&size=100` | `GET /api/groups?page=1` |

Любой лишний параметр, включая `size`, `sortBy` и `sortDir`, даёт `400` с кодом `VALIDATION_ERROR`. Тот же статус и код возвращаются, если `page` пустой, отрицательный или не является целым числом.

### Что изменить в `school-bonus-app03`

1. В `lib/api.ts` оставьте у `groupApi.getAvailableGroups` один аргумент `page = 0`. URL для `fetch` должен иметь вид `${API_BASE_URL}/groups?page=${page}`.
2. В `app/(dashboard)/groups/page.tsx` передавайте номер выбранной страницы и показывайте группы из `response.content`. Отключайте кнопку «Назад» при `response.first` и «Далее» при `response.last`. Уберите второй аргумент вызова также в соседнем `page_old.tsx`.
3. В `app/(dashboard)/history/page.tsx` замените `groupApi.getAvailableGroups(page, 100)` на `groupApi.getAvailableGroups(page)`. Для полного списка добавляйте `response.content` к уже загруженным группам, пока `response.last` не станет `true`.

### Локальная проверка

```bash
curl -i -u admin 'http://localhost:8080/api/groups?page=1'
```

Введите пароль локального администратора. Если доступно не больше пяти групп, вторая страница вернётся с `200` и пустым массивом `content`.

## Название группы

В `POST /api/groups` и `PUT /api/groups/{id}` поле `group_name` обязательно. При смене только преподавателя передавайте текущее название группы. Если поле пропущено, равно `null`, пусто или содержит только пробельные символы, сервер возвращает `400 VALIDATION_ERROR` с сообщением «Название группы не может быть пустым». Пробелы между словами допустимы.

## ФИО в ответах API

Сервер передаёт имя в `first_name`, фамилию в `last_name`, отчество в `middle_name`. Все три поля присутствуют в объекте, значение `middle_name` может быть `null`.

```json
{ "first_name": "Анна", "last_name": "Соколова-Петрова", "middle_name": null }
```

| Где читать ФИО | Прежнее поле | Новый формат |
| --- | --- | --- |
| Профиль пользователя, `teacher` и `students[]` в группе, `customer` в заказе | `full_name` | Три поля прямо в объекте пользователя |
| `GET /api/users/students` и `GET /api/users/teachers` | `fullName` | Три поля в каждом элементе `content` |
| `/api/coin-transactions/{studentId}` и `/api/coin-transactions/issued` | `teacher_name`, `student_name` | Объекты `teacher` и `student` с тремя полями каждый |
| Задача, в том числе в списке ученика | `teacherName` | Объект `teacher` |
| Ответ на задачу | `studentName` | Объект `student` |
| Проект и комментарий к проекту | `authorName` | Объект `author` |
| Преподаватель группы проекта | `teacherName` | Объект `teacher`, для проекта без группы приходит `null` |

В `lib/types.ts` и на экранах используйте поля соответствующего человека. Например, фамилия ученика в начислении доступна как `transaction.student.last_name`. Для подписи из ФИО подойдёт `[person.last_name, person.first_name, person.middle_name].filter(Boolean).join(" ")`.

## Почта в списках учеников и преподавателей

В `GET /api/users/students` и `GET /api/users/teachers` каждый элемент `content` содержит поле `email` типа `string | null`. Показывайте его рядом с ФИО, если значение заполнено. Для выбора пользователя используйте `id`.

Сервер показывает до трёх первых символов перед `@`, затем `***` и полный домен. Например, `detkina@gmail.com` отображается как `det***@gmail.com`, а `ab@example.org` как `ab***@example.org`. Если почта отсутствует, приходит `null`.
