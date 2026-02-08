CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255),
    email VARCHAR(255)
);

CREATE ALIAS IF NOT EXISTS FIND_USER_NAME_BY_EMAIL FOR 'com.example.theunittest.util.UserStoredProcedures.findUserNameByEmail';

CREATE ALIAS IF NOT EXISTS COUNT_USERS_BY_NAME_PREFIX FOR 'com.example.theunittest.util.UserStoredProcedures.countUsersByNamePrefix';
