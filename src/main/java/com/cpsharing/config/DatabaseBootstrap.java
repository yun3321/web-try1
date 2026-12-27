package com.cpsharing.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.DatabasePopulatorUtils;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

/**
 * 数据库启动器：
 * - 首次运行（sys_user 不存在）自动执行 schema.sql + data.sql 初始化；
 * - 已存在数据库时只做增量字段迁移，不再每次启动都清空数据；
 * - 如需恢复“每次启动重置演示数据”，设置 app.db.reset-on-start=true 即可。
 */
@Component
public class DatabaseBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseBootstrap.class);

    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;
    private final Environment environment;

    public DatabaseBootstrap(DataSource dataSource, JdbcTemplate jdbcTemplate, Environment environment) {
        this.dataSource = dataSource;
        this.jdbcTemplate = jdbcTemplate;
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        boolean reset = Boolean.parseBoolean(
                environment.getProperty("app.db.reset-on-start", "false"));
        Integer tables = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables "
                        + "WHERE table_schema = DATABASE() AND table_name = 'sys_user'",
                Integer.class);
        if (reset || tables == null || tables == 0) {
            ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
            populator.setSqlScriptEncoding("UTF-8");
            populator.addScript(new ClassPathResource("schema.sql"));
            populator.addScript(new ClassPathResource("data.sql"));
            DatabasePopulatorUtils.execute(populator, dataSource);
            log.info("数据库已{}：sys_user / 演示数据已就绪", reset ? "重置" : "初始化");
            return;
        }

        // 增量迁移：只补缺失字段，不删除、不清空已有用户和业务数据
        ensureColumn("nickname", "VARCHAR(50) NULL COMMENT '昵称（展示名，用户可修改）'");
        ensureColumn("avatar", "VARCHAR(200) NULL COMMENT '头像文件名（上传后由系统生成）'");
        ensureColumn("last_login_time", "DATETIME NULL COMMENT '最近登录时间'");
        ensureColumn("last_login_ip", "VARCHAR(64) NULL COMMENT '最近登录 IP'");
        ensureColumn("session_version",
                "INT NOT NULL DEFAULT 1 COMMENT '会话版本：改密/改角色后递增，使旧会话失效'");
        ensureColumn("login_fail", "INT NOT NULL DEFAULT 0 COMMENT '连续登录失败次数'");
        ensureColumn("lock_until", "DATETIME NULL COMMENT '锁定截止时间'");

        // 历史账号没有昵称时用账号名兜底，避免把“真实姓名”字段中可能误填的敏感内容当展示名
        jdbcTemplate.update(
                "UPDATE sys_user SET nickname = username WHERE nickname IS NULL OR nickname = ''");
        log.info("数据库增量迁移完成，已有业务数据保持不变");
    }

    private void ensureColumn(String column, String definition) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns "
                        + "WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND column_name = ?",
                Integer.class, column);
        if (count == null || count == 0) {
            // column 与 definition 均为代码内常量，不接收用户输入
            jdbcTemplate.execute("ALTER TABLE sys_user ADD COLUMN " + column + " " + definition);
            log.info("已补充字段 sys_user.{}", column);
        }
    }
}
