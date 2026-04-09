package com.smartstay.db;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * DatabaseConfig - Cấu hình DataSource và JdbcTemplate.
 * Đọc thông số kết nối từ classpath:application.properties.
 * Sử dụng DriverManagerDataSource (đơn giản, không cần Spring Boot).
 */
public class DatabaseConfig {

    private static final Logger logger = LoggerFactory.getLogger(DatabaseConfig.class);

    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;

    public DatabaseConfig() {
        Properties props = loadProperties();
        this.dataSource = buildDataSource(props);
        this.jdbcTemplate = new JdbcTemplate(this.dataSource);
    }

    /**
     * Constructor cho test - nhận DataSource từ bên ngoài (H2 in-memory).
     */
    public DatabaseConfig(DataSource dataSource) {
        this.dataSource = dataSource;
        this.jdbcTemplate = new JdbcTemplate(dataSource);
    }

    private Properties loadProperties() {
        Properties props = new Properties();
        try (InputStream is = getClass().getClassLoader()
                .getResourceAsStream("application.properties")) {
            if (is == null) {
                throw new RuntimeException("Không tìm thấy file application.properties trong classpath.");
            }
            props.load(is);
        } catch (IOException e) {
            throw new RuntimeException("Lỗi đọc application.properties: " + e.getMessage(), e);
        }
        return props;
    }

    private DataSource buildDataSource(Properties props) {
        String url      = props.getProperty("spring.datasource.url");
        String username = props.getProperty("spring.datasource.username");
        String password = props.getProperty("spring.datasource.password");
        String driver   = props.getProperty("spring.datasource.driver-class-name");

        logger.info("🔌 Kết nối DB: {}", url);

        DriverManagerDataSource ds = new DriverManagerDataSource();
        ds.setDriverClassName(driver);
        ds.setUrl(url);
        ds.setUsername(username);
        ds.setPassword(password);
        return ds;
    }

    public DataSource getDataSource() { return dataSource; }
    public JdbcTemplate getJdbcTemplate() { return jdbcTemplate; }
}
