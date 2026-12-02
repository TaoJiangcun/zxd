-- 平台超管：账号改为 15664927129，登录密码改为 123456。
-- 后端密码规则：MD5(password_salt + ':' + plaintext_password)。

START TRANSACTION;

UPDATE `account`
SET `account` = '15664927129',
    `password_salt` = 'N7fK3x',
    `password` = MD5(CONCAT('N7fK3x', ':', '123456')),
    `password_version` = `password_version` + 1,
    `update_by` = 1,
    `update_time` = NOW()
WHERE `id` = 1
  AND `enterprise_id` = 0
  AND `account_type` = 1
  AND `deleted` = 1;

SELECT ROW_COUNT() AS `updated_rows`;

SELECT `id`,
       `account`,
       `password_version`,
       (`password` = MD5(CONCAT(`password_salt`, ':', '123456'))) AS `password_valid`
FROM `account`
WHERE `id` = 1
  AND `enterprise_id` = 0
  AND `account_type` = 1
  AND `deleted` = 1;

COMMIT;
