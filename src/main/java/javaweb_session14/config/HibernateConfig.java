package javaweb_session14.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.orm.jpa.hibernate.HibernateTransactionManager;
import org.springframework.orm.jpa.hibernate.LocalSessionFactoryBean;

import javax.sql.DataSource;
import java.util.Properties;

/**
 * HibernateConfig - Cấu hình Hibernate
 *
 * Chú ý các thuộc tính quan trọng:
 * - hibernate.show_sql: In SQL ra console (debug)
 * - hibernate.hbm2ddl.auto: Tự động tạo table (update)
 * - hibernate.dialect: MySQL dialect
 * - hibernate.format_sql: Format SQL output
 *
 * Ngoài ra, Spring Data JPA tự động enable:
 * - Pessimistic Lock (LockModeType.PESSIMISTIC_WRITE)
 * - Optimistic Lock (@Version)
 * - Transaction management
 */
@Configuration
@Slf4j
public class HibernateConfig {

    @Autowired
    private Environment env;

    @Bean
    public LocalSessionFactoryBean factoryBean(DataSource dataSource){
        LocalSessionFactoryBean bean = new LocalSessionFactoryBean();
        bean.setDataSource(dataSource);
        bean.setPackagesToScan("javaweb_session14.model.entity");
        Properties prop = new Properties();
        prop.put("hibernate.show_sql", env.getProperty("hibernate.show_sql"));
        prop.put("hibernate.hbm2ddl.auto", env.getProperty("hibernate.ddl-auto"));
        prop.put("hibernate.dialect", env.getProperty("hibernate.dialect"));
        prop.put("hibernate.format_sql", env.getProperty("hibernate.format_sql"));

        // Cấu hình cho Transaction + Lock
        prop.put("hibernate.jdbc.batch_size", 20);
        prop.put("hibernate.order_inserts", true);
        prop.put("hibernate.order_updates", true);

        bean.setHibernateProperties(prop);
        log.info("✅ Hibernate configuration loaded successfully");
        return bean;
    }

    @Bean
    public HibernateTransactionManager transactionManager(LocalSessionFactoryBean localSessionFactoryBean){
        HibernateTransactionManager manager = new HibernateTransactionManager();
        manager.setSessionFactory(localSessionFactoryBean.getObject());
        log.info("✅ Hibernate Transaction Manager configured");
        return manager;
    }
}
