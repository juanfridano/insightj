package dev.insightj.spring;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@AutoConfiguration
@EnableConfigurationProperties(InsightJProperties.class)
public class InsightJAutoConfiguration {
}
