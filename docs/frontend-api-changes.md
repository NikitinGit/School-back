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
