package dev.insightj.spring;

import dev.insightj.spring.datasource.DataSourceProxyConfiguration;
import dev.insightj.spring.web.EvidenceFlushFilter;
import dev.insightj.spring.web.InsightJRequestFilter;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import javax.sql.DataSource;

@AutoConfiguration
@EnableConfigurationProperties(InsightJProperties.class)
@ConditionalOnProperty(prefix = "insightj", name = "enabled", havingValue = "true", matchIfMissing = true)
public class InsightJAutoConfiguration {
    @Bean @ConditionalOnClass(DataSource.class) public static DataSourceProxyConfiguration insightJDataSourceProxyConfiguration() { return new DataSourceProxyConfiguration(); }
    @Bean public EvidenceFlushFilter insightJEvidenceFlushFilter(InsightJProperties properties) { return new EvidenceFlushFilter(properties); }
    @Bean public FilterRegistrationBean<InsightJRequestFilter> insightJRequestFilter(EvidenceFlushFilter evidenceFlushFilter) {
        FilterRegistrationBean<InsightJRequestFilter> registration = new FilterRegistrationBean<>(new InsightJRequestFilter(evidenceFlushFilter));
        registration.setOrder(Integer.MIN_VALUE + 100); return registration;
    }
}
