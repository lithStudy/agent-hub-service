package com.mufeng.agenthub.infrastructure.util;

import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class SpringUtils implements ApplicationContextAware {
	private static ApplicationContext context;
	public static ApplicationContext getApplicationContext(){
		return context;
	}
	
	@SuppressWarnings("unchecked")
	public static <T> T getBean(String beanName){
		return (T) context.getBean(beanName);
	}

	public static <T> T getBean(Class<T> beanClass){
		return (T) context.getBean(beanClass);
	}
	public static <T> Map<String, T> getBeansOfType(Class<T> beanClass){
		return context.getBeansOfType(beanClass);
	}

	@Override
	public void setApplicationContext(ApplicationContext applicationContext)
			throws BeansException {
		context = applicationContext;		
	}
}
