package com.example.myapp.audit;

import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

/** Membolehkan JPA entity listener (dicipta oleh Hibernate) mencapai bean Spring. */
@Component
public class AppContextHolder implements ApplicationContextAware {
    private static ApplicationContext ctx;

    @Override
    public void setApplicationContext(ApplicationContext c) throws BeansException { ctx = c; }

    public static <T> T getBean(Class<T> type) {
        return ctx == null ? null : ctx.getBean(type);
    }
}
