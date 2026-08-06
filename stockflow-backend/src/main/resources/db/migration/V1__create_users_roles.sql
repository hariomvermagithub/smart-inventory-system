-- V1__create_users_roles.sql

CREATE TABLE roles (
    id SERIAL PRIMARY KEY,
    name VARCHAR(20) NOT NULL UNIQUE,
    permissions TEXT[]
);

CREATE TABLE users (
    id VARCHAR(36) PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(120) NOT NULL,
    role_id INT NOT NULL,
    avatar VARCHAR(255),
    active BOOLEAN DEFAULT TRUE,
    otp_code VARCHAR(10),
    otp_expiry TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_users_role FOREIGN KEY(role_id) REFERENCES roles(id)
);

CREATE TABLE role_permissions (
    role_id INT NOT NULL,
    permission VARCHAR(100) NOT NULL,
    PRIMARY KEY (role_id, permission),
    CONSTRAINT fk_role_permissions_role FOREIGN KEY(role_id) REFERENCES roles(id) ON DELETE CASCADE
);

CREATE TABLE refresh_tokens (
    id SERIAL PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL UNIQUE,
    token VARCHAR(255) NOT NULL UNIQUE,
    expiry_date TIMESTAMP NOT NULL,
    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Seed initial roles
INSERT INTO roles (id, name) VALUES (1, 'ROLE_ADMIN');
INSERT INTO roles (id, name) VALUES (2, 'ROLE_MANAGER');
INSERT INTO roles (id, name) VALUES (3, 'ROLE_STAFF');
INSERT INTO roles (id, name) VALUES (4, 'ROLE_CASHIER');

-- Seed permissions
INSERT INTO role_permissions (role_id, permission) VALUES (1, 'ALL_PRIVILEGES');
INSERT INTO role_permissions (role_id, permission) VALUES (2, 'MANAGE_INVENTORY');
INSERT INTO role_permissions (role_id, permission) VALUES (2, 'MANAGE_SUPPLIERS');
INSERT INTO role_permissions (role_id, permission) VALUES (2, 'VIEW_ANALYTICS');
INSERT INTO role_permissions (role_id, permission) VALUES (3, 'VIEW_INVENTORY');
INSERT INTO role_permissions (role_id, permission) VALUES (3, 'EDIT_INVENTORY');
INSERT INTO role_permissions (role_id, permission) VALUES (4, 'CREATE_BILL');
INSERT INTO role_permissions (role_id, permission) VALUES (4, 'VIEW_PRODUCTS');
