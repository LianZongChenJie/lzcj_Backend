package cn.iocoder.yudao.module.site.framework.web;

import jakarta.servlet.DispatcherType;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 展示端接口缓存配置
 *
 * @author 联纵宸捷
 */
@Configuration(proxyBeanMethods = false)
public class SiteFrontCacheConfiguration {

    @Bean
    public FilterRegistrationBean<SiteFrontCacheFilter> siteFrontCacheFilter() {
        FilterRegistrationBean<SiteFrontCacheFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new SiteFrontCacheFilter());
        // 只作用于展示端公网接口
        registration.addUrlPatterns("/cms/api/*");
        registration.setName("siteFrontCacheFilter");
        registration.setDispatcherTypes(DispatcherType.REQUEST);
        return registration;
    }

}
