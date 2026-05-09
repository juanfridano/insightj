package dev.insightj.spring.datasource;

import net.ttddyy.dsproxy.support.ProxyDataSourceBuilder;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import javax.sql.DataSource;

public class DataSourceProxyConfiguration implements BeanPostProcessor {
    @Override public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        if (bean instanceof DataSource dataSource && !bean.getClass().getName().contains("ProxyDataSource")) {
            return ProxyDataSourceBuilder.create(dataSource).name("insightj").listener(new InsightJQueryExecutionListener()).build();
        }
        return bean;
    }
}
