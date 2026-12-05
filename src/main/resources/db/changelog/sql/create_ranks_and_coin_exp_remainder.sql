CREATE TABLE ranks (
    level INTEGER PRIMARY KEY CHECK (level BETWEEN 1 AND 20),
    name VARCHAR(50) NOT NULL UNIQUE,
    min_exp BIGINT NOT NULL UNIQUE CHECK (min_exp >= 0),
    awards_frame BOOLEAN NOT NULL
);

INSERT INTO ranks (level, name, min_exp, awards_frame) VALUES
    (1,  'Новичок',         0, FALSE),
    (2,  'Исследователь',  50, TRUE),
    (3,  'Кодер',         150, FALSE),
    (4,  'Скриптер',      300, FALSE),
    (5,  'Алгоритмист',   500, TRUE),
    (6,  'Мастер цикла',  750, FALSE),
    (7,  'Архитектор',   1050, FALSE),
    (8,  'Создатель',    1400, TRUE),
    (9,  'Гуру',         1800, FALSE),
    (10, 'Пионер',       2250, FALSE),
    (11, 'Мастер кода',  2750, TRUE),
    (12, 'Технолог',     3300, FALSE),
    (13, 'Инноватор',    3900, FALSE),
    (14, 'Легенда',      4550, TRUE),
    (15, 'Грандмастер',  5250, FALSE),
    (16, 'Хранитель кода', 6000, FALSE),
    (17, 'Визионер',     6800, TRUE),
    (18, 'Магистр',      7650, FALSE),
    (19, 'Титан',        8550, FALSE),
    (20, 'Абсолют',      9500, TRUE);

ALTER TABLE users ADD COLUMN coin_exp_remainder INTEGER NOT NULL DEFAULT 0
    CHECK (coin_exp_remainder BETWEEN 0 AND 9);

-- Начальный ранг новой шкалы определяет накопленный EXP на момент перехода.
UPDATE users u
SET rank_level = (SELECT MAX(level) FROM ranks WHERE min_exp <= GREATEST(u.balance_exp, 0));

ALTER TABLE users ADD CONSTRAINT fk_users_rank FOREIGN KEY (rank_level) REFERENCES ranks (level);
