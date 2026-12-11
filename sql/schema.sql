-- ============================================================
-- baseBoot 数据库结构（MySQL 8）
-- 重复执行安全：全部使用 CREATE TABLE IF NOT EXISTS
-- ============================================================
CREATE DATABASE IF NOT EXISTS base_db
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE base_db;

CREATE TABLE IF NOT EXISTS sys_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    username    VARCHAR(64)  NOT NULL COMMENT '登录账号',
    password    VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码',
    nickname    VARCHAR(64)  DEFAULT NULL COMMENT '昵称',
    avatar      VARCHAR(255) DEFAULT NULL COMMENT '头像 URL',
    email       VARCHAR(128) DEFAULT NULL,
    phone       VARCHAR(32)  DEFAULT NULL,
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1=启用 0=停用',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '系统用户';

CREATE TABLE IF NOT EXISTS sys_role (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    role_name   VARCHAR(64) NOT NULL COMMENT '角色名称',
    role_code   VARCHAR(64) NOT NULL COMMENT '角色编码，如 ADMIN/USER',
    description VARCHAR(255) DEFAULT NULL,
    deleted     TINYINT     NOT NULL DEFAULT 0,
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_code (role_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '角色';

CREATE TABLE IF NOT EXISTS sys_menu (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    parent_id   BIGINT      NOT NULL DEFAULT 0 COMMENT '父菜单 id，0=顶级',
    menu_name   VARCHAR(64) NOT NULL COMMENT '菜单/权限名称',
    menu_type   VARCHAR(4)  NOT NULL DEFAULT 'C' COMMENT 'M=目录 C=菜单 F=按钮权限',
    path        VARCHAR(128) DEFAULT NULL COMMENT '前端路由路径',
    component   VARCHAR(128) DEFAULT NULL COMMENT '前端组件路径，如 system/user/index',
    icon        VARCHAR(64)  DEFAULT NULL COMMENT 'Element Plus 图标名',
    permission  VARCHAR(128) DEFAULT NULL COMMENT '权限标识，如 system:user:list',
    sort        INT         NOT NULL DEFAULT 0,
    visible     TINYINT     NOT NULL DEFAULT 1 COMMENT '1=菜单可见 0=隐藏（按钮权限）',
    deleted     TINYINT     NOT NULL DEFAULT 0,
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '菜单与权限';

CREATE TABLE IF NOT EXISTS sys_user_role (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户角色关联';

CREATE TABLE IF NOT EXISTS sys_role_menu (
    role_id BIGINT NOT NULL,
    menu_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, menu_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '角色菜单关联';

CREATE TABLE IF NOT EXISTS sys_notice (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    title        VARCHAR(200) NOT NULL COMMENT '标题',
    content      TEXT         COMMENT '内容',
    type         TINYINT      NOT NULL DEFAULT 1 COMMENT '类型：1=通知 2=公告',
    status       TINYINT      NOT NULL DEFAULT 1 COMMENT '1=发布 0=草稿',
    publish_time DATETIME     DEFAULT NULL COMMENT '发布时间',
    deleted      TINYINT      NOT NULL DEFAULT 0,
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '示例公告表（可复制改造）';
